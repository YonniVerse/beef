package mg.beef.app.feature.session.domain

/** Code de huit signes, sans ceux qu'on confond en recopiant : 0, O, 1, I et L. */
@JvmInline
value class InviteCode private constructor(val value: String) {
    /** Coupé en deux pour être lu et dicté. Le serveur ignore l'espace. */
    val displayed: String get() = value.chunked(LENGTH / 2).joinToString(" ")

    val link: String get() = LINK_START + value

    companion object {
        /** Reçu par `MainActivity`, voir le manifeste. */
        const val LINK_START = "beef://rejoindre/"
        const val LENGTH = 8

        /** Assez pour coller un message d'invitation entier. */
        const val MAX_TYPED_LENGTH = 300
        private val Format = Regex("[A-HJKMNP-Z2-9]{$LENGTH}")

        /** Accepte aussi le lien d'invitation, ou le message entier qui le contient. */
        fun parse(typed: String): InviteCode? {
            val code = typed.substringAfter(LINK_START).takeWhile { it.isLetterOrDigit() || it == ' ' || it == '-' }
            return code.replace(Regex("[\\s-]+"), "").uppercase().takeIf(Format::matches)?.let(::InviteCode)
        }
    }
}
