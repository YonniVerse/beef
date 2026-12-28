package mg.beef.app.core.domain

/** Saisies qui partent au serveur. Leur nom est gardé dans la base. */
enum class EntryKind {
    ADD_PLACE,
    ADD_FAVORITE,
    REMOVE_FAVORITE,
    ADD_DISH,
    CORRECT_DISH,
    RECORD_MEAL,
    JOIN_MEAL,
    LEAVE_MEAL,
    FILL_SHARE,
    CORRECT_MEAL,
    ADD_PHOTO,
    DELETE_PHOTO,
    RATE_MEAL,
    DELETE_MEAL,
    START_ORDER,
    STOP_ORDER,
    CORRECT_ORDER,
    ABANDON_ORDER,
    ADD_OUTING,
    CHANGE_OUTING,
    ANSWER_OUTING,
    LINK_OUTING_MEAL,
    DELETE_OUTING
}

/** Tout ce qui concerne une sortie prévue. Sauf pour l'ajout, la sortie est le parent de la saisie. */
val OutingKinds = setOf(
    EntryKind.ADD_OUTING,
    EntryKind.CHANGE_OUTING,
    EntryKind.ANSWER_OUTING,
    EntryKind.LINK_OUTING_MEAL,
    EntryKind.DELETE_OUTING
)

/** Saisie que le serveur a refusée pour de bon, à annoncer une fois. [label] nomme le lieu ou le plat. */
data class Refusal(
    val id: Long,
    val kind: EntryKind,
    val label: String,
    val reason: RefusalReason = RefusalReason.OTHER
)

/** Ce que la personne peut comprendre d'un refus. [codes] sont ceux du serveur. */
enum class RefusalReason(vararg val codes: String) {
    DUPLICATE("place_already_exists", "menu_item_already_exists"),
    TOO_MANY_FAVORITES("favorite_limit_reached"),
    MEAL_GONE("meal_not_found"),
    REVEALED("meal_revealed", "rating_locked"),
    ALREADY_RATED("share_rated"),
    ALREADY_FILLED("share_filled"),
    TOO_FEW_PEOPLE("too_few_participants"),
    NOT_AUTHOR("not_meal_author"),
    OUTING_CLOSED("outing_closed", "meal_already_linked"),
    OUTING_GONE("outing_not_found"),
    OUTING_NOT_AUTHOR("not_outing_author"),
    CREW_NOT_READY("crew_not_ready"),
    OUTING_LIMIT("outing_limit_reached"),
    PHOTO_NOT_AUTHOR("not_photo_author"),
    FILLED_BY_OTHERS("meal_shared"),
    NOT_PRESENT("not_a_participant"),
    IN_FUTURE("meal_in_future"),
    OTHER;

    companion object {
        fun of(code: String): RefusalReason = entries.find { code in it.codes } ?: OTHER
    }
}
