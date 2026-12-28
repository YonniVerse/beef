package mg.beef.app.feature.place.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** Page du lieu, posée au-dessus du plan qui reste vivant dessous. [isOnTop] : aucune autre page ne la couvre. */
@Composable
fun PlaceOverlay(
    opening: PlaceOpening,
    place: Place,
    crew: Crew,
    hasOrder: Boolean,
    actions: PlaceActions,
    isOnTop: Boolean,
    modifier: Modifier = Modifier
) {
    PredictiveBackHandler(enabled = opening.isOpen && isOnTop) { events ->
        try {
            events.collect { opening.previewBack(it.progress) }
            opening.close()
        } catch (cancellation: CancellationException) {
            opening.reopen()
            throw cancellation
        }
    }
    if (opening.isOpen && isOnTop) LightSystemIcons()
    Box(modifier.fillMaxSize().growFrom(opening)) {
        PlaceScreen(place, crew, hasOrder, actions)
        // Toucher la page pendant qu'elle se referme la rouvre.
        if (!opening.isOpen) ReopenArea(opening::reopen)
    }
}

@Composable
private fun ReopenArea(onReopen: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().clickable(interactions, indication = null, onClick = onReopen))
}
