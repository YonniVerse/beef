package mg.beef.app.core.domain

import java.text.Normalizer

private val Accents = Regex("\\p{Mn}+")

/** Texte comparable : sans accents, sans casse et sans ligature, pour retrouver « bœuf » en tapant « boeuf ». */
fun String.toSearchText(): String = Normalizer.normalize(lowercase().replace("œ", "oe").trim(), Normalizer.Form.NFD)
    .replace(Accents, "")
