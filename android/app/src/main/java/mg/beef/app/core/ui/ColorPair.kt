package mg.beef.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

private const val TEXT_CONTRAST = 4.5f
private const val GRAPHIC_CONTRAST = 3f

/**
 * Couples de couleurs permis dans l'interface et sur la carte, avec leur contraste WCAG minimal.
 *
 * Un composant prend ses couleurs ici, jamais dans la palette : un test vérifie chaque couple dans chaque thème, en
 * clair et en sombre. Les pages teintées par une photo suivent [TintedPage], vérifié par le même test.
 */
enum class ColorPair(
    val foregroundOf: (BeefPalette) -> Color,
    val backgroundOf: (BeefPalette) -> Color,
    val minimumContrast: Float
) {
    BODY(BeefPalette::ink, BeefPalette::paper, TEXT_CONTRAST),
    SECONDARY(BeefPalette::muted, BeefPalette::paper, TEXT_CONTRAST),
    FIELD(BeefPalette::ink, BeefPalette::wash, TEXT_CONTRAST),
    SECONDARY_FIELD(BeefPalette::muted, BeefPalette::wash, TEXT_CONTRAST),
    BUTTON(BeefPalette::buttonText, BeefPalette::button, TEXT_CONTRAST),
    BUTTON_SHAPE(BeefPalette::button, BeefPalette::paper, GRAPHIC_CONTRAST),
    SELECTED(BeefPalette::selectedText, BeefPalette::selected, TEXT_CONTRAST),
    SELECTED_SHAPE(BeefPalette::selected, BeefPalette::wash, GRAPHIC_CONTRAST),
    DESTROY(BeefPalette::danger, BeefPalette::wash, TEXT_CONTRAST),
    PROGRESS(BeefPalette::tasted, BeefPalette::track, GRAPHIC_CONTRAST),
    TASTED_SPOT(BeefPalette::tasted, BeefPalette::land, GRAPHIC_CONTRAST),
    TASTED_SPOT_RING(BeefPalette::tasted, BeefPalette::paper, GRAPHIC_CONTRAST),
    SPOT(BeefPalette::spot, BeefPalette::land, GRAPHIC_CONTRAST),
    PLACE_NAME(BeefPalette::ink, BeefPalette::land, TEXT_CONTRAST),
    ROAD_NAME(BeefPalette::roadName, BeefPalette::land, TEXT_CONTRAST),
    ROAD_NAME_ON_ROAD(BeefPalette::roadName, BeefPalette::road, TEXT_CONTRAST)
    ;

    val foreground: Color
        @Composable @ReadOnlyComposable
        get() = foregroundOf(LocalBeefPalette.current)

    val background: Color
        @Composable @ReadOnlyComposable
        get() = backgroundOf(LocalBeefPalette.current)
}
