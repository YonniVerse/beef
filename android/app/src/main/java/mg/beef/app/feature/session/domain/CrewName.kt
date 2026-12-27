package mg.beef.app.feature.session.domain

@JvmInline
value class CrewName private constructor(val value: String) {
    companion object {
        const val MAX_LENGTH = 40

        /** Rend `null` pour un nom vide ou trop long, une fois les espaces en trop retirés comme le fait le serveur. */
        fun parse(typed: String): CrewName? =
            typed.trim().replace(Regex("\\s+"), " ").takeIf { it.length in 1..MAX_LENGTH }?.let(::CrewName)
    }
}
