package mg.beef.app.feature.navigation

import android.app.Application
import android.content.ComponentName
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import mg.beef.app.core.ui.BeefTheme
import mg.beef.app.feature.choose.ui.ChooseViewModel
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.ui.dayInSentence
import mg.beef.app.feature.meal.ui.toLocalDateTime
import mg.beef.app.feature.order.MemoryOrders
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderAlerts
import mg.beef.app.feature.order.ui.OrdersViewModel
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session
import mg.beef.app.feature.session.ui.SessionUiState
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Une page ouverte suit ce qui change : lieux lus après elle, commande corrigée ou arrêtée. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w400dp-h1200dp")
class PagesTest {
    private val repository = MemoryOrders()
    private val ordersViewModel = OrdersViewModel(repository, NoAlerts, MutableStateFlow(null)) { 0 }
    private val crew = Crew("c1", "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, listOf(ana), "ana")

    /** Horloge propre à chaque test : celle de Compose, partagée, ne suit plus après le premier. */
    private val clock = BroadcastFrameClock()
    private val scope = CoroutineScope(UnconfinedTestDispatcher() + clock)
    private val recomposer = Recomposer(scope.coroutineContext)
    private var places by mutableStateOf(emptyList<Place>())
    private var orders by mutableStateOf(emptyList<Order>())

    @Before
    fun startClock() {
        scope.launch { recomposer.runRecomposeAndApplyChanges() }
    }

    @After
    fun stopClock() {
        recomposer.cancel()
        scope.cancel()
    }

    private fun show(page: NavKey): ComponentActivity {
        val name = ComponentName(RuntimeEnvironment.getApplication(), ComponentActivity::class.java)
        shadowOf(RuntimeEnvironment.getApplication().packageManager).addActivityIfNotPresent(name)
        val pages = NavBackStack<NavKey>(NoPageKey, page)
        val choose = ChooseViewModel({ null })
        val actions = CrewActions(onLeave = { }, onSignOut = { }, onDeleteAccount = { }, onDismissError = { })
        return Robolectric.buildActivity(ComponentActivity::class.java).setup().get().apply {
            setContent(recomposer) {
                BeefTheme {
                    val links = PlaceLinks(onOpen = { }, onFavorite = { }, onAdd = { })
                    val orderLinks = OrderLinks(orders, ordersViewModel, pages, CrewGate(crew) { })
                    val session = SessionUiState(Session.InCrew(crew))
                    Pages(pages, PageContext(crew, PageAccount(session, actions), places, links, orderLinks), choose)
                }
            }
            settle()
        }
    }

    private fun settle() = repeat(FRAMES) { frame ->
        Snapshot.sendApplyNotifications()
        clock.sendFrame(TimeUnit.MILLISECONDS.toNanos(frame * FRAME_MILLIS))
        shadowOf(Looper.getMainLooper()).idleFor(FRAME_MILLIS, TimeUnit.MILLISECONDS)
    }

    private fun ComponentActivity.texts(): List<String> = window.decorView.roots()
        .onEach { it.measureAndLayoutForTest() }
        .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }
        .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
        .map { it.text }

    private fun View.roots(): List<RootForTest> = when (this) {
        is RootForTest -> listOf(this)
        is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).roots() }
        else -> emptyList()
    }

    @Test
    fun `des lieux lus après la page y apparaissent`() {
        val activity = show(DrawKey)
        assertFalse(activity.texts().toString(), "Tirer parmi 2 lieux" in activity.texts())

        val wanted = Place("p1", "Le Lieu", PlaceType.RESTAURANT, CityArea.center, fanIds = listOf("ana"))
        places = listOf(wanted, wanted.copy(id = "p2"))
        settle()

        assertTrue(activity.texts().toString(), "Tirer parmi 2 lieux" in activity.texts())
    }

    @Test
    fun `une commande d'un autre jour donne son jour`() {
        val old = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(30)
        orders = listOf(Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, old))

        val texts = show(OrderKey("o1")).texts()

        val day = old.toLocalDateTime().dayInSentence()
        assertTrue(texts.toString(), texts.any { it.startsWith("Livré, commandé $day à") })
    }

    @Test
    fun `la liste vidée par les autres le dit`() {
        orders = listOf(Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, System.currentTimeMillis()))
        val activity = show(OrderListKey)
        assertTrue(activity.texts().toString(), "Le Lieu" in activity.texts())

        orders = emptyList()
        settle()

        assertTrue(activity.texts().toString(), "Aucune commande à suivre." in activity.texts())
    }

    @Test
    fun `une commande arrêtée par un autre change la page ouverte`() {
        val running = Order("o1", "ana", "Ana", "p1", "Le Lieu", MealMode.DELIVERY, System.currentTimeMillis())
        orders = listOf(running)
        val activity = show(OrderKey("o1"))
        assertTrue(activity.texts().toString(), "C'est servi" in activity.texts())

        orders = listOf(running.copy(isStopped = true))
        settle()

        assertTrue(activity.texts().toString(), "Ajouter le repas" in activity.texts())
    }
}

private const val FRAMES = 20
private const val FRAME_MILLIS = 100L
private val ana = CrewMember("ana", "Ana")

object NoAlerts : OrderAlerts {
    override fun shouldAsk() = false

    override suspend fun refresh() = Unit
}
