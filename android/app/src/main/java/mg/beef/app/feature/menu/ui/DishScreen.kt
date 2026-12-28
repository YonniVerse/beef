package mg.beef.app.feature.menu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishForm
import mg.beef.app.feature.menu.domain.DishFormError

/** [known] est le plat à corriger, ou `null` pour un ajout. */
@Composable
fun DishScreen(
    placeId: String,
    menu: List<Dish>,
    known: Dish?,
    onClose: () -> Unit,
    viewModel: DishViewModel = viewModel(factory = DishViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val fields = rememberSaveable(saver = DishFields.Saver) { DishFields.of(known?.let(DishForm::of) ?: DishForm()) }
    LaunchedEffect(uiState.savedId) { if (uiState.savedId != null) onClose() }
    PageFrame(
        title = stringResource(if (known == null) R.string.dish_add_title else R.string.dish_correct_title),
        onClose = onClose,
        action = {
            uiState.error?.let { ErrorMessage(stringResource(it.message)) }
            BeefButton(
                text = stringResource(if (known == null) R.string.dish_add_action else R.string.dish_correct_action),
                onClick = { viewModel.save(placeId, fields.toForm(), menu, known) }
            )
        }
    ) {
        DishFormFields(fields)
    }
}

@Composable
private fun DishFormFields(fields: DishFields) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(stringResource(R.string.dish_shared_reason), color = ColorPair.SECONDARY.foreground)
        TextLine(fields.name, R.string.dish_name_label, DishForm.MAX_NAME)
        CategoryChoice(fields.category, onSelect = { fields.category = it })
        SizeFields(fields)
        TextLine(fields.ingredients, R.string.dish_ingredients_label, DishForm.MAX_INGREDIENTS)
        TextLine(fields.section, R.string.dish_section_label, DishForm.MAX_SECTION)
        TagChoice(fields.tags, onChange = { fields.tags = it })
        TextLine(fields.note, R.string.dish_note_label, DishForm.MAX_NOTE)
    }
}

@Composable
fun TextLine(state: TextFieldState, label: Int, maxLength: Int, modifier: Modifier = Modifier) {
    BeefField(
        state = state,
        label = stringResource(label),
        maxLength = maxLength,
        onSubmit = { },
        modifier = modifier,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        )
    )
}

private val DishFormError.message: Int
    get() = when (this) {
        DishFormError.INVALID_NAME -> R.string.error_dish_name
        DishFormError.SIZE_NAMES -> R.string.error_dish_size_names
        DishFormError.INVALID_PRICE -> R.string.error_dish_price
        DishFormError.ALREADY_KNOWN -> R.string.error_dish_already_known
    }
