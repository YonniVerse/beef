package mg.beef.app.core.ui

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import okhttp3.OkHttpClient
import org.junit.rules.ExternalResource
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

private const val FRAMES = 20
private const val FRAME_MILLIS = 100L

/** Pose un écran dans une activité, y touche et y lit comme une personne. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreenRule : ExternalResource() {
    /** Horloge propre à chaque test : celle de Compose, partagée, ne suit plus après le premier. */
    private val clock = BroadcastFrameClock()
    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = CoroutineScope(dispatcher + clock)
    private val recomposer = Recomposer(scope.coroutineContext)
    private val photoLoader = PhotoLoader(OkHttpClient(), Dispatchers.Unconfined)
    private var frameCount = 0L
    private var shown: @Composable () -> Unit = { }
    private var controller: ActivityController<ComponentActivity>? = null
    private val activity: ComponentActivity get() = checkNotNull(controller) { "Rien n'est montré" }.get()

    override fun before() {
        scope.launch { recomposer.runRecomposeAndApplyChanges() }
    }

    override fun after() {
        recomposer.cancel()
        scope.cancel()
    }

    /** Remplace ce qui était montré. */
    fun show(content: @Composable () -> Unit) {
        controller?.pause()?.stop()?.destroy()
        val application = RuntimeEnvironment.getApplication()
        val name = ComponentName(application, ComponentActivity::class.java)
        shadowOf(application.packageManager).addActivityIfNotPresent(name)
        controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        setContent(content)
    }

    private fun setContent(content: @Composable () -> Unit) {
        shown = content
        activity.setContent(recomposer) {
            CompositionLocalProvider(LocalPhotoLoader provides photoLoader) { BeefTheme(content = content) }
        }
        settle()
    }

    /** Android a arrêté l'app en arrière-plan : seul reste ce que l'écran avait enregistré. */
    fun reopenAfterKill() {
        val kept = Bundle()
        controller?.pause()?.stop()?.saveInstanceState(kept)?.destroy()
        controller = Robolectric.buildActivity(ComponentActivity::class.java).setup(kept)
        setContent(shown)
    }

    /** Laisse finir les mouvements et les lectures en cours. */
    fun settle() = repeat(FRAMES) {
        Snapshot.sendApplyNotifications()
        // Les attentes écrites avec `delay` suivent la même horloge que les images.
        dispatcher.scheduler.advanceTimeBy(FRAME_MILLIS)
        clock.sendFrame(TimeUnit.MILLISECONDS.toNanos(++frameCount * FRAME_MILLIS))
        shadowOf(Looper.getMainLooper()).idleFor(FRAME_MILLIS, TimeUnit.MILLISECONDS)
    }

    fun texts(): List<String> = nodes().flatMap { it.texts() }

    /** Sans ce qui est posé d'avance et caché à TalkBack. */
    fun spokenTexts(): List<String> = nodes(isMerged = true).flatMap { it.texts() }

    /** Partie visible de ce texte : vide s'il est hors de l'écran ou défilé plus loin. */
    fun boundsOf(text: String): Rect = nodeOf(text).boundsInRoot

    /** Hauteur du texte entier, même coupé par le bord. */
    fun heightOf(text: String): Int = nodeOf(text).size.height

    fun isShown(text: String): Boolean = nodes().any { text in it.texts() && !it.boundsInRoot.isEmpty }

    fun isDescribed(description: String): Boolean = nodes().any { description in it.descriptions() }

    /** Texte de chaque choix coché, comme TalkBack le lit avec son état. */
    fun selectedTexts(): List<String> = nodes().filter { it.config.getOrNull(SemanticsProperties.Selected) == true }
        .map { choice -> choice.children.firstNotNullOf { it.texts().firstOrNull() } }

    /** Un vrai doigt : ce qui est posé par-dessus reçoit l'appui. */
    fun tap(text: String) {
        val node = nodeOf(text)
        val center = node.boundsInRoot.center
        val window = node.root as View
        val start = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, center.x, center.y, 0)
            window.dispatchTouchEvent(event)
            event.recycle()
        }
        settle()
    }

    /** Écrit dans le champ qui porte ce libellé. */
    fun type(label: String, text: String) {
        val field = nodes().first { label in it.descriptions() && SemanticsActions.SetText in it.config }
        checkNotNull(field.config[SemanticsActions.SetText].action).invoke(AnnotatedString(text))
        settle()
    }

    /** Va tout en bas de ce qui défile. */
    fun scrollToEnd() {
        nodes().filter { SemanticsProperties.VerticalScrollAxisRange in it.config }.forEach { page ->
            val range = page.config[SemanticsProperties.VerticalScrollAxisRange]
            page.config[SemanticsActions.ScrollBy].action?.invoke(0f, range.maxValue() - range.value())
        }
        settle()
    }

    /** Fait défiler la page jusqu'à ce texte. */
    fun scrollTo(text: String) {
        val target = nodeOf(text)
        val page = generateSequence(target.parent) { it.parent }.first { SemanticsActions.ScrollBy in it.config }
        val distance = target.positionInRoot.y - page.positionInRoot.y
        page.config[SemanticsActions.ScrollBy].action?.invoke(0f, distance)
        settle()
    }

    /** Ce qui est dessiné. Demande `@GraphicsMode(NATIVE)`. */
    fun draw(): Bitmap {
        val view = activity.window.decorView
        return Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
    }

    /** Un texte écrit, ou celui que TalkBack lit sur une image. */
    private fun nodeOf(text: String) = nodes().firstOrNull { text in it.texts() || text in it.descriptions() }
        ?: error("« $text » absent de ${texts()}")

    /** Les dialogues et les panneaux ont leur propre fenêtre. */
    private fun nodes(isMerged: Boolean = false): List<SemanticsNode> = WindowInspector.getGlobalWindowViews()
        .flatMap { it.roots() }
        .onEach { it.measureAndLayoutForTest() }
        .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = isMerged) }

    private fun SemanticsNode.texts() = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    private fun SemanticsNode.descriptions() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    private fun View.roots(): List<RootForTest> = when (this) {
        is RootForTest -> listOf(this)
        is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).roots() }
        else -> emptyList()
    }
}
