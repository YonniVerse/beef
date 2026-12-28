package mg.beef.app.feature.signin.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.HomeVeil
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.PhotoCreditsScreen
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.pressable
import mg.beef.app.core.ui.reject
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.message

private val MarkSize = 52.dp
private val BrandShift = 14.dp
private val PromiseShift = 10.dp
private val ActionShift = 8.dp
private val ReasonSwapShift = 6.dp
private val ReasonMinHeight = 46.dp

@Composable
fun SignInScreen(
    uiState: SessionUiState,
    isExpired: Boolean,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    isSignedIn: Boolean = false
) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val signInError = uiState.errorOf(SessionAction.SIGN_IN)
    val isRunning = uiState.isRunning(SessionAction.SIGN_IN)
    val haptics = LocalHapticFeedback.current
    var wasRunning by remember { mutableStateOf(false) }
    LaunchedEffect(isRunning, signInError) {
        if (signInError != null && wasRunning) haptics.reject()
        wasRunning = isRunning
    }
    if (!showCredits) LightSystemIcons()
    Box(modifier.fillMaxSize()) {
        val homeModifier = if (showCredits) Modifier.clearAndSetSemantics { } else Modifier
        SignInHome(
            uiState = uiState,
            isExpired = isExpired,
            isRunning = isRunning,
            isSignedIn = isSignedIn,
            isVisible = !showCredits,
            onSignIn = onSignIn,
            onOpenCredits = { showCredits = true },
            modifier = homeModifier
        )
        CreditsOverlay(showCredits) { showCredits = false }
    }
}

@Composable
private fun SignInHome(
    uiState: SessionUiState,
    isExpired: Boolean,
    isRunning: Boolean,
    isSignedIn: Boolean,
    isVisible: Boolean,
    onSignIn: () -> Unit,
    onOpenCredits: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize()) {
        PhotoWall(isVisible = isVisible)
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Column(Modifier.fillMaxWidth()) {
                BrandHeader(Modifier.entrance(0L, BrandShift))
                Text(
                    text = stringResource(R.string.sign_in_promise),
                    color = TintedPage.text,
                    style = BeefText.sheetTitle,
                    modifier = Modifier.padding(top = 8.dp, bottom = 28.dp)
                        .entrance(BeefMotion.ENTRY_PROMISE_DELAY_MILLIS, PromiseShift)
                )
                SignInActions(
                    uiState = uiState,
                    isExpired = isExpired,
                    isRunning = isRunning,
                    isSignedIn = isSignedIn,
                    onSignIn = onSignIn,
                    onOpenCredits = onOpenCredits,
                    modifier = Modifier.entrance(BeefMotion.ENTRY_ACTION_DELAY_MILLIS, ActionShift)
                )
            }
        }
    }
}

@Composable
private fun BrandHeader(modifier: Modifier = Modifier) {
    Column(modifier) {
        Image(
            painter = painterResource(R.drawable.ic_mark),
            contentDescription = null,
            colorFilter = ColorFilter.tint(HomeVeil.mark),
            modifier = Modifier.size(MarkSize)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            color = TintedPage.text,
            style = BeefText.brand,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun SignInActions(
    uiState: SessionUiState,
    isExpired: Boolean,
    isRunning: Boolean,
    isSignedIn: Boolean,
    onSignIn: () -> Unit,
    onOpenCredits: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // La note de l'autre compte a sa propre question.
        val error = uiState.errorOf(SessionAction.SIGN_IN)?.takeIf { it != SessionError.UNFINISHED_ENTRY }
        val messageRes = error?.message ?: when {
            uiState.isAccountDeleted -> R.string.sign_in_account_deleted
            isExpired -> R.string.sign_in_expired
            else -> R.string.sign_in_reason
        }
        SignInReason(stringResource(messageRes), isError = error != null)
        Spacer(Modifier.height(16.dp))
        val (labelRes, buttonState) = when {
            isSignedIn -> R.string.sign_in_done to ButtonState.DONE
            isRunning -> R.string.sign_in_running to ButtonState.WAITING
            else -> R.string.sign_in_action to ButtonState.READY
        }
        BeefButton(
            text = stringResource(labelRes),
            onClick = onSignIn,
            isEnabled = !uiState.isBusy && !isSignedIn,
            style = ButtonStyle.ON_TINT,
            state = buttonState
        )
        Spacer(Modifier.height(4.dp))
        CreditsButton(onOpenCredits)
    }
}

@Composable
private fun SignInReason(text: String, isError: Boolean) {
    val shiftPx = with(LocalDensity.current) { ReasonSwapShift.roundToPx() }
    val isMotionAllowed = BeefMotion.isAllowed()
    Box(Modifier.fillMaxWidth().heightIn(min = ReasonMinHeight), contentAlignment = Alignment.BottomStart) {
        AnimatedContent(
            targetState = text to isError,
            transitionSpec = {
                if (isMotionAllowed) {
                    (slideInVertically(BeefMotion.state()) { shiftPx } + fadeIn(BeefMotion.state())) togetherWith
                        (slideOutVertically(BeefMotion.quick()) { -shiftPx } + fadeOut(BeefMotion.quick()))
                } else {
                    fadeIn(BeefMotion.fade()) togetherWith fadeOut(BeefMotion.quick())
                }
            },
            label = "SignInReason"
        ) { (shown, bad) ->
            Text(
                text = shown,
                color = TintedPage.text,
                fontWeight = if (bad) FontWeight.SemiBold else FontWeight.Normal,
                modifier = if (bad) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
            )
        }
    }
}

@Composable
private fun CreditsButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.heightIn(min = 48.dp).pressable(onClick).padding(horizontal = 12.dp)
    ) {
        Text(
            text = stringResource(R.string.photo_credits_action),
            color = TintedPage.text,
            style = BeefText.label,
            textDecoration = TextDecoration.Underline
        )
    }
}

@Composable
private fun CreditsOverlay(isShown: Boolean, onClose: () -> Unit) {
    BackHandler(enabled = isShown, onBack = onClose)
    val isMotionAllowed = BeefMotion.isAllowed()
    AnimatedVisibility(
        visible = isShown,
        enter = if (isMotionAllowed) slideInVertically(BeefMotion.surface()) { it } else fadeIn(BeefMotion.fade()),
        exit = if (isMotionAllowed) slideOutVertically(BeefMotion.close()) { it } else fadeOut(BeefMotion.fade())
    ) {
        PhotoCreditsScreen(onClose = onClose)
    }
}

@Composable
private fun Modifier.entrance(delayMillis: Long, shift: Dp): Modifier {
    if (!BeefMotion.isAllowed()) return this
    val progress = remember { Animatable(0f) }
    val shiftPx = with(LocalDensity.current) { shift.toPx() }
    LaunchedEffect(Unit) {
        if (delayMillis > 0L) delay(delayMillis)
        progress.animateTo(1f, BeefMotion.surface())
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * shiftPx
    }
}
