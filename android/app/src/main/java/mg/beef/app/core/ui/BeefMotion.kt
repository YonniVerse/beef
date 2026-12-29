package mg.beef.app.core.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/** Les ressorts, fondus et vibrations de l'app, réglés avec la maquette de l'accueil. */
@Suppress("TooManyFunctions")
object BeefMotion {
    const val SURFACE_MILLIS = 370
    const val WAIT_INDICATOR_DELAY_MILLIS = 300L
    const val ENTRY_PROMISE_DELAY_MILLIS = 70L
    const val ENTRY_ACTION_DELAY_MILLIS = 120L

    /** Doigt posé. */
    fun <T> press(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 2000f)

    /** Doigt levé, coche. */
    fun <T> release(): SpringSpec<T> = spring(LIVELY, stiffness = 1200f)

    /** Pastille et texte remplacé. */
    fun <T> state(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 1400f)

    /** Pastille des onglets : un peu plus souple que les autres changements d'état. */
    fun <T> segment(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 600f)

    /** Page, panneau, plan. */
    fun <T> surface(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 320f)

    /** Fermeture de ces surfaces. */
    fun <T> close(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 480f)

    /** Révélation seulement. */
    fun <T> moment(): SpringSpec<T> = spring(LIVELY, stiffness = 180f)

    /** Effacement rapide ou départ d'un texte remplacé. */
    fun <T> quick(): TweenSpec<T> = tween(QUICK_MILLIS, easing = EaseOutQuad)

    /** Apparition douce, image ou page en mouvement réduit. */
    fun <T> fade(): TweenSpec<T> = tween(FADE_MILLIS, easing = EaseOutQuad)

    /** Fiches du tirage : elles partent vite et ralentissent longuement. */
    val reel: TweenSpec<Float> = tween(REEL_MILLIS, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f))

    /** Rotation régulière de l'indicateur d'attente. */
    fun waitSpin(): InfiniteRepeatableSpec<Float> =
        infiniteRepeatable(tween(WAIT_SPIN_MILLIS, easing = LinearEasing), RepeatMode.Restart)

    /** Attente d'une personne : assez lent pour se faire oublier. */
    val breath: InfiniteRepeatableSpec<Float> =
        infiniteRepeatable(tween(BREATH_MILLIS, easing = EaseInOutSine), RepeatMode.Reverse)

    /** Faux si le téléphone supprime les animations. */
    fun isAllowed(): Boolean = ValueAnimator.areAnimatorsEnabled()
}

/** Vibration légère : favori, coche, note, repère. */
fun HapticFeedback.tick() = performHapticFeedback(HapticFeedbackType.SegmentTick)

/** Confirmation : connexion, attente réussie, révélation. */
fun HapticFeedback.confirm() = performHapticFeedback(HapticFeedbackType.Confirm)

/** Refus : échec d'une action demandée. */
fun HapticFeedback.reject() = performHapticFeedback(HapticFeedbackType.Reject)

private const val LIVELY = 0.8f
private const val QUICK_MILLIS = 120
private const val FADE_MILLIS = 200
private const val WAIT_SPIN_MILLIS = 900
private const val BREATH_MILLIS = 1_600
private const val REEL_MILLIS = 1_800
private val EaseOutQuad = Easing { fraction ->
    val rest = 1f - fraction
    1f - rest * rest
}
