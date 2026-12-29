package mg.beef.app.feature.session.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LoadedPhoto
import mg.beef.app.core.ui.MemberColors
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.initialOf
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember

private const val MAX_FACES = 4
private const val OUTLINE_ALPHA = 0.18f
private const val LIGHT = 0.5f

/** Côté des photos gardées par le serveur : un visage de liste n'en décode qu'une partie. */
private const val STORED_SIDE = 512
private val FaceOverlap = 9.dp
private val LargeFace = 60.dp
private val HugeFace = 110.dp
private val RingWidth = 2.dp

/**
 * Seule façon de montrer une personne : sa photo, ou son initiale sur sa couleur, la même partout. Plusieurs pastilles
 * se chevauchent un peu. TalkBack lit les noms entiers.
 */
@Composable
fun MemberFaces(
    members: List<CrewMember>,
    crew: Crew,
    modifier: Modifier = Modifier,
    ring: Color = ColorPair.BODY.background,
    size: Dp = 34.dp
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(-FaceOverlap),
        modifier = modifier.clearAndSetSemantics { contentDescription = members.joinToString { it.name } }
    ) {
        members.take(MAX_FACES).forEach { member -> key(member.id) { MemberFace(member, crew, ring, size) } }
    }
}

@Composable
private fun MemberFace(member: CrewMember, crew: Crew, ring: Color, size: Dp) {
    // Cherchée dans la bande : la photo de qui est parti ne se voit plus nulle part.
    val photo = rememberFace(crew.members.find { it.id == member.id }?.photo, size)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(crew.colorOf(member), CircleShape)
            .border(RingWidth, ring, CircleShape)
    ) {
        if (photo == null) {
            Text(
                text = initialOf(member.name),
                color = Color.White,
                style = when {
                    size < LargeFace -> BeefText.face
                    size < HugeFace -> BeefText.sheetTitle
                    else -> BeefText.initial
                }
            )
        } else {
            val image = remember(photo) { photo.bitmap.asImageBitmap() }
            // Un fond de la couleur du visage n'en mange pas le bord.
            val outline = (if (ring.luminance() > LIGHT) Color.Black else Color.White).copy(alpha = OUTLINE_ALPHA)
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(RingWidth)
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(1.dp, outline, CircleShape)
            )
        }
    }
}

/** L'ancienne photo reste pendant que la nouvelle arrive : une fois envoyée, la mienne ne clignote pas. */
@Composable
private fun rememberFace(address: String?, size: Dp): LoadedPhoto? {
    val points = with(LocalDensity.current) { size.roundToPx() }
    val sampling = PhotoSize.entries.lastOrNull { STORED_SIDE / it.sampling >= points } ?: PhotoSize.FULL
    val photo = rememberPhoto(address, sampling)
    var previous by remember { mutableStateOf(photo) }
    LaunchedEffect(photo, address) { if (photo != null || address == null) previous = photo }
    return if (address == null) null else photo ?: previous
}

// Un ancien membre n'est plus dans la bande : il prend la dernière couleur.
private fun Crew.colorOf(member: CrewMember): Color =
    MemberColors[members.indexOfFirst { it.id == member.id }.mod(MemberColors.size)]
