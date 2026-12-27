package mg.beef.app.feature.session.domain

/** Code de huit signes, sans ceux qu'on confond en recopiant : 0, O, 1, I et L. */
@JvmInline
value class InviteCode private constructor(val value: String) {
    /** Coupé en deux pour être lu et dicté. Le serveur ignore l'espace. */
    val displayed: String get() = value.chunked(LENGTH / 2).joinToString(" ")

    companion object {
        const val LENGTH = 8

        /** Longueur de saisie acceptée par le serveur, espaces et tirets compris. */
        const val MAX_TYPED_LENGTH = 32
        private val Format = Regex("[A-HJKMNP-Z2-9]{$LENGTH}")

        fun parse(typed: String): InviteCode? =
            typed.replace(Regex("[\\s-]+"), "").uppercase().takeIf(Format::matches)?.let(::InviteCode)
    }
}
