package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.GainedPart
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.feature.meal.domain.MealGain

/** « 3 nouveaux plats, 43 sur 112 », et la part gagnée à la fin de la barre. */
@Composable
fun GainLine(gain: MealGain, modifier: Modifier = Modifier) {
    // Le pluriel français range zéro avec un : il a sa propre phrase.
    val sentence = if (gain.newCount == 0) {
        stringResource(R.string.reveal_no_new_dish, gain.tastedCount, gain.countedCount)
    } else {
        pluralStringResource(
            R.plurals.reveal_new_dishes,
            gain.newCount,
            gain.newCount,
            gain.tastedCount,
            gain.countedCount
        )
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(sentence, style = BeefText.action)
        ProgressBar(
            fraction = gain.share,
            color = ColorPair.BODY.foreground,
            track = ColorPair.PROGRESS.background,
            gained = GainedPart(gain.newShare, ColorPair.PROGRESS.foreground)
        )
    }
}
