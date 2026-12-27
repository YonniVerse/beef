package mg.beef.app.feature.place.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val FRAMES_TO_COMPOSE = 2
private const val BACK_PREVIEW = 0.3f
private const val OPEN_STIFFNESS = 320f
private const val CLOSE_STIFFNESS = 480f

/**
 * Lieu ouvert au-dessus de l'écran. Un seul nombre, de 0 (la fiche) à 1 (tout l'écran), suit l'ouverture, la fermeture
 * et le geste retour : chacun reprend là où l'autre s'est arrêté.
 */
@Stable
class PlaceOpening(private val scope: CoroutineScope, openId: String? = null) {
    private val animation = Animatable(if (openId == null) 0f else 1f)

    var placeId by mutableStateOf(openId)
        private set
    var isOpen by mutableStateOf(openId != null)
        private set
    var origin: Rect? = null
        private set
    val progress: Float get() = animation.value

    fun open(id: String, from: Rect?) {
        placeId = id
        origin = from
        reopen()
    }

    fun reopen() {
        isOpen = true
        scope.launch {
            // La première image de la page coûte cher : le mouvement part après elle, sinon il en saute le début.
            repeat(FRAMES_TO_COMPOSE) { withFrameNanos { } }
            if (isOpen) animation.animateTo(1f, spring(Spring.DampingRatioNoBouncy, OPEN_STIFFNESS))
        }
    }

    fun close() {
        isOpen = false
        scope.launch {
            animation.animateTo(0f, spring(Spring.DampingRatioNoBouncy, CLOSE_STIFFNESS))
            placeId = null
        }
    }

    /** L'aperçu du retour rapproche la page de sa fiche, sans aller jusqu'au bout avant la fin du geste. */
    suspend fun previewBack(gestureShare: Float) = animation.snapTo(1f - gestureShare * BACK_PREVIEW)
}

/** Le lieu ouvert le reste si le téléphone tourne ; il se referme alors vers le bas de l'écran. */
@Composable
fun rememberPlaceOpening(): PlaceOpening {
    val scope = rememberCoroutineScope()
    val saver = Saver<PlaceOpening, String>(
        save = { opening -> opening.placeId.takeIf { opening.isOpen } },
        restore = { PlaceOpening(scope, it) }
    )
    return rememberSaveable(saver = saver) { PlaceOpening(scope) }
}
