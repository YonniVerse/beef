package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.BeefApplication
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealPhoto
import mg.beef.app.feature.meal.domain.photoRoom

/** Position ou photo. Pour une livraison, la position n'est même pas proposée. */
@Composable
fun ProofStep(
    draft: MealDraft,
    position: PositionStatus,
    onLocate: () -> Unit,
    onChange: ((MealDraft) -> MealDraft) -> Unit
) {
    val files = (LocalContext.current.applicationContext as BeefApplication).services.photoFiles
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        if (draft.mode.acceptsPosition) PositionProof(draft, position, onLocate)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (draft.mode.acceptsPosition) Text(stringResource(R.string.photos_title), style = BeefText.cardTitle)
            val reason = if (draft.mode.acceptsPosition) R.string.proof_photo_reason else R.string.proof_delivery_reason
            Text(stringResource(reason), color = ColorPair.SECONDARY.foreground)
            PhotoGrid(
                photos = draft.photoIds.map { id ->
                    val address = files.fileOf(id).toURI().toString()
                    MealPhoto(id, address, address, draft.authorId, isSent = false)
                },
                clickLabel = stringResource(R.string.photo_remove),
                onClick = { photo -> onChange { it.copy(photoIds = it.photoIds - photo.id) } }
            )
            if (draft.photoIds.isNotEmpty()) {
                Text(stringResource(R.string.photo_remove_hint), color = ColorPair.SECONDARY.foreground)
            }
            PhotoButtons(draft.photoRoom, onAdded = { ids -> onChange { it.copy(photoIds = it.photoIds + ids) } })
        }
    }
}

@Composable
private fun PositionProof(draft: MealDraft, position: PositionStatus, onLocate: () -> Unit) {
    val text = when {
        draft.isPositionProven -> R.string.proof_position_found
        position == PositionStatus.SEARCHING -> R.string.proof_position_searching
        position == PositionStatus.FAR -> R.string.proof_position_far
        position == PositionStatus.NOT_FOUND -> R.string.proof_position_missing
        position == PositionStatus.REFUSED -> R.string.proof_position_refused
        else -> R.string.proof_position_reason
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.proof_position_title), style = BeefText.cardTitle)
        Text(stringResource(text), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (!draft.isPositionProven) {
            BeefButton(
                text = stringResource(R.string.proof_position_action),
                onClick = onLocate,
                isEnabled = position != PositionStatus.SEARCHING,
                style = ButtonStyle.QUIET,
                icon = R.drawable.ic_locate
            )
        }
    }
}
