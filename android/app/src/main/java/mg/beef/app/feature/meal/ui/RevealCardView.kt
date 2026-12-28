package mg.beef.app.feature.meal.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.meal.domain.RevealCard
import mg.beef.app.feature.menu.ui.formatScore
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

private const val HALF_TURN = 180f
private const val HALF = 0.5f

/**
 * Trop faible pour se voir. La perspective demande au téléphone des programmes de dessin longs à préparer :
 * ils le sont ainsi avant l'appui, pas pendant le premier retournement.
 */
private const val WAITING_ANGLE = 0.2f
private const val CAMERA_DISTANCE = 14f
private const val LIFT_SCALE = 0.05f
private val Lift = 14.dp
private val CardShape = RoundedCornerShape(22.dp)

/** Carte d'une personne : son visage au dos, sa note devant. [turn] va de 0 à 1 et se lit au dessin. */
@Composable
fun RevealCardView(card: RevealCard, crew: Crew, turn: Animatable<Float, AnimationVector1D>) {
    val isFront by remember(turn) { derivedStateOf { turn.value > HALF } }
    val name = if (card.userId == crew.selfId) stringResource(R.string.reveal_self) else card.name
    val score = card.score?.let(::formatScore)
    val spoken = when {
        !isFront -> name
        score == null -> stringResource(R.string.reveal_not_rated, name)
        else -> stringResource(R.string.score_description_text, name, score)
    }
    Box(
        Modifier
            .width(100.dp)
            .height(128.dp)
            .graphicsLayer {
                // Soulevée à mi-tour, reposée aux deux bouts.
                val lifted = sin(turn.value.coerceIn(0f, 1f) * PI).toFloat()
                translationY = -lifted * Lift.toPx()
                scaleX = 1f + lifted * LIFT_SCALE
                scaleY = scaleX
                cameraDistance = CAMERA_DISTANCE
                // Le devant se dessine déjà retourné, sinon la note se lirait en miroir.
                val angle = max(turn.value * HALF_TURN, WAITING_ANGLE)
                rotationY = angle - if (turn.value > HALF) HALF_TURN else 0f
            }
            .background(if (isFront) TintedPage.button else TintedPage.selectedTab, CardShape)
            .clearAndSetSemantics { contentDescription = spoken }
    ) {
        val color = if (isFront) TintedPage.buttonText else TintedPage.text
        CardFace(name, color) {
            if (isFront) {
                CardScore(score, color)
            } else {
                // Le vrai prénom : « Toi » n'a pas mon initiale.
                val member = CrewMember(card.userId, card.name)
                MemberFaces(listOf(member), crew, ring = Color.Transparent, size = 56.dp)
            }
        }
    }
}

@Composable
private fun CardFace(name: String, color: Color, mark: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().padding(8.dp)
    ) {
        mark()
        Text(name, color = color, style = BeefText.face, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CardScore(score: String?, color: Color) = if (score == null) {
    Text(stringResource(R.string.score_missing), color = color, textAlign = TextAlign.Center)
} else {
    Text(score, color = color, style = BeefText.placeTitle, maxLines = 1)
}
