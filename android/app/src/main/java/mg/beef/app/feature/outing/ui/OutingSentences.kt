package mg.beef.app.feature.outing.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.place.ui.namesTogether
import mg.beef.app.feature.session.domain.Crew

/** Au-delà, un nombre se lit mieux qu'une liste. */
private const val MAX_NAMES = 4

/** Une même idée selon qui elle concerne : moi, une personne, plusieurs, ou plusieurs avec moi. */
private class Wording(
    @param:StringRes val self: Int,
    @param:StringRes val one: Int,
    @param:StringRes val several: Int,
    @param:StringRes val withSelf: Int
)

private val Hesitating = Wording(
    R.string.outing_maybe_self,
    R.string.outing_maybe_one,
    R.string.outing_maybe_several,
    R.string.outing_maybe_with_self
)
private val Missing = Wording(
    R.string.outing_absent_self,
    R.string.outing_absent_one,
    R.string.outing_absent_several,
    R.string.outing_absent_with_self
)
private val Coming = Wording(
    R.string.outing_coming_self,
    R.string.outing_coming_one,
    R.string.outing_coming_several,
    R.string.outing_coming_with_self
)

/** Vide si cette personne n'est plus dans le groupe. */
@Composable
fun PlannedOuting.authorSentence(crew: Crew): String? = when {
    authorId == crew.selfId -> stringResource(R.string.outing_author_self)
    else -> crew.members.find { it.id == authorId }?.let { stringResource(R.string.outing_author, it.name) }
}

@Composable
fun PlannedOuting.comingSentence(crew: Crew): String {
    val count = crew.members.count { answers[it.id] == OutingAnswer.PRESENT }
    return when {
        count == 0 -> stringResource(R.string.outing_coming_none)

        count <= MAX_NAMES -> Coming.sentence(this, crew, OutingAnswer.PRESENT).orEmpty()

        else -> {
            val isIncluded = answers[crew.selfId] == OutingAnswer.PRESENT
            stringResource(if (isIncluded) R.string.outing_coming_count_self else R.string.outing_coming_count, count)
        }
    }
}

/** Qui hésite, qui ne vient pas, puis qui n'a rien dit. */
@Composable
fun PlannedOuting.othersSentence(crew: Crew): String {
    val sentences = listOfNotNull(
        Hesitating.sentence(this, crew, OutingAnswer.MAYBE),
        Missing.sentence(this, crew, OutingAnswer.ABSENT),
        waitingSentence(crew)
    )
    return if (sentences.isEmpty()) stringResource(R.string.outing_all_answered) else sentences.joinToString(" ")
}

@Composable
private fun PlannedOuting.waitingSentence(crew: Crew): String? {
    // Qui propose n'a pas à se faire reprocher son silence, sauf à soi-même.
    val silent = crew.members.filter { answers[it.id] == null && (it.id != authorId || it.id == crew.selfId) }
    val names = silent.filter { it.id != crew.selfId }.map { it.name }
    val isSelfSilent = names.size < silent.size
    val others = when {
        names.isEmpty() -> null
        names.size > MAX_NAMES -> stringResource(R.string.outing_waiting_count, names.size)
        else -> stringResource(R.string.outing_waiting, together(names))
    }
    val self = if (isSelfSilent) stringResource(R.string.outing_waiting_self) else null
    return listOfNotNull(self, others).joinToString(" ").ifEmpty { null }
}

@Composable
private fun Wording.sentence(outing: PlannedOuting, crew: Crew, answer: OutingAnswer): String? {
    val (mine, others) = crew.members.filter { outing.answers[it.id] == answer }.partition { it.id == crew.selfId }
    val names = others.map { it.name }
    return when {
        mine.isEmpty() && names.isEmpty() -> null
        names.isEmpty() -> stringResource(self)
        mine.isNotEmpty() -> stringResource(withSelf, names.joinToString())
        names.size == 1 -> stringResource(one, names.first())
        else -> stringResource(several, together(names))
    }
}

@Composable
private fun together(names: List<String>): String = if (names.size == 1) names.first() else namesTogether(names)
