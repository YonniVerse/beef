package mg.beef.app.feature.place.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.place.domain.Place

/** Ce que l'administration a relevé : téléphone, horaires, auteur de la photo. Rien si rien n'est connu. */
@Composable
fun PlaceFacts(place: Place, modifier: Modifier = Modifier) {
    val contact = place.contact
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        contact.phone?.let { PhoneLine(it) }
        contact.openingHours?.let {
            Column {
                Text(stringResource(R.string.place_hours), color = TintedPage.text, style = BeefText.label)
                Text(it, color = TintedPage.text)
            }
        }
        place.photoCredit?.let { Text(stringResource(R.string.place_photo_credit, it), color = TintedPage.text) }
    }
}

@Composable
private fun PhoneLine(phone: String) {
    val context = LocalContext.current
    var isDialerMissing by rememberSaveable { mutableStateOf(false) }
    Text(
        text = stringResource(R.string.place_call, phone),
        color = TintedPage.text,
        style = BeefText.action,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .clickable(role = Role.Button) { isDialerMissing = !context.openDialer(phone) }
            .heightIn(min = 48.dp)
            .padding(vertical = 12.dp)
    )
    if (isDialerMissing) Text(stringResource(R.string.place_no_dialer), color = TintedPage.text)
}

/** Remplit le clavier d'appel, sans appeler. Rend `false` si l'appareil n'en a pas. */
private fun Context.openDialer(phone: String): Boolean = try {
    startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
    true
} catch (_: ActivityNotFoundException) {
    false
}
