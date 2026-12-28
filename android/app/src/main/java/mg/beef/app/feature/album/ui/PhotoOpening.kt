package mg.beef.app.feature.album.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import mg.beef.app.core.ui.BeefMotion

/**
 * Photo ouverte au-dessus de l'album. [progress] va de 0, la vignette, à 1, tout l'écran ; [dragged] est la distance
 * tirée vers le bas. Un geste reprend toujours là où le mouvement en était.
 */
@Stable
class PhotoOpening(private val scope: CoroutineScope, openId: String? = null) {
    private val growth = Animatable(if (openId == null) 0f else 1f)
    private val drag = Animatable(0f)

    /** Où se trouve chaque vignette affichée : la photo repart vers la sienne, même après en avoir changé. */
    val tiles = mutableMapOf<String, Rect>()

    var photoId by mutableStateOf(openId)
        private set
    var isOpen by mutableStateOf(openId != null)
        private set
    val progress: Float get() = growth.value
    val dragged: Float get() = drag.value

    fun open(id: String) {
        photoId = id
        isOpen = true
        scope.launch {
            drag.snapTo(0f)
            growth.animateTo(1f, BeefMotion.surface())
        }
    }

    fun show(id: String) {
        if (isOpen) photoId = id
    }

    fun close() {
        isOpen = false
        scope.launch { drag.animateTo(0f, BeefMotion.close()) }
        scope.launch {
            growth.animateTo(0f, BeefMotion.close())
            if (!isOpen) photoId = null
        }
    }

    /** Vers le haut, rien ne bouge : la photo ne se ferme que vers le bas. */
    fun dragBy(delta: Float) {
        scope.launch { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) }
    }

    /** [distance] et [speed] sont les seuils au-delà desquels lâcher ferme la photo. */
    fun release(velocity: Float, distance: Float, speed: Float) {
        if (closesOnRelease(drag.value, velocity, distance, speed)) {
            close()
        } else {
            scope.launch { drag.animateTo(0f, BeefMotion.surface(), velocity) }
        }
    }
}

/** Un geste vif suffit, même court ; un geste long suffit, sauf s'il repart vers le haut. */
fun closesOnRelease(dragged: Float, velocity: Float, distance: Float, speed: Float): Boolean =
    dragged > 0f && (velocity > speed || (dragged > distance && velocity > -speed))

/** La photo ouverte le reste si le téléphone tourne. */
@Composable
fun rememberPhotoOpening(): PhotoOpening {
    val scope = rememberCoroutineScope()
    val saver = Saver<PhotoOpening, String>(
        save = { opening -> opening.photoId.takeIf { opening.isOpen } },
        restore = { PhotoOpening(scope, it) }
    )
    return rememberSaveable(saver = saver) { PhotoOpening(scope) }
}
