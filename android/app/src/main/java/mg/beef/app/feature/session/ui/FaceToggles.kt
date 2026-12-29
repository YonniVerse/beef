package mg.beef.app.feature.session.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.pressableScale
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

private const val PER_ROW = 3
private const val PER_ROW_LARGE_TEXT = 2
private const val ABSENT_ALPHA = 0.35f
private val LargeFace = 92.dp
private val SmallFace = 52.dp

/** Des visages à toucher pour dire qui en est. [lockedId] en est toujours. */
class FaceChoice(val members: List<CrewMember>, val chosenIds: Set<String>, val lockedId: String)

/** En grand, avec les noms. Les absents restent là, éteints. */
@Composable
fun FaceToggles(choice: FaceChoice, crew: Crew, modifier: Modifier = Modifier, onToggle: (String) -> Unit) {
    val perRow = if (isLargeText()) PER_ROW_LARGE_TEXT else PER_ROW
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        choice.members.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { member ->
                    val isChosen = member.id in choice.chosenIds
                    val name = if (member.id == crew.selfId) stringResource(R.string.crew_self) else member.name
                    val color = if (isChosen) ColorPair.BODY.foreground else ColorPair.SECONDARY.foreground
                    FaceCell(name, name, Modifier.weight(1f).faceToggle(choice, member, onToggle), color) {
                        CheckedFace(member, crew, isChosen, LargeFace, ColorPair.BODY.background)
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** En petit, dans une carte, suivis de [note]. */
@Composable
fun SmallFaceToggles(choice: FaceChoice, crew: Crew, note: String, onToggle: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        choice.members.forEach { member ->
            val name = if (member.id == crew.selfId) stringResource(R.string.crew_self) else member.name
            Box(Modifier.faceToggle(choice, member, onToggle).semantics { contentDescription = name }) {
                CheckedFace(member, crew, member.id in choice.chosenIds, SmallFace, ColorPair.FIELD.background)
            }
        }
        Text(note, color = ColorPair.FIELD.foreground, style = BeefText.label)
    }
}

@Composable
private fun Modifier.faceToggle(choice: FaceChoice, member: CrewMember, onToggle: (String) -> Unit): Modifier {
    val interactions = remember { MutableInteractionSource() }
    return pressableScale(interactions).toggleable(
        value = member.id in choice.chosenIds,
        interactionSource = interactions,
        indication = null,
        enabled = member.id != choice.lockedId,
        role = Role.Checkbox,
        onValueChange = { onToggle(member.id) }
    )
}

@Composable
private fun CheckedFace(member: CrewMember, crew: Crew, isChosen: Boolean, size: Dp, ground: Color) {
    val presence = animateFloatAsState(if (isChosen) 1f else 0f, BeefMotion.release())
    Box(contentAlignment = Alignment.BottomEnd) {
        MemberFaces(
            members = listOf(member),
            crew = crew,
            modifier = Modifier
                .clearAndSetSemantics { }
                .graphicsLayer { alpha = lerp(ABSENT_ALPHA, 1f, presence.value.coerceIn(0f, 1f)) },
            ring = ground,
            size = size
        )
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = ColorPair.SELECTED.foreground,
            modifier = Modifier
                .graphicsLayer {
                    alpha = presence.value.coerceIn(0f, 1f)
                    scaleX = lerp(ABSENT_ALPHA, 1f, presence.value)
                    scaleY = scaleX
                }
                .background(ground, CircleShape)
                .padding(3.dp)
                .background(ColorPair.SELECTED.background, CircleShape)
                .padding(3.dp)
                .size(size / BADGE_SHARE)
        )
    }
}

/** La coche mesure un cinquième du visage. */
private const val BADGE_SHARE = 5
