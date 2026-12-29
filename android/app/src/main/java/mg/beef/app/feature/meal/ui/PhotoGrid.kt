package mg.beef.app.feature.meal.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.feature.meal.domain.MealPhoto

private const val COLUMNS = 3
private const val LEFT_OUT_ALPHA = 0.35f

/**
 * Vignettes carrées. [clickLabel] dit à TalkBack ce que fait l'appui. [keptIds] : les photos gardées.
 * [isRemoving] : l'appui retire la photo, et une croix le montre. [firstNumber] continue un compte commencé avant.
 */
@Composable
fun PhotoGrid(
    photos: List<MealPhoto>,
    clickLabel: String,
    onClick: (MealPhoto) -> Unit,
    modifier: Modifier = Modifier,
    keptIds: Set<String>? = null,
    isRemoving: Boolean = false,
    firstNumber: Int = 1
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        photos.chunked(COLUMNS).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { index, photo ->
                    val name = stringResource(R.string.photo_number, rowIndex * COLUMNS + index + firstNumber)
                    val isKept = keptIds?.contains(photo.id)
                    val mark = when {
                        isRemoving -> R.drawable.ic_close
                        isKept == true -> R.drawable.ic_check
                        else -> null
                    }
                    Thumbnail(photo, name, isKept, mark, clickLabel, Modifier.weight(1f)) { onClick(photo) }
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Thumbnail(
    photo: MealPhoto,
    name: String,
    isKept: Boolean?,
    @DrawableRes mark: Int?,
    clickLabel: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.TopEnd,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = clickLabel, onClick = onClick)
            .semantics {
                contentDescription = name
                isKept?.let { selected = it }
            }
    ) {
        PhotoOrInitial(
            path = photo.thumbnail,
            name = "",
            tone = ColorPair.FIELD.background,
            // Une copie locale est deux fois plus grande que la vignette du serveur.
            size = if (photo.isSent) PhotoSize.MEDIUM else PhotoSize.THUMBNAIL,
            modifier = Modifier.fillMaxSize().alpha(if (isKept == false) LEFT_OUT_ALPHA else 1f)
        )
        if (mark != null) PhotoMark(mark)
    }
}

/** Petit signe posé dans un coin de la photo, sur son propre fond pour rester lisible. */
@Composable
fun PhotoMark(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = ColorPair.BODY.foreground,
        modifier = modifier.padding(8.dp).background(ColorPair.BODY.background, CircleShape).padding(3.dp).size(20.dp)
    )
}
