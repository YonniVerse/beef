package mg.beef.app.feature.session.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.HomeVeil
import mg.beef.app.core.ui.LoadedPhoto
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.albumPhotoScrim
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

private val CloseDistance = 110.dp
private val CloseSpeed = 900.dp
private val CloseCorner = Modifier.safeDrawingPadding().padding(16.dp, 10.dp)
private const val MIN_VEIL_ALPHA = 0.25f

/**
 * Affiche en grand la photo de profil d'un membre actuel du groupe, sans chemin ni métadonnées.
 * Seule la personne connectée peut en changer depuis cette vue.
 */
@Composable
fun ProfilePhotoViewer(
    member: CrewMember,
    crew: Crew,
    onClose: () -> Unit,
    onChangePhoto: (() -> Unit)? = null
) {
    // Cherchée dans le groupe actif : la photo d'un ancien membre ne s'ouvre jamais.
    val address = crew.members.find { it.id == member.id }?.photo ?: return
    val canChange = member.id == crew.selfId && onChangePhoto != null
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler(onBack = onClose)
        ProfilePhotoViewerBody(member.name, address, onClose, if (canChange) onChangePhoto else null)
    }
}

@Composable
private fun ProfilePhotoViewerBody(
    name: String,
    address: String,
    onClose: () -> Unit,
    onChangePhoto: (() -> Unit)?
) {
    val photo = rememberPhoto(address, PhotoSize.FULL)
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val closeLabel = stringResource(R.string.close_action)
    val dragDown = Modifier.draggable(
        state = rememberDraggableState { delta -> dragOffset = (dragOffset + delta).coerceAtLeast(0f) },
        orientation = Orientation.Vertical,
        onDragStopped = { velocity ->
            val far = with(density) { dragOffset > CloseDistance.toPx() }
            val fast = with(density) { velocity > CloseSpeed.toPx() }
            if (far || fast) onClose() else dragOffset = 0f
        }
    )
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val share = (1f - abs(dragOffset) / size.height.coerceAtLeast(1f)).coerceIn(MIN_VEIL_ALPHA, 1f)
                drawRect(HomeVeil.backdrop, alpha = share)
            }
            .then(dragDown)
            .semantics {
                dismiss(closeLabel) {
                    onClose()
                    true
                }
            }
    ) {
        ViewerPhoto(photo, name, dragOffset)
        RoundButton(R.drawable.ic_close, closeLabel, onClose, CloseCorner)
        ViewerFooter(name, onChangePhoto, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun ViewerPhoto(photo: LoadedPhoto?, name: String, dragOffset: Float) {
    photo ?: return
    Image(
        bitmap = remember(photo) { photo.bitmap.asImageBitmap() },
        contentDescription = name,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().graphicsLayer { translationY = dragOffset }
    )
}

@Composable
private fun ViewerFooter(name: String, onChangePhoto: (() -> Unit)?, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .albumPhotoScrim(HomeVeil.backdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = name,
            color = TintedPage.text,
            style = BeefText.sheetTitle,
            modifier = Modifier.semantics { contentDescription = name }
        )
        onChangePhoto?.let {
            BeefButton(
                text = stringResource(R.string.profile_photo_change),
                onClick = it,
                style = ButtonStyle.QUIET_ON_TINT,
                icon = R.drawable.ic_image
            )
        }
    }
}
