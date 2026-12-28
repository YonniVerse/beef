package mg.beef.app.core.ui.theme

import androidx.compose.ui.graphics.Color
import mg.beef.app.core.ui.BeefPalette

/**
 * Couleurs de Beef, au choix sur ce téléphone. Un thème s'ajoute ici et nulle part ailleurs : son nom et ses deux
 * palettes. Le réglage, le plan et les contrôles de contraste parcourent cette liste. Le nom de l'entrée est enregistré
 * sur les téléphones : le changer ramène leurs propriétaires à [DEFAULT].
 */
enum class ColorTheme(val label: String, private val light: BeefPalette, private val dark: BeefPalette) {
    EMBER(
        label = "Braise",
        light = BeefPalette(
            ink = Color(0xFF1D1210),
            muted = Color(0xFF665550),
            paper = Color(0xFFFFFFFF),
            wash = Color(0xFFF9EFEC),
            track = Color(0xFFEDDFDB),
            button = Color(0xFFF0553A),
            buttonText = Color(0xFF1D1210),
            selected = Color(0xFF1D1210),
            selectedText = Color(0xFFFFFFFF),
            tasted = Color(0xFFA86400),
            danger = Color(0xFFA81C1C),
            sea = Color(0xFFC3DDE4),
            land = Color(0xFFF8F2EF),
            park = Color(0xFFD5E4C8),
            road = Color(0xFFFFFFFF),
            roadCasing = Color(0xFFDFD2CD),
            roadName = Color(0xFF5E4E4A),
            spot = Color(0xFF84726D)
        ),
        dark = BeefPalette(
            ink = Color(0xFFFAF3F1),
            muted = Color(0xFFC6B2AC),
            paper = Color(0xFF1B1210),
            wash = Color(0xFF2F211D),
            track = Color(0xFF432F29),
            button = Color(0xFFF0553A),
            buttonText = Color(0xFF1D1210),
            selected = Color(0xFFFAF3F1),
            selectedText = Color(0xFF1B1210),
            tasted = Color(0xFFF2B33D),
            danger = Color(0xFFFF9C94),
            sea = Color(0xFF14222A),
            land = Color(0xFF251A17),
            park = Color(0xFF28352A),
            road = Color(0xFF432F29),
            roadCasing = Color(0xFF140D0B),
            roadName = Color(0xFFD3C1BB),
            spot = Color(0xFFAC958E)
        )
    ),
    CLASSIC(
        label = "Classique",
        light = BeefPalette(
            ink = Color(0xFF111113),
            muted = Color(0xFF5C5C63),
            paper = Color(0xFFFFFFFF),
            wash = Color(0xFFF2F2F4),
            track = Color(0xFFE3E3E8),
            button = Color(0xFF111113),
            buttonText = Color(0xFFFFFFFF),
            selected = Color(0xFF111113),
            selectedText = Color(0xFFFFFFFF),
            tasted = Color(0xFFCF2E14),
            danger = Color(0xFFC42A11),
            sea = Color(0xFFBFDFEA),
            land = Color(0xFFF6F4EF),
            park = Color(0xFFD3E6C9),
            road = Color(0xFFFFFFFF),
            roadCasing = Color(0xFFD9D6CD),
            roadName = Color(0xFF55555C),
            spot = Color(0xFF77777F)
        ),
        dark = BeefPalette(
            ink = Color(0xFFF5F5F7),
            muted = Color(0xFFB4B4BC),
            paper = Color(0xFF1C1C1F),
            wash = Color(0xFF2C2C31),
            track = Color(0xFF3A3A40),
            button = Color(0xFFF5F5F7),
            buttonText = Color(0xFF1C1C1F),
            selected = Color(0xFFF5F5F7),
            selectedText = Color(0xFF1C1C1F),
            tasted = Color(0xFFF0553A),
            danger = Color(0xFFFF8A73),
            sea = Color(0xFF16242B),
            land = Color(0xFF232326),
            park = Color(0xFF26362A),
            road = Color(0xFF3A3A40),
            roadCasing = Color(0xFF18181A),
            roadName = Color(0xFFC4C4CC),
            spot = Color(0xFF9A9AA2)
        )
    )
    ;

    fun palette(isDark: Boolean): BeefPalette = if (isDark) dark else light

    companion object {
        /** Son fond est aussi dans `colors.xml`, pour l'écran d'ouverture. */
        val DEFAULT = EMBER

        /** [DEFAULT] si ce thème n'existe pas, ou plus. */
        fun named(name: String?): ColorTheme = entries.find { it.name == name } ?: DEFAULT
    }
}
