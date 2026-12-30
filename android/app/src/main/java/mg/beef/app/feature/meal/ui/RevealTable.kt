package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoPlate
import mg.beef.app.core.ui.PlaceTones
import mg.beef.app.feature.meal.domain.Landing
import mg.beef.app.feature.meal.domain.MAX_SCORE
import mg.beef.app.feature.meal.domain.Reveal
import mg.beef.app.feature.meal.domain.RevealCard
import mg.beef.app.feature.meal.domain.landings
import mg.beef.app.feature.menu.ui.formatScore
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.CrewTable
import mg.beef.app.feature.session.ui.FaceSpot
import mg.beef.app.feature.session.ui.TABLE_WIDTH
import mg.beef.app.feature.session.ui.TableFace
import mg.beef.app.feature.session.ui.faceSide
import mg.beef.app.feature.session.ui.seatAround

private const val TABLE_HEIGHT = 356f
private const val TABLE_CENTER = 178f
private const val PLATE = 190f
private const val SEAT_DISTANCE = 136f
private const val COLUMN = TABLE_WIDTH / MAX_SCORE

/** Bas des visages posés, juste au-dessus de la ligne. */
private const val FLOOR = TABLE_HEIGHT - 12f
private const val STACK_ROOM = 140f
private const val STACK_STEP = 0.76f

/** Au-delà, une même note se range sur deux colonnes plus petites. */
private const val TALLEST_STACK = 4
private const val PAIRED_SCALE = 0.66f

private const val WAITING_PLATE = 0.72f
private const val RAISED_PLATE = 0.56f
private const val PLATE_RISE = 118f
private const val HALF = 0.5f

/** Le groupe autour du plat, puis chacun sur sa note, de 1 à 5. */
@Composable
fun RevealTable(reveal: Reveal, photo: String?, name: String, crew: Crew, timeline: RevealTimeline) {
    val landings = remember(reveal) { reveal.landings() }
    val count = reveal.cards.size
    CrewTable(TABLE_HEIGHT, below = { ScoreAxis(Modifier.graphicsLayer { alpha = timeline.axis.value }) }) { unit ->
        PhotoPlate(
            photo = photo,
            name = name,
            tone = PlaceTones.restaurant,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = unit * (TABLE_CENTER - PLATE / 2))
                .size(unit * PLATE)
                .graphicsLayer {
                    // Elle laisse la place aux visages, puis monte avec le résultat.
                    val raised = timeline.average.value
                    scaleX = lerp(lerp(1f, WAITING_PLATE, timeline.axis.value), RAISED_PLATE, raised)
                    scaleY = scaleX
                    translationY = -raised * PLATE_RISE * unit.toPx()
                }
        )
        reveal.cards.forEachIndexed { index, card ->
            key(card.userId) {
                val seat = seatAround(TABLE_CENTER, index, count, SEAT_DISTANCE)
                val landed = landings[index]?.spot(faceSide(count)) ?: seat.copy(alpha = 0f)
                val turn = timeline.turns[index]
                val isLanded by remember(turn) { derivedStateOf { turn.value > HALF } }
                TableFace(
                    member = CrewMember(card.userId, card.name),
                    crew = crew,
                    side = unit * faceSide(count),
                    unit = unit,
                    description = card.spoken(isLanded),
                    // Le premier arrivé reste devant, en bas de sa pile.
                    modifier = Modifier.zIndex(-index.toFloat())
                ) { seat.towards(landed, turn.value) }
            }
        }
    }
}

@Composable
private fun RevealCard.spoken(isLanded: Boolean): String = when {
    !isLanded -> name
    score == null -> stringResource(R.string.reveal_not_rated, name)
    else -> stringResource(R.string.score_description_text, name, formatScore(score))
}

/** Les visages d'une même note s'empilent, sur une ou deux colonnes. */
private fun Landing.spot(side: Float): FaceSpot {
    val isPaired = crowd > TALLEST_STACK
    val scale = if (isPaired) PAIRED_SCALE else 1f
    val rows = if (isPaired) (crowd + 1) / 2 else crowd
    val row = if (isPaired) rank / 2 else rank
    val isAlone = !isPaired || (rank == crowd - 1 && rank % 2 == 0)
    val shift = if (isAlone) 0f else (rank % 2 - HALF) * side * scale
    val step = minOf(side * scale * STACK_STEP, STACK_ROOM / (rows - 1).coerceAtLeast(1))
    return FaceSpot(
        x = (score - (MAX_SCORE + 1) * HALF) * COLUMN + shift,
        y = FLOOR - side * scale / 2 - row * step,
        scale = scale
    )
}

/** La phrase de chaque visage dit déjà sa note. */
@Composable
private fun ScoreAxis(modifier: Modifier) {
    val color = ColorPair.SECONDARY.foreground
    val track = ColorPair.PROGRESS.background
    val words = scoreWords()
    Column(modifier.clearAndSetSemantics { }) {
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val end = size.width / MAX_SCORE / 2
                    drawLine(track, Offset(end, 0f), Offset(size.width - end, 0f), 6.dp.toPx(), StrokeCap.Round)
                }
                .padding(top = 10.dp)
        ) {
            for (score in 1..MAX_SCORE) {
                Text("$score", Modifier.weight(1f), color, style = BeefText.label, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            Text(words.first(), Modifier.weight(1f), color = color)
            Text(words.last(), Modifier.weight(1f), color = color, textAlign = TextAlign.End)
        }
    }
}
