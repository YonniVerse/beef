package mg.beef.app.feature.map

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityOptionsCompat
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.choose.ui.ChooseUiState
import mg.beef.app.feature.choose.ui.Here
import mg.beef.app.feature.crew.ui.WaitingSign
import mg.beef.app.feature.crew.ui.WaitingStrip
import mg.beef.app.feature.map.ui.CrewStatus
import mg.beef.app.feature.map.ui.LocationActions
import mg.beef.app.feature.map.ui.MapActions
import mg.beef.app.feature.map.ui.MapCamera
import mg.beef.app.feature.map.ui.MapContent
import mg.beef.app.feature.map.ui.MapHome
import mg.beef.app.feature.map.ui.MapSheets
import mg.beef.app.feature.map.ui.PlacesPanelActions
import mg.beef.app.feature.map.ui.TopActions
import mg.beef.app.feature.map.ui.rememberMapSheets
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.navigation.BeefDock
import mg.beef.app.feature.navigation.HomeDock
import mg.beef.app.feature.navigation.MapKey
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlacesUiState

/** L'accueil sans le fond de plan, qui demande un vrai téléphone. */
class HomeStage(private val screen: ScreenRule) {
    val events = mutableListOf<String>()
    var places by mutableStateOf(PlacesUiState(PanelSamples.places, isLoaded = true))
    var choose by mutableStateOf(ChooseUiState())
    var status by mutableStateOf(CrewStatus())
    var isWaiting = false
    var orders = emptyList<Order>()
    lateinit var sheets: MapSheets
        private set

    private val actions = MapActions(
        onSelect = { places = places.copy(selectedId = it) },
        onOpen = { place, _ -> events += "lieu ${place.id}" },
        onFavorite = { events += "favori ${it.id}" },
        location = LocationActions(
            onAnswer = { choose = choose.copy(here = if (it) Here.Searching else Here.Refused) },
            onListOpened = { events += "liste" }
        ),
        panel = PlacesPanelActions(
            onOpenPlace = { events += "lieu $it" },
            onFilter = { choose = choose.copy(filter = it) },
            onAddPlace = { events += "ajout $it" },
            onAround = { events += "autour" },
            onDraw = { events += "hasard" },
            onBudget = { events += "budget" }
        ),
        top = TopActions(onOpenCrew = { events += "bande" }, onOpenNotifications = { events += "cloche" })
    )

    /** Demandes d'accès à la position, toutes refusées. */
    var permissionCount = 0
        private set
    private val refusing = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) {
                permissionCount++
                dispatchResult(requestCode, emptyMap<String, Boolean>())
            }
        }
    }

    fun show() = screen.show {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides refusing) { Home() }
    }

    @Composable
    private fun Home() {
        sheets = rememberMapSheets()
        MapHome(MapContent(PanelSamples.crew, places, choose, status), sheets, MapCamera(), actions, dock = {
            val strip = @Composable { WaitingStrip(WaitingSign.WAITING, { }) }
            HomeDock(orders, { }, strip.takeIf { isWaiting }) { BeefDock(MapKey, { }, { }, it) }
        })
    }

    /** Comme un doigt sur le plan. */
    fun touch(vararg touched: Place) {
        places = places.copy(selectedId = sheets.touch(touched.toList()))
        settle()
    }

    /** Lire l'écran le mesure ; les mouvements qui attendaient une taille partent ensuite. */
    fun settle() = repeat(2) {
        screen.settle()
        screen.texts()
    }

    companion object {
        val order = Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, startedAt = 0, isStopped = true)
    }
}
