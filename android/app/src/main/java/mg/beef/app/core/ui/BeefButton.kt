package mg.beef.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import mg.beef.app.R

private val ButtonShape = RoundedCornerShape(29.dp)
private val LabelShift = 6.dp
private const val ARC_SWEEP = 270f
private const val FULL_TURN = 360f

/**
 * Un seul bouton [MAIN] par écran. [KEEP] et [DESTROY] ne servent que dans [ConfirmDialog] : près d'une suppression, un
 * bouton coloré semblerait supprimer. [ON_TINT] et [QUIET_ON_TINT] servent sur une page teintée par une photo.
 */
enum class ButtonStyle { MAIN, QUIET, KEEP, DESTROY, ON_TINT, QUIET_ON_TINT }

enum class ButtonState { READY, WAITING, DONE }

/** Le bouton garde ses couleurs pendant l'attente : c'est son texte qui dit ce qui se passe. */
@Composable
fun BeefButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    style: ButtonStyle = ButtonStyle.MAIN,
    state: ButtonState = ButtonState.READY,
    @DrawableRes icon: Int? = null
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isDisabled = !isEnabled && state == ButtonState.READY
    val textColor = style.textColor(isDisabled)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .pressable(onClick, isEnabled, interactions)
            .background(style.background(isDisabled), ButtonShape)
            // Le focus se dessine dans le bouton : ce couple-là reste lisible quel que soit le fond de l'écran.
            .then(if (isFocused) Modifier.padding(4.dp).border(3.dp, textColor, ButtonShape) else Modifier)
            .heightIn(min = 58.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { if (state != ButtonState.READY) liveRegion = LiveRegionMode.Polite }
    ) {
        ButtonLabel(text, state, textColor, icon)
    }
}

@Composable
private fun ButtonLabel(text: String, state: ButtonState, color: Color, @DrawableRes icon: Int?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // L'indicateur reste monté tant que l'état ne change pas : un pourcentage qui monte ne le redémarre pas.
        ButtonMark(state, color, icon)
        ButtonText(text, state, color)
    }
}

@Composable
private fun ButtonMark(state: ButtonState, color: Color, @DrawableRes icon: Int?) {
    when (state) {
        ButtonState.WAITING -> WaitingArc(color)

        ButtonState.DONE -> Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = color)

        ButtonState.READY -> icon?.let {
            Icon(painterResource(it), null, Modifier.size(20.dp), tint = color)
        }
    }
}

@Composable
private fun ButtonText(text: String, state: ButtonState, color: Color) {
    val shiftPx = with(LocalDensity.current) { LabelShift.roundToPx() }
    val isMotionAllowed = BeefMotion.isAllowed()
    AnimatedContent(
        targetState = text to state,
        transitionSpec = {
            when {
                initialState.second == ButtonState.WAITING && targetState.second == ButtonState.WAITING ->
                    EnterTransition.None togetherWith ExitTransition.None

                isMotionAllowed ->
                    (slideInVertically(BeefMotion.state()) { shiftPx } + fadeIn(BeefMotion.state())) togetherWith
                        (slideOutVertically(BeefMotion.quick()) { -shiftPx } + fadeOut(BeefMotion.quick()))

                else -> fadeIn(BeefMotion.fade()) togetherWith fadeOut(BeefMotion.quick())
            }
        },
        label = "ButtonLabel"
    ) { (shownText, shownState) ->
        val style = if (shownState == ButtonState.WAITING) {
            BeefText.action.copy(fontFeatureSettings = "tnum")
        } else {
            BeefText.action
        }
        Text(shownText, color = color, style = style, textAlign = TextAlign.Center)
    }
}

@Composable
private fun WaitingArc(color: Color) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(BeefMotion.WAIT_INDICATOR_DELAY_MILLIS)
        shown.animateTo(1f, BeefMotion.fade())
    }
    val rotation = if (BeefMotion.isAllowed()) {
        val transition = rememberInfiniteTransition(label = "WaitingArc")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = FULL_TURN,
            animationSpec = BeefMotion.waitSpin(),
            label = "WaitingArcAngle"
        )
    } else {
        null
    }
    Canvas(
        Modifier.size(18.dp).graphicsLayer {
            alpha = shown.value
            // Lu ici, l'angle ne recompose pas le bouton à chaque image.
            rotationZ = rotation?.value ?: 0f
        }
    ) {
        drawArc(color, 0f, ARC_SWEEP, useCenter = false, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun ButtonStyle.textColor(isDisabled: Boolean): Color {
    if (isDisabled) return ColorPair.SECONDARY_FIELD.foreground
    return when (this) {
        ButtonStyle.MAIN -> ColorPair.BUTTON.foreground
        ButtonStyle.QUIET -> ColorPair.FIELD.foreground
        ButtonStyle.KEEP -> ColorPair.SELECTED.foreground
        ButtonStyle.DESTROY -> ColorPair.DESTROY.foreground
        ButtonStyle.ON_TINT -> TintedPage.buttonText
        ButtonStyle.QUIET_ON_TINT -> TintedPage.text
    }
}

@Composable
private fun ButtonStyle.background(isDisabled: Boolean): Color {
    if (isDisabled) return ColorPair.SECONDARY_FIELD.background
    return when (this) {
        ButtonStyle.MAIN -> ColorPair.BUTTON.background
        ButtonStyle.QUIET -> ColorPair.FIELD.background
        ButtonStyle.KEEP -> ColorPair.SELECTED.background
        ButtonStyle.DESTROY -> ColorPair.DESTROY.background
        ButtonStyle.ON_TINT -> TintedPage.button
        ButtonStyle.QUIET_ON_TINT -> TintedPage.selectedTab
    }
}
