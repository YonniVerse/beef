package mg.beef.app.feature.choose.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.feature.choose.domain.DrawSource
import mg.beef.app.feature.place.domain.Place

/** Ce qui manque pour tirer, ou pourquoi c'est inutile. [isReduced] : les goûts ont écarté des lieux. */
@Composable
fun DrawSentence(uiState: ChooseUiState, candidates: List<Place>, isReduced: Boolean, onPickPoint: () -> Unit) {
    val needsPoint = uiState.request.source == DrawSource.AROUND && uiState.point == null
    val isSelection = uiState.request.source == DrawSource.SELECTION
    val sentence = when {
        candidates.size == 1 && (isReduced || !isSelection) ->
            stringResource(R.string.draw_only_one, candidates.first().name)

        candidates.isEmpty() && isReduced -> stringResource(R.string.draw_none_fits)

        isSelection && candidates.size < 2 -> stringResource(R.string.draw_pick_two)

        candidates.isEmpty() -> uiState.emptySentence(needsPoint)

        else -> null
    }
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        sentence?.let {
            Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = BeefText.action)
        }
        if (needsPoint) {
            BeefButton(stringResource(R.string.around_pick_point), onPickPoint, style = ButtonStyle.QUIET)
        }
    }
}

/** Aucun lieu à tirer, sans que les goûts y soient pour rien. */
@Composable
private fun ChooseUiState.emptySentence(needsPoint: Boolean): String = stringResource(
    when {
        request.source == DrawSource.FAVORITES -> R.string.draw_no_favorite
        needsPoint && here is Here.Searching -> R.string.around_searching
        needsPoint -> R.string.draw_no_position
        else -> R.string.around_none
    }
)
