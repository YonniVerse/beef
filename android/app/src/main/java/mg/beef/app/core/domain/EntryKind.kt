package mg.beef.app.core.domain

/** Saisies qui partent au serveur. Leur nom est gardé dans la base. */
enum class EntryKind { ADD_PLACE, ADD_DISH, CORRECT_DISH, RECORD_MEAL, ADD_PHOTO, RATE_MEAL }

/** Saisie que le serveur a refusée pour de bon, à annoncer une fois. [label] nomme le lieu ou le plat. */
data class Refusal(val id: Long, val kind: EntryKind, val label: String, val isDuplicate: Boolean = false)
