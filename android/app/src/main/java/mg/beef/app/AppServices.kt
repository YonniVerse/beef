package mg.beef.app

import android.content.Context
import android.content.pm.PackageManager
import java.io.File
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import mg.beef.app.core.data.api.ApiClient
import mg.beef.app.core.data.api.BeefApi
import mg.beef.app.core.data.api.EntryApi
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.network.PhoneNetwork
import mg.beef.app.core.data.photo.GalleryStore
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.data.photo.PhotoUploader
import mg.beef.app.core.data.session.KeystoreCipher
import mg.beef.app.core.data.session.TokenStore
import mg.beef.app.core.sync.EntrySender
import mg.beef.app.core.sync.SyncOutcome
import mg.beef.app.core.sync.SyncStore
import mg.beef.app.core.sync.Synchronizer
import mg.beef.app.core.sync.WorkSyncScheduler
import mg.beef.app.core.ui.PhotoLoader
import mg.beef.app.feature.album.data.DevicePhotoExporter
import mg.beef.app.feature.album.data.RoomAlbumRepository
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.crew.data.PreferencesWaitingMemory
import mg.beef.app.feature.crew.domain.WaitingMemory
import mg.beef.app.feature.goal.data.RoomGoalRepository
import mg.beef.app.feature.goal.domain.GoalRepository
import mg.beef.app.feature.meal.data.DevicePhotoImports
import mg.beef.app.feature.meal.data.RoomMealDraftRepository
import mg.beef.app.feature.meal.data.RoomMealEditRepository
import mg.beef.app.feature.meal.data.RoomMealRepository
import mg.beef.app.feature.meal.domain.MealDraftRepository
import mg.beef.app.feature.meal.domain.MealEditRepository
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.meal.domain.PhotoImports
import mg.beef.app.feature.menu.data.RoomMenuRepository
import mg.beef.app.feature.menu.domain.MenuRepository
import mg.beef.app.feature.notification.data.PushServices
import mg.beef.app.feature.notification.data.PushSources
import mg.beef.app.feature.notification.data.RoomNotificationRepository
import mg.beef.app.feature.notification.domain.NotificationRepository
import mg.beef.app.feature.order.data.OrderNotices
import mg.beef.app.feature.order.data.RoomOrderRepository
import mg.beef.app.feature.order.domain.OrderLink
import mg.beef.app.feature.order.domain.OrderRepository
import mg.beef.app.feature.outing.data.RoomOutingRepository
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.place.data.RoomPlaceRepository
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.profile.data.RoomProfileRepository
import mg.beef.app.feature.profile.domain.ProfileRepository
import mg.beef.app.feature.session.data.AccountRepository
import mg.beef.app.feature.session.data.AccountStore
import mg.beef.app.feature.session.data.forgetGoogleAccount
import mg.beef.app.feature.taste.data.RoomTasteRepository
import mg.beef.app.feature.taste.domain.TasteRepository
import mg.beef.app.feature.update.data.AndroidUpdateInstaller
import mg.beef.app.feature.update.data.HttpUpdateFetcher
import mg.beef.app.feature.update.data.PreferencesUpdateMemory
import mg.beef.app.feature.update.data.UpdateManager
import okhttp3.Cache
import okhttp3.OkHttpClient

private const val CONNECT_SECONDS = 30L

/** Un serveur endormi met environ une minute à répondre. */
private const val WAKE_UP_SECONDS = 90L
private const val PHOTO_CACHE_BYTES = 50L * 1024 * 1024

