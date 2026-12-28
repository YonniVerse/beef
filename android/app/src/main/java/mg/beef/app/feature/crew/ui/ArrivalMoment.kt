package mg.beef.app.feature.crew.ui

import android.icu.text.ListFormatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.util.Locale
import kotlinx.coroutines.delay
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.confirm
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

private const val MOMENT_MILLIS = 2_400L
private const val HIDDEN_SCALE = 0.9f
private val FaceSize = 88.dp
private val ArrivalShift = 40.dp

/** Le pote prend sa place à côté de moi, puis l'accueil revient. Un appui passe tout de suite à la suite. */
@Composable
fun ArrivalMoment(arrived: List<CrewMember>, crew: Crew, onShown: () -> Unit, onEnd: () -> Unit) {
    // Tourné en plein milieu, le téléphone montre la fin sans rejouer le mouvement ni la vibration.
    var hasEntered by rememberSaveable { mutableStateOf(false) }
    val entered = remember { Animatable(if (hasEntered) 1f else 0f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (hasEntered) return@LaunchedEffect
        hasEntered = true
        haptics.confirm()
        entered.animateTo(1f, if (BeefMotion.isAllowed()) BeefMotion.surface() else BeefMotion.fade())
    }
    EndWhenSeen(onShown, onEnd)
    BackHandler(onBack = onEnd)
    val title = arrivalTitle(arrived)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .semantics { paneTitle = title }
            .clickable(interactionSource = null, indication = null, onClick = onEnd)
            .background(ColorPair.BODY.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp)
    ) {
        Faces(arrived, crew) { entered.value }
        Text(title, Modifier.semantics { heading() }, style = BeefText.screenTitle, textAlign = TextAlign.Center)
        Text(stringResource(R.string.arrival_next), textAlign = TextAlign.Center)
    }
}

/** Le temps ne compte que si l'écran se voit, et s'allonge pour qui a besoin de plus de temps de lecture. */
@Composable
private fun EndWhenSeen(onShown: () -> Unit, onEnd: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val millis = LocalAccessibilityManager.current
        ?.calculateRecommendedTimeoutMillis(MOMENT_MILLIS, containsText = true) ?: MOMENT_MILLIS
    val currentOnShown by rememberUpdatedState(onShown)
    val currentOnEnd by rememberUpdatedState(onEnd)
    LaunchedEffect(lifecycle, millis) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            currentOnShown()
            delay(millis)
            currentOnEnd()
        }
    }
}

@Composable
private fun Faces(arrived: List<CrewMember>, crew: Crew, entered: () -> Float) {
    val isMotionAllowed = BeefMotion.isAllowed()
    Row(Modifier.padding(bottom = 12.dp)) {
        MemberFaces(listOfNotNull(crew.self), crew, size = FaceSize)
        MemberFaces(
            members = arrived,
            crew = crew,
            size = FaceSize,
            modifier = Modifier.graphicsLayer {
                alpha = entered().coerceIn(0f, 1f)
                if (!isMotionAllowed) return@graphicsLayer
                translationX = (1f - entered()) * ArrivalShift.toPx()
                scaleX = HIDDEN_SCALE + (1f - HIDDEN_SCALE) * entered()
                scaleY = scaleX
            }
        )
    }
}

@Composable
private fun arrivalTitle(arrived: List<CrewMember>): String {
    val names = remember(arrived) { ListFormatter.getInstance(Locale.FRENCH).format(arrived.map { it.name }) }
    return stringResource(if (arrived.size == 1) R.string.arrival_one else R.string.arrival_several, names)
}
