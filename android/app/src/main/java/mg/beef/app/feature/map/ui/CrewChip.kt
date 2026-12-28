package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

@Composable
fun CrewChip(crew: Crew, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .pressable(onOpen)
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .background(ColorPair.BODY.background)
            .heightIn(min = 48.dp)
            .padding(start = 7.dp, end = 18.dp)
    ) {
        MemberFaces(crew.members, crew)
        Text(crew.name, style = BeefText.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