/** Objets uniques de l'application, créés une fois. */
class AppServices(context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(CONNECT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(WAKE_UP_SECONDS, TimeUnit.SECONDS)
        .build()
    val network = PhoneNetwork(context)
    val updateInstaller = AndroidUpdateInstaller(context, client)
    val updateManager =
        UpdateManager(
            PreferencesUpdateMemory(context),
            HttpUpdateFetcher(client, Dispatchers.IO, network::isOnline),
            hasInstalledUpdate = { context.hasInstalledUpdate() }
        )
    private val database = BeefDatabase.open(context)

    // Hors de toute sauvegarde Android, comme la clé qui le chiffre.
    private val tokens = TokenStore(File(context.noBackupFilesDir, "session"), KeystoreCipher(), Dispatchers.IO)
    private val apiClient = ApiClient(BuildConfig.API_URL, client, tokens, Dispatchers.IO, network::isOnline)
    private val api = BeefApi(apiClient)
    private val entryApi = EntryApi(apiClient)
    private val syncStore = SyncStore(database)

    val photoFiles = PhotoFiles(File(context.filesDir, "photos"), Dispatchers.IO)
    val galleryStore = GalleryStore(context)
    val photoImports: PhotoImports =
        DevicePhotoImports(context, photoFiles, DevicePhotoExporter(context), galleryStore)
    val syncScheduler = WorkSyncScheduler(context)
    val synchronizer = Synchronizer(
        api = api,
        store = syncStore,
        sender = EntrySender(entryApi, PhotoUploader(client, Dispatchers.IO), photoFiles, syncStore::saveProgress),
        now = System::currentTimeMillis
    )
    val sessionRepository = AccountRepository(
        api = api,
        tokens = tokens,
        store = AccountStore(database, photoFiles),
        scheduler = syncScheduler,
        sendPending = { synchronizer.run() },
        forgetGoogleAccount = { forgetGoogleAccount(context) }
    )
    val waitingMemory: WaitingMemory = PreferencesWaitingMemory(context)
    val placeRepository: PlaceRepository = RoomPlaceRepository(database, syncScheduler, Dispatchers.Default)
    val menuRepository: MenuRepository = RoomMenuRepository(database, syncScheduler)
    val mealDraftRepository: MealDraftRepository =
        RoomMealDraftRepository(database, photoFiles, syncScheduler, System::currentTimeMillis)
    val mealRepository: MealRepository = RoomMealRepository(database, entryApi.meals, photoFiles, syncScheduler)
    val mealEditRepository: MealEditRepository = RoomMealEditRepository(database, syncScheduler)
    val orderRepository: OrderRepository = RoomOrderRepository(database, syncScheduler)
    val goalRepository: GoalRepository = RoomGoalRepository(database, syncScheduler, System::currentTimeMillis)
    val notificationRepository: NotificationRepository =
        RoomNotificationRepository(database, syncScheduler, System::currentTimeMillis)
    val profileRepository: ProfileRepository =
        RoomProfileRepository(database, entryApi.profile, photoFiles, syncScheduler)
    val tasteRepository: TasteRepository =
        RoomTasteRepository(database, syncScheduler, System::currentTimeMillis, ZoneId::systemDefault)
    val push = PushServices(
        context,
        PushSources(entryApi.profile, notificationRepository, profileRepository, sessionRepository, ::synchronize)
    )
    val orderNotices = OrderNotices(context, orderRepository, push.alerts, System::currentTimeMillis)

    /** Commande touchée dans une notification, jusqu'à ce que l'app l'ouvre. */
    val orderLink = MutableStateFlow<OrderLink?>(null)
    val outingRepository: OutingRepository = RoomOutingRepository(database, syncScheduler)
    val albumRepository: AlbumRepository = RoomAlbumRepository(database, mealRepository, photoFiles)
    val photoLoader = PhotoLoader(
        client.newBuilder().cache(Cache(File(context.cacheDir, "photos"), PHOTO_CACHE_BYTES)).build(),
        Dispatchers.IO
    )

    init {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch { orderNotices.follow() }
        push.followIn(scope)
    }

    /** Un passage. Quelqu'un a pu arrêter une commande : son chrono s'éteint avant que ce processus se ferme. */
    suspend fun synchronize(): SyncOutcome = synchronizer.run().also { orderNotices.refresh() }

    /** Une fois par passage réussi, rien ne presse. */
    suspend fun deleteOrphanPhotos() =
        photoFiles.deleteOrphans(System.currentTimeMillis(), database.mealDrafts()::isPhotoUsed)
}

@Suppress("DEPRECATION")
private fun Context.hasInstalledUpdate(): Boolean {
    val info = packageManager.getPackageInfo(packageName, PackageManager.GET_META_DATA)
    return info.firstInstallTime != info.lastUpdateTime
}
