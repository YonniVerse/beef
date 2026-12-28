package mg.beef.app.feature.place.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.tick
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

/** Cœur plein si le lieu est dans mes favoris. Le rouge reste réservé à ce qui est goûté. */
@Composable
fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    RoundButton(
        icon = if (isFavorite) R.drawable.ic_favorite_on else R.drawable.ic_favorite,
        description = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
        onClick = {
            haptics.tick()
            onToggle()
        },
        modifier = modifier
    )
}

/** Un ancien membre n'y figure plus. */
fun Place.fansIn(crew: Crew): List<CrewMember> = crew.members.filter { it.id in fanIds }

/** « Toi et Bao avez envie d'y aller. » */
@Composable
fun Place.fansSentence(crew: Crew): String {
    val others = fansIn(crew).filter { it.id != crew.selfId }.map { it.name }
    val names = if (isFavorite && others.isNotEmpty()) listOf(stringResource(R.string.fans_self)) + others else others
    return when {
        names.isEmpty() -> stringResource(if (isFavorite) R.string.fans_only_self else R.string.fans_none)
        isFavorite -> stringResource(R.string.fans_with_self, namesTogether(names))
        names.size == 1 -> stringResource(R.string.fans_one, names.first())
        else -> stringResource(R.string.fans_several, namesTogether(names))
    }
}

/** « Ana, Bao et Koto », pour deux noms au moins. */
@Composable
private fun namesTogether(names: List<String>): String =
    stringResource(R.string.names_and, names.dropLast(1).joinToString(), names.last())
