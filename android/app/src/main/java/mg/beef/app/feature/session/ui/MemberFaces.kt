package mg.beef.app.feature.session.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.MemberColors
import mg.beef.app.core.ui.initialOf
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

private const val MAX_FACES = 4
private val FaceOverlap = 9.dp
private val LargeFace = 60.dp

/** Initiales qui se chevauchent un peu, chacune de la même couleur partout. TalkBack lit les noms entiers. */
@Composable
fun MemberFaces(
    members: List<CrewMember>,
    crew: Crew,
    modifier: Modifier = Modifier,
    ring: Color = ColorPair.BODY.background,
    size: Dp = 34.dp
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(-FaceOverlap),
        modifier = modifier.clearAndSetSemantics { contentDescription = members.joinToString { it.name } }
    ) {
        members.take(MAX_FACES).forEach { member ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .background(crew.colorOf(member), CircleShape)
                    .border(2.dp, ring, CircleShape)
            ) {
                val style = if (size < LargeFace) BeefText.face else BeefText.sheetTitle
                Text(initialOf(member.name), color = Color.White, style = style)
            }
        }
    }
}

// Un ancien membre n'est plus dans la bande : il prend la dernière couleur.
private fun Crew.colorOf(member: CrewMember): Color =
    MemberColors[members.indexOfFirst { it.id == member.id }.mod(MemberColors.size)]
