package mg.beef.app.feature.place.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.place.domain.Usual
import mg.beef.app.feature.place.domain.UsualExtras

/** Ce que la bande a constaté à emporter ou en livraison, avec le nombre de repas qui le disent. */
@Composable
fun PlaceHabits(usual: UsualExtras, modifier: Modifier = Modifier) {
    if (usual.isEmpty) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        usual.wait?.let {
            HabitLine(stringResource(R.string.usual_wait, stringResource(R.string.minutes, it.median)), it)
        }
        usual.packaging?.let { HabitLine(stringResource(R.string.usual_packaging, ariary(it.median)), it) }
        usual.delivery?.let { HabitLine(stringResource(R.string.usual_delivery, ariary(it.median)), it) }
    }
}

@Composable
private fun HabitLine(habit: String, usual: Usual) {
    val basis = pluralStringResource(R.plurals.usual_basis, usual.mealCount, usual.mealCount)
    Text(stringResource(R.string.usual_line, habit, basis), color = TintedPage.text)
}
