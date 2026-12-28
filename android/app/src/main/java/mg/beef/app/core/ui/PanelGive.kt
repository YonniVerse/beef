package mg.beef.app.core.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Part du chemin du doigt que le panneau suit sous son dernier arrêt. */
private const val GIVE_SHARE = 0.25f

/** Replié, le panneau n'a plus d'arrêt plus bas : il cède un peu sous le doigt, puis revient. */
internal class PanelGive : OverscrollEffect {
    private var pulled by mutableFloatStateOf(0f)
    private var moveCount = 0

    /** En pixels, à lire au dessin seulement. */
    val offset: Float get() = pulled * GIVE_SHARE
    override val isInProgress: Boolean get() = pulled > 0f

    override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
        if (source != NestedScrollSource.UserInput) return performScroll(delta)
        moveCount++
        // Le doigt qui remonte rend d'abord ce que la résistance a pris.
        val given = delta.y.coerceIn(-pulled, 0f)
        val wanted = Offset(delta.x, delta.y - given)
        val left = wanted.y - performScroll(wanted).y
        pulled += given + left.coerceAtLeast(0f)
        return delta
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        coroutineScope {
            launch { giveBack() }
            performFling(velocity)
        }
    }

    /** Un doigt revenu entre-temps reprend la main. */
    private suspend fun giveBack() {
        if (!isInProgress) return
        val releasedAt = moveCount
        animate(pulled, 0f, animationSpec = panelMotion()) { value, _ ->
            if (releasedAt == moveCount) pulled = value.coerceAtLeast(0f)
        }
    }
}
