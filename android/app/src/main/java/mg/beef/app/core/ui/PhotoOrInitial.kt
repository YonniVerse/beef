package mg.beef.app.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle

/** Photo recadrée, ou fond uni avec l'initiale du nom. Le nom est toujours écrit à côté : TalkBack ignore l'image. */
@Composable
fun PhotoOrInitial(
    path: String?,
    name: String,
    tone: Color,
    modifier: Modifier = Modifier,
    size: PhotoSize = PhotoSize.FULL,
    initialStyle: TextStyle = BeefText.initial
) {
    val photo = rememberPhoto(path, size)
    if (photo != null) {
        val image = remember(photo) { photo.bitmap.asImageBitmap() }
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(tone).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            if (path == null) Text(initialOf(name), color = TintedPage.text, style = initialStyle)
        }
    }
}

fun initialOf(name: String): String = name.firstOrNull(Char::isLetterOrDigit)?.uppercase().orEmpty()
