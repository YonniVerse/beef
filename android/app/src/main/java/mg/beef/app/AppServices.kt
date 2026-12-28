package mg.beef.app

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import mg.beef.app.core.data.api.ApiClient
import mg.beef.app.core.data.api.BeefApi
import mg.beef.app.core.data.api.EntryApi
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.photo.PhotoFiles
import mg.beef.app.core.data.photo.PhotoUploader
import mg.beef.app.core.data.session.KeystoreCipher
import mg.beef.app.core.data.session.TokenStore
import mg.beef.app.core.sync.EntrySender
import mg.beef.app.core.sync.SyncStore
import mg.beef.app.core.sync.Synchronizer
import mg.beef.app.core.sync.WorkSyncScheduler
import mg.beef.app.core.ui.PhotoLoader
import mg.beef.app.feature.meal.data.RoomMealDraftRepository
import mg.beef.app.feature.meal.data.RoomMealEditRepository
import mg.beef.app.feature.meal.data.RoomMealRepository
import mg.beef.app.feature.meal.domain.MealDraftRepository
import mg.beef.app.feature.meal.domain.MealEditRepository
import mg.beef.app.feature.meal.domain.MealRepository
import mg.beef.app.feature.menu.data.RoomMenuRepository
import mg.beef.app.feature.menu.domain.MenuRepository
import mg.beef.app.feature.outing.data.RoomOutingRepository
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.place.data.RoomPlaceRepository
import mg.beef.app.feature.place.domain.PlaceRepository
import mg.beef.app.feature.session.data.AccountRepository
import mg.beef.app.feature.session.data.AccountStore
import mg.beef.app.feature.session.data.forgetGoogleAccount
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
    private val database = BeefDatabase.open(context)

    // Hors de toute sauvegarde Android, comme la clé qui le chiffre.
    private val tokens = TokenStore(File(context.noBackupFilesDir, "session"), KeystoreCipher(), Dispatchers.IO)
    private val apiClient = ApiClient(BuildConfig.API_URL, client, tokens, Dispatchers.IO)
    private val api = BeefApi(apiClient)
    private val entryApi = EntryApi(apiClient)
    private val syncStore = SyncStore(database)

    val photoFiles = PhotoFiles(File(context.filesDir, "photos"), Dispatchers.IO)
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
        store = AccountStore(database),
        scheduler = syncScheduler,
        sendPending = { synchronizer.run() },
        forgetGoogleAccount = { forgetGoogleAccount(context) }
    )
    val placeRepository: PlaceRepository = RoomPlaceRepository(database, syncScheduler, Dispatchers.Default)
    val menuRepository: MenuRepository = RoomMenuRepository(database, syncScheduler)
    val mealDraftRepository: MealDraftRepository = RoomMealDraftRepository(database, photoFiles, syncScheduler)
    val mealRepository: MealRepository = RoomMealRepository(database, entryApi.meals, photoFiles, syncScheduler)
    val mealEditRepository: MealEditRepository = RoomMealEditRepository(database, syncScheduler)
    val outingRepository: OutingRepository = RoomOutingRepository(database.meals())
    val photoLoader = PhotoLoader(
        client.newBuilder().cache(Cache(File(context.cacheDir, "photos"), PHOTO_CACHE_BYTES)).build(),
        Dispatchers.IO
    )

    /** Une fois par passage réussi, rien ne presse. */
    suspend fun deleteOrphanPhotos() =
        photoFiles.deleteOrphans(System.currentTimeMillis(), database.mealDrafts()::isPhotoUsed)
}
