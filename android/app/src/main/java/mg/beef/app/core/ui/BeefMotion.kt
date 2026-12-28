package mg.beef.app.core.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/** Les six ressorts de l'app, réglés avec la maquette de l'accueil. Aucun mouvement n'écrit les siens. */
object BeefMotion {
    /** Doigt posé. */
    fun <T> press(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 2000f)

    /** Doigt levé, coche. */
    fun <T> release(): SpringSpec<T> = spring(LIVELY, stiffness = 1200f)

    /** Pastille et texte remplacé. */
    fun <T> state(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 1400f)

    /** Page, panneau, plan. */
    fun <T> surface(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 320f)

    /** Fermeture de ces surfaces. */
    fun <T> close(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, stiffness = 480f)

    /** Révélation seulement. */
    fun <T> moment(): SpringSpec<T> = spring(LIVELY, stiffness = 180f)

    /** Faux si le téléphone supprime les animations. */
    fun isAllowed(): Boolean = ValueAnimator.areAnimatorsEnabled()
}

private const val LIVELY = 0.8f
