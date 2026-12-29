package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.feature.meal.domain.MealPhoto

private val HeroHeight = 300.dp
private val HeaderHeight = 68.dp

/** Page d'un repas : sa photo tout en haut, sous les boutons, puis [content], et l'action principale en bas. */
@Composable
fun MealPage(
    photo: MealPhoto?,
    exits: MealPageExits,
    action: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scroll = rememberScrollState()
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    val heroEnd = with(LocalDensity.current) { HeroHeight.roundToPx() } - statusBar
    val isOverPhoto by remember(photo == null, heroEnd) { derivedStateOf { photo != null && scroll.value < heroEnd } }
    if (isOverPhoto) LightSystemIcons()
    // L'écran du dessous reste vivant : aucun appui ne doit l'atteindre.
    Column(Modifier.fillMaxSize().pointerInput(Unit) { }.background(ColorPair.BODY.background)) {
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                if (photo == null) {
                    Spacer(Modifier.statusBarsPadding().height(HeaderHeight))
                } else {
                    HeroPhoto(photo) { exits.onOpenPhoto(photo) }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.sidePadding().padding(top = if (photo == null) 4.dp else 20.dp, bottom = 12.dp),
                    content = content
                )
            }
            // Une fois la photo passée, le texte ne défile pas derrière l'heure du téléphone.
            if (!isOverPhoto) {
                Box(
                    Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(ColorPair.BODY.background)
                )
            }
            MealHeader(exits)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.sidePadding().navigationBarsPadding().padding(vertical = 12.dp),
            content = action
        )
    }
}

class MealPageExits(val onClose: () -> Unit, val onEdit: () -> Unit, val onOpenPhoto: (MealPhoto) -> Unit)

@Composable
private fun Modifier.sidePadding(): Modifier =
    fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .padding(horizontal = 20.dp)

@Composable
private fun MealHeader(exits: MealPageExits) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        RoundButton(R.drawable.ic_close, stringResource(R.string.close_action), exits.onClose)
        ChoiceChip(
            label = stringResource(R.string.meal_edit),
            isSelected = false,
            modifier = Modifier.clickable(role = Role.Button, onClick = exits.onEdit),
            rest = ColorPair.BODY
        )
    }
}

@Composable
private fun HeroPhoto(photo: MealPhoto, onOpen: () -> Unit) {
    val name = stringResource(R.string.photo_number, 1)
    PhotoOrInitial(
        path = photo.thumbnail,
        name = "",
        tone = ColorPair.FIELD.background,
        modifier = Modifier
            .fillMaxWidth()
            .height(HeroHeight)
            .clickable(onClickLabel = stringResource(R.string.photo_open), onClick = onOpen)
            .semantics { contentDescription = name }
    )
}
