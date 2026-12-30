package mg.beef.app.feature.session.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

/** Largeur de la scène dans la maquette. Tout se place dans ce repère, puis suit la taille de l'écran. */
const val TABLE_WIDTH = 353f
private const val SMALL_TABLE = 3
private const val MEDIUM_TABLE = 6
private const val SMALL_FACE = 52f
private const val MEDIUM_FACE = 62f
private const val LARGE_FACE = 72f
private const val WINDOW_SHARE = 0.45f
private const val QUARTER_TURN = PI / 2
private val SmallestUnit = 0.6.dp

/** Centre d'un visage : [x] depuis le milieu de la scène, [y] depuis son haut. */
data class FaceSpot(val x: Float, val y: Float, val scale: Float = 1f, val alpha: Float = 1f) {
    fun towards(other: FaceSpot, fraction: Float) = FaceSpot(
        x = lerp(x, other.x, fraction),
        y = lerp(y, other.y, fraction),
        scale = lerp(scale, other.scale, fraction),
        alpha = lerp(alpha, other.alpha, fraction).coerceIn(0f, 1f)
    )
}

/** Côté d'un visage : une grande table serre ses chaises. */
fun faceSide(count: Int): Float = when {
    count > MEDIUM_TABLE -> SMALL_FACE
    count > SMALL_TABLE -> MEDIUM_FACE
    else -> LARGE_FACE
}

/** La première personne est assise en bas, face à qui regarde. */
fun seatAround(centerY: Float, index: Int, count: Int, distance: Float): FaceSpot {
    val angle = QUARTER_TURN + index * 2 * PI / count
    val edge = (TABLE_WIDTH - faceSide(count)) / 2
    return FaceSpot(
        x = (cos(angle) * distance).toFloat().coerceIn(-edge, edge),
        y = centerY + (sin(angle) * distance).toFloat()
    )
}

/** Moi d'abord : ma place est toujours la même. */
fun List<CrewMember>.selfFirst(crew: Crew): List<CrewMember> = sortedByDescending { it.id == crew.selfId }

/** La table du groupe, haute de [height] dans la maquette. Son contenu reçoit la taille réelle d'une unité. */
@Composable
fun CrewTable(
    height: Float,
    modifier: Modifier = Modifier,
    below: @Composable () -> Unit = {},
    content: @Composable BoxScope.(unit: Dp) -> Unit
) = BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val unit = minOf(maxWidth / TABLE_WIDTH, maxOf(windowHeight * WINDOW_SHARE / height, SmallestUnit))
    Column(Modifier.width(unit * TABLE_WIDTH)) {
        Box(Modifier.fillMaxWidth().height(unit * height)) { content(unit) }
        below()
    }
}

/** [spot] se lit au dessin : un visage se déplace sans rien recomposer. */
@Composable
fun BoxScope.TableFace(
    member: CrewMember,
    crew: Crew,
    side: Dp,
    unit: Dp,
    description: String,
    modifier: Modifier = Modifier,
    spot: () -> FaceSpot
) = Box(
    modifier
        .align(Alignment.TopCenter)
        .graphicsLayer {
            val here = spot()
            translationX = here.x * unit.toPx()
            translationY = here.y * unit.toPx() - size.height / 2
        }
        // À part du déplacement : dessiné sans carte graphique, un calque transparent et déplacé se coupe.
        .graphicsLayer {
            val here = spot()
            scaleX = here.scale
            scaleY = here.scale
            alpha = here.alpha
        }
        .clearAndSetSemantics { contentDescription = description }
) {
    MemberFaces(listOf(member), crew, ring = ColorPair.BODY.background, size = side)
}
