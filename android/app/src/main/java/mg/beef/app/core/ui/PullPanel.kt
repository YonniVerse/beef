package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import mg.beef.app.R

internal val PanelShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

/** Hauteur d'une ligne de liste : à moitié ouvert, le panneau en montre au moins une. */
private val RowHeight = 68.dp

/** Ce que contient le panneau : le résumé toujours visible, la liste, et l'action fixe du bas. */
class PanelParts(
    val header: @Composable () -> Unit,
    val footer: @Composable () -> Unit,
    val list: @Composable () -> Unit
)

/**
 * Panneau du bas à trois arrêts, posé sur ce qui reste vivant derrière. [description] est lue par TalkBack avec l'arrêt
 * en cours. Il ne change jamais de taille : seul son décalage bouge, au dessin.
 */
@Composable
fun PullPanel(state: PullPanelState, description: String, parts: PanelParts, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val row = with(LocalDensity.current) { RowHeight.roundToPx() }
    val openOnFocus = Modifier.onFocusChanged { focus ->
        if (focus.hasFocus && state.stop != PanelStop.FULL) scope.launch { state.goTo(PanelStop.FULL) }
    }
    val area = modifier
        .fillMaxSize()
        .clipToBounds()
        .onSizeChanged { size -> state.fit { it.copy(area = size.height, row = row) } }
    Box(area) {
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = state.shownOffset }
                .shadow(16.dp, PanelShape)
                .background(ColorPair.BODY.background)
                .catchesPanel(state, scope)
                .nestedScroll(rememberListPull(state))
        ) {
            Column(Modifier.pullsPanel(state).onSizeChanged { size -> state.fit { it.copy(header = size.height) } }) {
                PanelHandle(state, description, scope)
                parts.header()
            }
            Box(Modifier.weight(1f).fillMaxWidth().then(openOnFocus)) { parts.list() }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { size -> state.fit { it.copy(footer = size.height) } }
                .graphicsLayer { translationY = size.height * state.footerHiding }
                .background(ColorPair.BODY.background)
                .catchesPanel(state, scope)
                .pullsPanel(state)
                .then(openOnFocus)
        ) { parts.footer() }
    }
}

@Composable
private fun PanelHandle(state: PullPanelState, description: String, scope: CoroutineScope) {
    val stop = state.stop
    val position = stringResource(stop.label)
    fun moveBy(step: Int): Boolean {
        scope.launch { state.goTo(state.next(step)) }
        return true
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().height(20.dp).semantics {
            contentDescription = description
            stateDescription = position
            if (stop != PanelStop.FULL) expand { moveBy(1) }
            if (stop != PanelStop.SUMMARY) collapse { moveBy(-1) }
        }
    ) {
        Spacer(Modifier.size(40.dp, 5.dp).background(ColorPair.SPOT.foreground, RoundedCornerShape(3.dp)))
    }
}

private val PanelStop.label: Int
    get() = when (this) {
        PanelStop.SUMMARY -> R.string.panel_at_summary
        PanelStop.HALF -> R.string.panel_at_half
        PanelStop.FULL -> R.string.panel_at_full
    }
