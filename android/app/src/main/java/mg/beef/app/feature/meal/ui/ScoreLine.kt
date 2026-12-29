package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.MAX_SCORE
import mg.beef.app.feature.meal.domain.PersonScore
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

private val LineFace = 44.dp
private val FaceOverlap = 12.dp

/** Les visages posés de 1 à 5 sur une ligne : l'écart se voit avant de se lire. Même note, même colonne. */
@Composable
fun ScoreLine(scores: List<PersonScore>, words: List<String>, crew: Crew, modifier: Modifier = Modifier) {
    val track = ColorPair.SECONDARY_FIELD.foreground.copy(alpha = TRACK_ALPHA)
    // La phrase de la carte dit déjà qui a donné quoi.
    Column(modifier.clearAndSetSemantics { }) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth().drawBehind { drawTrack(track) }
        ) {
            for (score in 1..MAX_SCORE) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(-FaceOverlap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).heightIn(min = LineFace)
                ) {
                    scores.filter { it.score == score }.forEach { person ->
                        val member = CrewMember(person.userId, person.name)
                        MemberFaces(listOf(member), crew, ring = ColorPair.FIELD.background, size = LineFace)
                    }
                }
            }
        }
        Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(12.dp)) {
            val color = ColorPair.SECONDARY_FIELD.foreground
            Text(words.first(), Modifier.weight(1f), color = color, style = BeefText.small)
            Text(words.last(), Modifier.weight(1f), color = color, style = BeefText.small, textAlign = TextAlign.End)
        }
    }
}

private const val TRACK_ALPHA = 0.35f

/** Du milieu de la première colonne à celui de la dernière, avec un point par note. */
private fun DrawScope.drawTrack(color: Color) {
    val column = size.width / MAX_SCORE
    val y = size.height - LineFace.toPx() / 2
    drawLine(color, Offset(column / 2, y), Offset(size.width - column / 2, y), 4.dp.toPx(), StrokeCap.Round)
    repeat(MAX_SCORE) { drawCircle(color, 5.dp.toPx(), Offset(column * it + column / 2, y)) }
}
