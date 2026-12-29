package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import mg.beef.app.BeefApplication
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.EmptyPlate
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealPhoto
import mg.beef.app.feature.meal.domain.photoRoom

private val EmptyPlateSize = 220.dp

/** La photo du repas. Sur place, la position peut la remplacer ; pour une livraison, elle n'est même pas proposée. */
@Composable
fun ProofStep(
    draft: MealDraft,
    position: PositionStatus,
    onLocate: () -> Unit,
    onChange: ((MealDraft) -> MealDraft) -> Unit
) {
    val files = (LocalContext.current.applicationContext as BeefApplication).services.photoFiles
    val photos = draft.photoIds.map { id ->
        val address = files.fileOf(id).toURI().toString()
        MealPhoto(id, address, address, draft.authorId, isSent = false)
    }
    val remove = { photo: MealPhoto -> onChange { it.copy(photoIds = it.photoIds - photo.id) } }
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(
            text = stringResource(R.string.record_photo_title),
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            style = BeefText.placeTitle
        )
        if (photos.isEmpty()) {
            EmptyPlate(Modifier.padding(vertical = 24.dp).size(EmptyPlateSize))
        } else {
            FirstPhoto(photos.first(), remove)
            PhotoGrid(
                photos = photos.drop(1),
                clickLabel = stringResource(R.string.photo_remove),
                onClick = remove,
                isRemoving = true,
                firstNumber = 2
            )
        }
        PhotoButtons(draft.photoRoom, onAdded = { ids -> onChange { it.copy(photoIds = it.photoIds + ids) } })
        if (draft.mode.acceptsPosition) PositionLine(draft, position, onLocate)
    }
}

@Composable
private fun FirstPhoto(photo: MealPhoto, onRemove: (MealPhoto) -> Unit) {
    val name = stringResource(R.string.photo_number, 1)
    Box(contentAlignment = Alignment.TopEnd) {
        PhotoOrInitial(
            path = photo.thumbnail,
            name = "",
            tone = ColorPair.FIELD.background,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp))
                .semantics { contentDescription = name }
        )
        RoundButton(
            icon = R.drawable.ic_close,
            description = stringResource(R.string.profile_photo_remove),
            onClick = { onRemove(photo) },
            modifier = Modifier.padding(12.dp)
        )
    }
}

/** Dit où en est la position, et propose de s'en servir tant qu'elle n'a rien prouvé. */
@Composable
private fun PositionLine(draft: MealDraft, position: PositionStatus, onLocate: () -> Unit) {
    val text = when {
        draft.isPositionProven -> R.string.proof_position_found
        position == PositionStatus.SEARCHING -> R.string.proof_position_searching
        position == PositionStatus.FAR -> R.string.proof_position_far
        position == PositionStatus.NOT_FOUND -> R.string.proof_position_missing
        position == PositionStatus.REFUSED -> R.string.proof_position_refused
        draft.photoIds.isNotEmpty() -> return
        else -> R.string.proof_position_reason
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(text),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = ColorPair.SECONDARY.foreground,
            textAlign = TextAlign.Center
        )
        if (!draft.isPositionProven && position != PositionStatus.SEARCHING) {
            TextLink(stringResource(R.string.proof_position_action), onLocate)
        }
    }
}
