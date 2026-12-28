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
    /** Réservé à ce qui a été goûté. */
    val red: Color,
    val sea: Color,
    val land: Color,
    val park: Color,
    val road: Color,
    val roadCasing: Color,
    val roadName: Color,
    val spot: Color,
    /** Texte d'une action qui détruit. */
    val danger: Color
) {
    /** Couleurs que `assets/style.json` désigne par leur nom, entre doubles accolades. */
    fun mapTokens(): Map<String, String> = mapOf(
        "ink" to ink,
        "paper" to paper,
        "red" to red,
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

val LightPalette = BeefPalette(
    ink = Color(0xFF111113),
    muted = Color(0xFF5C5C63),
    paper = Color(0xFFFFFFFF),
    wash = Color(0xFFF2F2F4),
    track = Color(0xFFE3E3E8),
    red = Color(0xFFCF2E14),
    sea = Color(0xFFBFDFEA),
    land = Color(0xFFF6F4EF),
    park = Color(0xFFD3E6C9),
    road = Color(0xFFFFFFFF),
    roadCasing = Color(0xFFD9D6CD),
    roadName = Color(0xFF55555C),
    spot = Color(0xFF77777F),
    danger = Color(0xFFC42A11)
)

val DarkPalette = BeefPalette(
    ink = Color(0xFFF5F5F7),
    muted = Color(0xFFB4B4BC),
    paper = Color(0xFF1C1C1F),
    wash = Color(0xFF2C2C31),
    track = Color(0xFF3A3A40),
    red = Color(0xFFF0553A),
    sea = Color(0xFF16242B),
    land = Color(0xFF232326),
    park = Color(0xFF26362A),
    road = Color(0xFF3A3A40),
    roadCasing = Color(0xFF18181A),
    roadName = Color(0xFFC4C4CC),
    spot = Color(0xFF9A9AA2),
    danger = Color(0xFFFF8A73)
)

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
    val mark = DarkPalette.red
    const val TOP_ALPHA = 0.44f
    const val MID_ALPHA = 0.56f
    const val BOTTOM_ALPHA = 0.62f
    const val MOCKUP_BOTTOM_ALPHA = 0.90f
}

/** Fonds des initiales des membres, dans l'ordre d'arrivée. */
val MemberColors = listOf(Color(0xFF23508F), Color(0xFF7B3B83), Color(0xFF2D6A43), Color(0xFF7A4A12))
