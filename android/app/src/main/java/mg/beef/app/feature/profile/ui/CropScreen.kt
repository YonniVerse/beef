package mg.beef.app.feature.profile.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.Stepper
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.profile.domain.PhotoFrame

private const val ZOOM_STEP = 1.25f
private const val MOVE_STEP = 0.1f
private const val PERCENT = 100
private const val VEIL = 0.55f
private val ViewShape = RoundedCornerShape(24.dp)

private val FrameSaver = Saver<PhotoFrame?, List<Number>>(
    save = { frame -> frame?.let { listOf(it.width, it.height, it.zoom, it.centerX, it.centerY) } },
    restore = { kept ->
        val (zoom, x, y) = kept.drop(2).map { it.toFloat() }
        PhotoFrame(kept[0].toInt(), kept[1].toInt(), zoom, x, y)
    }
)

/** Place la photo dans un cercle, avec les doigts ou avec les boutons. Rien n'est envoyé avant la validation. */
@Composable
fun CropScreen(address: String, onClose: () -> Unit, onUse: (PhotoFrame) -> Unit) {
    val photo = rememberPhoto(address)?.bitmap
    var frame by rememberSaveable(address, stateSaver = FrameSaver) { mutableStateOf(null) }
    LaunchedEffect(photo) { if (frame == null && photo != null) frame = PhotoFrame(photo.width, photo.height) }
    BackHandler(onBack = onClose)
    PageFrame(
        title = stringResource(R.string.crop_title),
        onClose = onClose,
        action = { BeefButton(stringResource(R.string.crop_use), { frame?.let(onUse) }, isEnabled = frame != null) }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            CropView(photo, { frame }) { change -> frame = frame?.let(change) }
            Text(stringResource(R.string.crop_hint), color = ColorPair.SECONDARY.foreground)
            frame?.let { FrameControls(it) { changed -> frame = changed } }
        }
    }
}

/** [frame] se lit au dessin : suivre le doigt ne recompose rien. */
@Composable
private fun CropView(photo: Bitmap?, frame: () -> PhotoFrame?, onChange: ((PhotoFrame) -> PhotoFrame) -> Unit) {
    val image = remember(photo) { photo?.asImageBitmap() }
    val description = stringResource(R.string.crop_description)
    val currentOnChange by rememberUpdatedState(onChange)
    Canvas(
        Modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(ViewShape)
            .background(ColorPair.FIELD.background)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    currentOnChange { it.zoomed(zoom).moved(-pan.x / size.width, -pan.y / size.height) }
                }
            }
    ) {
        val shown = frame()
        if (image != null && shown != null) {
            drawImage(
                image = image,
                srcOffset = IntOffset(shown.left, shown.top),
                srcSize = IntSize(shown.side, shown.side),
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
            )
            drawCircleMask()
        }
    }
}

/** Ce que la pastille ne montrera pas reste visible, assombri. */
private fun DrawScope.drawCircleMask() {
    val line = 2.dp.toPx()
    val circle = Rect(center, size.minDimension / 2 - line)
    val around = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(size.toRect())
        addOval(circle)
    }
    drawPath(around, Color.Black, alpha = VEIL)
    drawOval(Color.White, circle.topLeft, Size(circle.width, circle.height), style = Stroke(line))
}

@Composable
private fun FrameControls(frame: PhotoFrame, onChange: (PhotoFrame) -> Unit) {
    Stepper(
        label = stringResource(R.string.crop_zoom),
        value = stringResource(R.string.crop_zoom_value, (frame.zoom * PERCENT).roundToInt()),
        onLess = { onChange(frame.zoomed(1 / ZOOM_STEP)) },
        onMore = { onChange(frame.zoomed(ZOOM_STEP)) }
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.crop_position), style = BeefText.label)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(ColorPair.FIELD.background, RoundedCornerShape(27.dp))
                .padding(3.dp)
        ) {
            // La photo va vers la flèche : le carré gardé va donc de l'autre côté.
            MoveButton(R.drawable.ic_arrow_left, R.string.crop_left) { onChange(frame.moved(MOVE_STEP, 0f)) }
            MoveButton(R.drawable.ic_arrow_up, R.string.crop_up) { onChange(frame.moved(0f, MOVE_STEP)) }
            MoveButton(R.drawable.ic_arrow_down, R.string.crop_down) { onChange(frame.moved(0f, -MOVE_STEP)) }
            MoveButton(R.drawable.ic_arrow_right, R.string.crop_right) { onChange(frame.moved(-MOVE_STEP, 0f)) }
        }
    }
}

@Composable
private fun MoveButton(@DrawableRes icon: Int, @StringRes description: Int, onMove: () -> Unit) =
    RoundButton(icon, stringResource(description), onMove)
