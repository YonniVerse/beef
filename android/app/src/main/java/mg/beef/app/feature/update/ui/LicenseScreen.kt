package mg.beef.app.feature.update.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.PageFrame

private val BlankLine = Regex("\\R\\s*\\R")
private val Rule = Regex("-{5,}")
private val LineBreak = Regex("\\s*\\R\\s*")

/** Textes fournis avec l'app : plusieurs licences l'exigent, et ils se lisent ainsi sans réseau. */
enum class LicenseText(val label: String, private val file: String) {
    BEEF("AGPL-3.0", "AGPL-3.0.txt"),
    APACHE("Apache-2.0", "Apache-2.0.txt"),
    MAPLIBRE("BSD-2-Clause", "MapLibre-BSD.txt"),
    PMTILES("BSD-3-Clause", "PMTiles-BSD.txt"),
    HANKEN_GROTESK("OFL-1.1", "HankenGrotesk-OFL.txt"),
    NOTO_SANS("OFL-1.1", "NotoSans-OFL.txt");

    /** Les fichiers coupent leurs lignes à 80 signes : chaque paragraphe reprend ici la largeur de l'écran. */
    fun readParagraphs(context: Context): List<String> = context.assets.open("licences/$file")
        .bufferedReader()
        .use { it.readText() }
        .replace(Rule, "")
        .trim()
        .split(BlankLine)
        .map { it.trim().replace(LineBreak, " ") }
}

@Composable
fun LicenseScreen(license: LicenseText, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val paragraphs = remember(license) { license.readParagraphs(context) }
    PageFrame(license.label, onClose, modifier) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(paragraphs) { Text(it, style = BeefText.body) }
        }
    }
}
