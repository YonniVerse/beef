package mg.beef.app.feature.meal.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.MealPhoto

/** Plus de photos que de places : on garde celles qu'on veut avant tout envoi. Les premières sont déjà gardées. */
@Composable
fun PhotoTrim(photoIds: List<String>, room: Int, addressOf: (String) -> String, onKeep: (List<String>) -> Unit) {
    var keptIds by rememberSaveable(photoIds, room) { mutableStateOf(photoIds.take(room)) }
    val title = pluralStringResource(R.plurals.photos_room, room, room)
    Text(title, Modifier.semantics { heading() }, style = BeefText.sheetTitle)
    Text(stringResource(R.string.photos_keep_reason), color = ColorPair.SECONDARY.foreground)
    PhotoGrid(
        photos = photoIds.map { id -> addressOf(id).let { MealPhoto(id, it, it, authorId = "", isSent = false) } },
        clickLabel = stringResource(R.string.photo_switch),
        onClick = { (id) -> keptIds = if (id in keptIds) keptIds - id else keptIds + id },
        keptIds = keptIds.toSet()
    )
    val extra = keptIds.size - room
    val status = when {
        extra > 0 -> pluralStringResource(R.plurals.photos_too_many, extra, extra)
        keptIds.isEmpty() -> stringResource(R.string.photos_keep_none)
        else -> pluralStringResource(R.plurals.photos_kept, keptIds.size, keptIds.size)
    }
    Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = BeefText.label)
    val canAdd = extra <= 0 && keptIds.isNotEmpty()
    BeefButton(
        text = pluralStringResource(R.plurals.photos_add_count, keptIds.size, keptIds.size),
        // Dans l'ordre du choix, pas dans celui des appuis.
        onClick = { onKeep(photoIds.filter { it in keptIds }) },
        isEnabled = canAdd,
        style = if (canAdd) ButtonStyle.MAIN else ButtonStyle.QUIET
    )
}
