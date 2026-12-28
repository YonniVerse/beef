package mg.beef.app.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** Jetons de couleur, seule source pour Compose et le style de la carte. */
data class BeefPalette(
    val ink: Color,
    val muted: Color,
    val paper: Color,
    val wash: Color,
    val track: Color,
    val button: Color,
    val buttonText: Color,
    /** Ce qui est choisi : une note, un jour, un filtre. Distinct du bouton, qui agit. */
    val selected: Color,
    val selectedText: Color,
    /** Réservé à ce qui a été goûté. */
    val tasted: Color,
    /** Texte d'une action qui détruit. */
    val danger: Color,
    val sea: Color,
    val land: Color,
    val park: Color,
    val road: Color,
    val roadCasing: Color,
    val roadName: Color,
    val spot: Color
) {
    /** Couleurs que `assets/style.json` désigne par leur nom, entre doubles accolades. */
    fun mapTokens(): Map<String, String> = mapOf(
        "ink" to ink,
        "paper" to paper,
        "tasted" to tasted,
        "sea" to sea,
        "land" to land,
        "park" to park,
        "road" to road,
        "roadCasing" to roadCasing,
        "roadName" to roadName,
        "spot" to spot
    ).mapValues { (_, color) -> color.toHex() }
}

fun Color.toHex(): String = "#%06X".format(toArgb() and RGB_MASK)

private const val RGB_MASK = 0xFFFFFF

/** Pages teintées par une photo : elles restent sombres dans les deux thèmes. */
object TintedPage {
    val text = Color.White
    val button = Color.White
    val buttonText = Color(0xFF111113)
    val track = Color.White.copy(alpha = 0.22f)

    /** Part de la barre gagnée par un repas, à la suite de la part blanche. */
    val gained = Color(0xFFFFBCAA)
    val divider = Color.White.copy(alpha = 0.18f)
    val selectedTab = Color.White.copy(alpha = 0.18f)
    val emptyTile = Color.White.copy(alpha = 0.12f)
}

/** Fond d'un lieu sans photo, un ton par type de lieu. */
object PlaceTones {
    val restaurant = Color(0xFF5A1F12)
    val fastFood = Color(0xFF54400F)
    val cafe = Color(0xFF3E2F25)
    val bar = Color(0xFF23344A)
    val streetFood = Color(0xFF2B4030)

    val all = listOf(restaurant, fastFood, cafe, bar, streetFood)
}

/**
 * Fond sombre, logo rouge et voile de l'accueil. Le voile est éclairci en bas par rapport à la maquette tout en
 * gardant au moins 4,5 de contraste sur du blanc pur.
 */
object HomeVeil {
    val backdrop = Color(0xFF0B0B0C)
    val scrim = Color(0xFF08080A)
    val mark = Color(0xFFF0553A)
    const val TOP_ALPHA = 0.44f
    const val MID_ALPHA = 0.56f
    const val BOTTOM_ALPHA = 0.62f
    const val MOCKUP_BOTTOM_ALPHA = 0.90f
}

/** Fonds des initiales des membres, dans l'ordre d'arrivée. */
val MemberColors = listOf(Color(0xFF23508F), Color(0xFF7B3B83), Color(0xFF2D6A43), Color(0xFF7A4A12))
