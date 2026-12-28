package mg.beef.app.feature.addplace.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.addplace.domain.PlaceEdit
import mg.beef.app.feature.addplace.domain.PlaceEditError
import mg.beef.app.feature.addplace.domain.PlaceName
import mg.beef.app.feature.map.ui.MapCamera
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

/** Ce que la personne écrit, le temps de la page. */
private class PlaceFields(val name: TextFieldState, val address: TextFieldState, type: MutableState<PlaceType>) {
    var type by type
}

@Composable
private fun rememberPlaceFields(place: Place) = PlaceFields(
    name = rememberTextFieldState(place.name),
    address = rememberTextFieldState(place.address.orEmpty()),
    type = rememberSaveable { mutableStateOf(place.type) }
)

/** Corriger un lieu que j'ai ajouté. [locationPicker] reçoit le plan, dont le centre donne la position. */
@Composable
fun EditPlaceScreen(
    place: Place,
    onClose: () -> Unit,
    onSave: (Place) -> Unit,
    locationPicker: @Composable (MapCamera, GeoPoint) -> Unit = { camera, start ->
        LocationPicker(camera, start, found = null)
    }
) {
    val camera = remember { MapCamera() }
    val fields = rememberPlaceFields(place)
    var error by rememberSaveable { mutableStateOf<PlaceEditError?>(null) }
    val submit = {
        val position = camera.center ?: place.position
        val edit = PlaceEdit(fields.name.text.toString(), fields.address.text.toString(), fields.type, position)
        error = edit.problem()
        if (error == null) onSave(edit.applyTo(place))
    }
    PageFrame(
        title = stringResource(R.string.place_edit_title),
        onClose = onClose,
        action = {
            if (error == PlaceEditError.OUT_OF_CITY) ErrorMessage(stringResource(R.string.error_place_out_of_city))
            BeefButton(stringResource(R.string.facts_save), submit)
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            FieldList(fields, isNameRefused = error == PlaceEditError.INVALID_NAME, submit)
            locationPicker(camera, place.position)
            Text(stringResource(R.string.place_edit_position), color = ColorPair.SECONDARY.foreground)
        }
    }
}

@Composable
private fun FieldList(fields: PlaceFields, isNameRefused: Boolean, onSubmit: () -> Unit) {
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    BeefField(
        state = fields.name,
        label = stringResource(R.string.place_name_label),
        maxLength = PlaceName.MAX_LENGTH,
        onSubmit = onSubmit,
        errorMessage = if (isNameRefused) stringResource(R.string.error_invalid_place_name) else null,
        keyboardOptions = words
    )
    TypeChoice(fields.type, onSelect = { fields.type = it })
    BeefField(
        state = fields.address,
        label = stringResource(R.string.place_address_label),
        maxLength = PlaceEdit.MAX_ADDRESS_LENGTH,
        onSubmit = onSubmit,
        keyboardOptions = words
    )
}
