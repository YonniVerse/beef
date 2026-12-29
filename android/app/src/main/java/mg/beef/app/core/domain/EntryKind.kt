package mg.beef.app.core.domain

/**
 * Ce que touche une saisie. L'envoi et le refus passent en revue toutes les familles : un nouveau type doit en choisir
 * une, et une nouvelle famille ne compile pas tant qu'ils ne la connaissent pas.
 */
enum class EntryFamily {
    PLACE,
    MEAL,
    PHOTO,
    ORDER,

    /** Sortie prévue. Sauf pour l'ajout, la sortie est le parent de la saisie. */
    OUTING,
    GOAL,

    /** Mon nom, ma photo, mes goûts, mes réglages et mes notifications lues. */
    PROFILE
}

/** Saisies qui partent au serveur. Leur nom est gardé dans la base. */
enum class EntryKind(val family: EntryFamily) {
    ADD_PLACE(EntryFamily.PLACE),
    CORRECT_PLACE(EntryFamily.PLACE),
    ADD_FAVORITE(EntryFamily.PLACE),
    REMOVE_FAVORITE(EntryFamily.PLACE),
    ADD_DISH(EntryFamily.PLACE),
    CORRECT_DISH(EntryFamily.PLACE),
    RECORD_MEAL(EntryFamily.MEAL),
    JOIN_MEAL(EntryFamily.MEAL),
    LEAVE_MEAL(EntryFamily.MEAL),
    FILL_SHARE(EntryFamily.MEAL),
    CORRECT_MEAL(EntryFamily.MEAL),
    RATE_MEAL(EntryFamily.MEAL),
    DELETE_MEAL(EntryFamily.MEAL),
    ADD_PHOTO(EntryFamily.PHOTO),
    DELETE_PHOTO(EntryFamily.PHOTO),
    START_ORDER(EntryFamily.ORDER),
    STOP_ORDER(EntryFamily.ORDER),
    CORRECT_ORDER(EntryFamily.ORDER),
    ABANDON_ORDER(EntryFamily.ORDER),
    ADD_OUTING(EntryFamily.OUTING),
    CHANGE_OUTING(EntryFamily.OUTING),
    ANSWER_OUTING(EntryFamily.OUTING),
    LINK_OUTING_MEAL(EntryFamily.OUTING),
    DELETE_OUTING(EntryFamily.OUTING),
    ADD_GOAL(EntryFamily.GOAL),
    CHANGE_GOAL(EntryFamily.GOAL),
    REMOVE_GOAL(EntryFamily.GOAL),
    READ_NOTIFICATION(EntryFamily.PROFILE),
    READ_NOTIFICATIONS(EntryFamily.PROFILE),
    RENAME_SELF(EntryFamily.PROFILE),
    SET_SELF_PHOTO(EntryFamily.PROFILE),
    REMOVE_SELF_PHOTO(EntryFamily.PROFILE),
    SWITCH_TOPIC(EntryFamily.PROFILE),
    SET_TASTES(EntryFamily.PROFILE)
}

val OutingKinds = EntryKind.entries.filter { it.family == EntryFamily.OUTING }.toSet()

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
    NOT_PLACE_AUTHOR("not_place_author"),
    PLACE_VERIFIED("place_verified"),
    TOO_MANY_GOALS("goal_limit_reached"),
    GOAL_GONE("goal_not_found"),
    ADDING_BLOCKED("adding_blocked"),
    MENU_LIMIT("menu_limit_reached", "menu_daily_limit_reached"),
    REQUEST_TOO_LARGE("request_too_large"),
    OTHER;

    companion object {
        fun of(code: String): RefusalReason = entries.find { code in it.codes } ?: OTHER
    }
}
