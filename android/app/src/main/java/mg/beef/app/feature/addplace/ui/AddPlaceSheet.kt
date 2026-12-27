package mg.beef.app.feature.addplace.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.addplace.data.LocationPermissions
import mg.beef.app.feature.addplace.data.canLocate
import mg.beef.app.feature.addplace.domain.PlaceName
import mg.beef.app.feature.map.ui.MapCamera
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.PlaceType

/** [start] place le repère tant que la position n'est pas connue, ou si elle est refusée. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaceSheet(
    start: GeoPoint,
    onDismiss: () -> Unit,
    onAdded: (String) -> Unit,
    viewModel: AddPlaceViewModel = viewModel(factory = AddPlaceViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AskLocationOnce(viewModel)
    LaunchedEffect(uiState.addedId) {
        val id = uiState.addedId ?: return@LaunchedEffect
        // Le ViewModel survit au panneau : sans remise à zéro, la prochaine ouverture se refermerait aussitôt.
        viewModel.start()
        onAdded(id)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp),
        containerColor = ColorPair.BODY.background,
        contentColor = ColorPair.BODY.foreground
    ) {
        AddPlaceForm(uiState, start, viewModel::submit)
    }
}

/** La position n'est demandée qu'ici, à l'ouverture du panneau, et pas une deuxième fois si le téléphone tourne. */
@Composable
private fun AskLocationOnce(viewModel: AddPlaceViewModel) {
    val context = LocalContext.current
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
        if (answers.values.any { it }) viewModel.locate() else viewModel.onLocationRefused()
    }
    LaunchedEffect(Unit) {
        if (hasStarted) return@LaunchedEffect
        hasStarted = true
        viewModel.start()
        if (context.canLocate()) viewModel.locate() else request.launch(LocationPermissions)
    }
}

@Composable
private fun AddPlaceForm(uiState: AddPlaceUiState, start: GeoPoint, onSubmit: (String, PlaceType, GeoPoint) -> Unit) {
    val camera = remember { MapCamera() }
    val name = rememberTextFieldState()
    var type by rememberSaveable { mutableStateOf(PlaceType.RESTAURANT) }
    val submit = { onSubmit(name.text.toString(), type, camera.center ?: start) }
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 22.dp)
    ) {
        Text(stringResource(R.string.add_place_title), Modifier.semantics { heading() }, style = BeefText.sheetTitle)
        LocationPicker(camera, start, (uiState.location as? LocationStatus.Found)?.fix?.position)
        Text(
            text = uiState.location.sentence(),
            color = ColorPair.SECONDARY.foreground,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        BeefField(
            state = name,
            label = stringResource(R.string.place_name_label),
            maxLength = PlaceName.MAX_LENGTH,
            onSubmit = submit,
            errorMessage = uiState.error?.let { stringResource(it.message) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            )
        )
        TypeChoice(type, onSelect = { type = it })
        BeefButton(stringResource(R.string.add_place_action), submit)
    }
}

@Composable
private fun LocationStatus.sentence(): String = when (this) {
    LocationStatus.Searching -> stringResource(R.string.location_searching)
    is LocationStatus.Found -> stringResource(R.string.location_found, fix.accuracyMeters)
    LocationStatus.OutOfCity -> stringResource(R.string.location_out_of_city)
    LocationStatus.Refused -> stringResource(R.string.location_refused)
    LocationStatus.NotFound -> stringResource(R.string.location_not_found)
}

private val AddPlaceError.message: Int
    get() = when (this) {
        AddPlaceError.INVALID_NAME -> R.string.error_invalid_place_name
        AddPlaceError.ALREADY_KNOWN -> R.string.error_place_already_known
    }
