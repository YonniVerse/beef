package mg.beef.app.feature.session.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair

/** Un visage et son nom dessous. [spoken] est ce que TalkBack lit. */
@Composable
fun FaceCell(
    name: String,
    spoken: String,
    modifier: Modifier,
    color: Color = ColorPair.BODY.foreground,
    face: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken }
    ) {
        face()
        // Le nom passe à la ligne entre deux mots et rétrécit un peu, plutôt que d'être coupé au milieu d'un mot.
        Text(
            text = name.replaceFirst(' ', '\n'),
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = BeefText.small.fontSize),
            modifier = Modifier.padding(horizontal = 3.dp),
            color = color,
            style = BeefText.small.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}
