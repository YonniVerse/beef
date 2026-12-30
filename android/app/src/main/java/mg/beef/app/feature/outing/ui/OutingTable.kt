package mg.beef.app.feature.outing.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.EmptyPlate
import mg.beef.app.core.ui.PhotoPlate
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.tone
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.CrewTable
import mg.beef.app.feature.session.ui.TableFace
import mg.beef.app.feature.session.ui.faceSide
import mg.beef.app.feature.session.ui.seatAround
import mg.beef.app.feature.session.ui.selfFirst

private const val TABLE_HEIGHT = 412f
private const val TABLE_CENTER = TABLE_HEIGHT / 2
private const val PLATE = 196f

/** Une chaise s'approche de la table ou s'en éloigne avec la réponse. */
@Suppress("MagicNumber")
private enum class Chair(val distance: Float, val scale: Float, val alpha: Float) {
    SEATED(138f, 1f, 1f),
    PUSHED_BACK(162f, 0.84f, 0.62f),
    AWAY(172f, 0.72f, 0.3f)
}

private val OutingAnswer?.chair: Chair
    get() = when (this) {
        OutingAnswer.PRESENT -> Chair.SEATED
        OutingAnswer.MAYBE, null -> Chair.PUSHED_BACK
        OutingAnswer.ABSENT -> Chair.AWAY
    }

/** Tout le groupe autour du lieu choisi. Les couleurs ne disent rien seules : la phrase dessous nomme chacun. */
@Composable
fun OutingTable(outing: PlannedOuting, place: Place?, crew: Crew, modifier: Modifier = Modifier) {
    val people = crew.members.selfFirst(crew)
    CrewTable(TABLE_HEIGHT, modifier) { unit ->
        val plate = Modifier.align(Alignment.TopCenter).offset(y = unit * (TABLE_CENTER - PLATE / 2)).size(unit * PLATE)
        if (place == null) EmptyPlate(plate) else PlacePlate(place, plate)
        people.forEachIndexed { index, member ->
            key(member.id) { Guest(member, crew, outing, index, unit) }
        }
    }
}

@Composable
private fun PlacePlate(place: Place, modifier: Modifier) {
    // La vignette, déjà là, attend la grande.
    val isLargeReady = rememberPhoto(place.largePhoto) != null
    PhotoPlate(if (isLargeReady) place.largePhoto else place.photo, place.name, place.tone, modifier)
}

@Composable
private fun BoxScope.Guest(member: CrewMember, crew: Crew, outing: PlannedOuting, index: Int, unit: Dp) {
    val chair = outing.answers[member.id].chair
    val distance by moving(chair.distance)
    val scale by moving(chair.scale)
    val alpha by moving(chair.alpha)
    val count = crew.members.size
    val name = if (member.id == crew.selfId) stringResource(R.string.member_self, member.name) else member.name
    val spoken = stringResource(R.string.outing_guest, name, stringResource(outing.stateOf(member)))
    TableFace(member, crew, unit * faceSide(count), unit, spoken) {
        seatAround(TABLE_CENTER, index, count, distance).copy(scale = scale, alpha = alpha.coerceIn(0f, 1f))
    }
}

@Composable
private fun moving(target: Float) =
    animateFloatAsState(target, if (BeefMotion.isAllowed()) BeefMotion.surface() else snap(), label = "Chair")

/** Qui propose n'a pas à se faire reprocher son silence. */
@StringRes
private fun PlannedOuting.stateOf(member: CrewMember): Int = when (answers[member.id]) {
    OutingAnswer.PRESENT -> R.string.outing_member_present
    OutingAnswer.MAYBE -> R.string.outing_member_maybe
    OutingAnswer.ABSENT -> R.string.outing_member_absent
    null -> if (member.id == authorId) R.string.outing_member_author else R.string.outing_member_pending
}
