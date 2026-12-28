package mg.beef.app.feature.crew.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

private const val FAINTEST = 0.35f
private val StripShape = RoundedCornerShape(24.dp)

/** Ma pastille, la place gardée au pote, et où en est l'attente. */
@Composable
fun WaitingLine(sign: WaitingSign, crew: Crew, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Row(Modifier.clearAndSetSemantics { }, Arrangement.spacedBy(4.dp)) {
            MemberFaces(listOfNotNull(crew.self), crew)
            FreeSeat(isWaiting = sign == WaitingSign.WAITING)
        }
        SignText(sign, WaitingSign::sentence, Modifier.weight(1f))
    }
}

/** L'attente rappelée sur l'accueil, au-dessus de la barre. */
@Composable
fun WaitingStrip(sign: WaitingSign, onInvite: () -> Unit, modifier: Modifier = Modifier) {
    val sides = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(ColorPair.BODY.background)
            .windowInsetsPadding(sides)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .pressable(onInvite)
            .background(ColorPair.FIELD.background, StripShape)
            .heightIn(min = 60.dp)
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        FreeSeat(isWaiting = sign == WaitingSign.WAITING)
        SignText(sign, WaitingSign::shortSentence, Modifier.weight(1f))
        Text(stringResource(R.string.waiting_invite), Modifier.padding(end = 5.dp), style = BeefText.action)
    }
}

/** Les trois textes sont posés l'un sur l'autre : le plus long fixe la hauteur, qui ne bouge plus. */
@Composable
private fun SignText(sign: WaitingSign, textOf: (WaitingSign) -> Int, modifier: Modifier) {
    val color = ColorPair.BODY.foreground
    Box(modifier.semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.CenterStart) {
        WaitingSign.entries.forEach { candidate ->
            val isShown = candidate == sign
            val shown = animateFloatAsState(if (isShown) 1f else 0f, BeefMotion.fade())
            Text(
                text = stringResource(textOf(candidate)),
                color = color,
                style = BeefText.label,
                modifier = Modifier
                    .graphicsLayer { alpha = shown.value }
                    .then(if (isShown) Modifier else Modifier.clearAndSetSemantics { })
            )
        }
    }
}

/** La place vide respire lentement tant que l'attente suit son cours. */
@Composable
private fun FreeSeat(isWaiting: Boolean, modifier: Modifier = Modifier) {
    val color = ColorPair.SECONDARY_FIELD.foreground
    val breath = if (isWaiting && BeefMotion.isAllowed()) {
        rememberInfiniteTransition(label = "FreeSeat")
            .animateFloat(1f, FAINTEST, BeefMotion.breath, label = "FreeSeatAlpha")
    } else {
        null
    }
    Canvas(modifier.size(34.dp).graphicsLayer { alpha = breath?.value ?: 1f }) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
        val stroke = Stroke(2.dp.toPx(), pathEffect = dash)
        drawCircle(color, radius = (size.minDimension - stroke.width) / 2, style = stroke)
    }
}

private val WaitingSign.sentence: Int
    get() = when (this) {
        WaitingSign.WAITING -> R.string.waiting_line
        WaitingSign.OFFLINE -> R.string.waiting_offline_retry
        WaitingSign.SERVICE_DOWN -> R.string.waiting_service_down_retry
    }

private val WaitingSign.shortSentence: Int
    get() = when (this) {
        WaitingSign.WAITING -> R.string.waiting_line
        WaitingSign.OFFLINE -> R.string.crew_offline
        WaitingSign.SERVICE_DOWN -> R.string.waiting_service_down
    }
