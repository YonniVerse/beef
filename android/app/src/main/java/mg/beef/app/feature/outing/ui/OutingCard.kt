package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.photoScrim
import mg.beef.app.feature.outing.domain.Outing
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

private val OutingDate = DateTimeFormatter.ofPattern("EEEE d MMMM, H 'h' mm", Locale.FRENCH)

fun LocalDateTime.toOutingLabel(): String = format(OutingDate).replaceFirstChar(Char::uppercase)

@Composable
fun OutingCard(outing: Outing, crew: Crew, tint: Color, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier.fillMaxSize().clip(RoundedCornerShape(36.dp))
    ) {
        PhotoOrInitial(outing.photo, outing.title, tint, Modifier.fillMaxSize())
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().photoScrim(tint).padding(horizontal = 24.dp).padding(bottom = 24.dp)
        ) {
            MemberFaces(outing.members, crew, ring = tint, size = 46.dp)
            Text(
                text = outing.title,
                color = TintedPage.text,
                style = BeefText.screenTitle,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp).semantics { heading() }
            )
            Text(
                text = if (outing.isSent) {
                    outing.date.toOutingLabel()
                } else {
                    stringResource(R.string.outing_pending, outing.date.toOutingLabel())
                },
                color = TintedPage.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 18.dp)
            )
            BeefButton(
                text = stringResource(R.string.outing_open_meal),
                onClick = onOpen,
                style = ButtonStyle.ON_TINT
            )
        }
    }
}
