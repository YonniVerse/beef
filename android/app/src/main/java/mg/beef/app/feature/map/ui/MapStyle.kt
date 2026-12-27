package mg.beef.app.feature.map.ui

import android.content.Context
import mg.beef.app.core.ui.BeefPalette
import org.maplibre.android.maps.Style

/** Remplace chaque `{{jeton}}` du style par sa couleur, pour que la carte suive le thème sans copier de valeur. */
fun fillStyleTokens(template: String, palette: BeefPalette): String =
    palette.mapTokens().entries.fold(template) { style, (name, color) -> style.replace("{{$name}}", color) }

fun createMapStyle(context: Context, palette: BeefPalette): Style.Builder {
    val template = context.assets.open("style.json").bufferedReader().use { it.readText() }
    return Style.Builder().fromJson(fillStyleTokens(template, palette))
}
