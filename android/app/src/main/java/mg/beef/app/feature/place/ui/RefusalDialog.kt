package mg.beef.app.feature.place.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.domain.OutingKinds
import mg.beef.app.core.domain.Refusal
import mg.beef.app.core.domain.RefusalReason
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair

/** Une saisie a disparu : la personne doit savoir pourquoi, même si l'envoi a eu lieu sans elle. */
@Composable
fun RefusalDialog(refusal: Refusal, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BeefButton(stringResource(R.string.refusal_dismiss), onDismiss) },
        title = { Text(refusal.titleText(), style = BeefText.sheetTitle) },
        text = { Text(stringResource(refusal.explanation), style = BeefText.body) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

/** Une sortie dont le lieu est à décider n'a pas de nom à citer. */
@Composable
private fun Refusal.titleText(): String = if (kind in OutingKinds && label.isEmpty()) {
    stringResource(R.string.refusal_outing_unnamed)
} else {
    stringResource(title, label)
}

private val Refusal.title: Int
    get() = when (kind) {
        EntryKind.ADD_PLACE, EntryKind.ADD_DISH -> R.string.refusal_title

        EntryKind.ADD_FAVORITE, EntryKind.REMOVE_FAVORITE -> R.string.refusal_favorite_title

        EntryKind.CORRECT_DISH -> R.string.refusal_correction_title

        EntryKind.RECORD_MEAL -> R.string.refusal_meal_title

        EntryKind.ADD_PHOTO -> R.string.refusal_photo_title

        EntryKind.RATE_MEAL -> R.string.refusal_rating_title

        EntryKind.DELETE_MEAL -> R.string.refusal_delete_title

        EntryKind.DELETE_PHOTO -> R.string.refusal_photo_delete_title

        EntryKind.ADD_OUTING, EntryKind.CHANGE_OUTING, EntryKind.ANSWER_OUTING,
        EntryKind.LINK_OUTING_MEAL, EntryKind.DELETE_OUTING -> R.string.refusal_outing_title

        EntryKind.JOIN_MEAL, EntryKind.LEAVE_MEAL -> R.string.refusal_presence_title

        EntryKind.FILL_SHARE -> R.string.refusal_share_title

        EntryKind.CORRECT_MEAL -> R.string.refusal_facts_title

        EntryKind.START_ORDER, EntryKind.STOP_ORDER, EntryKind.CORRECT_ORDER, EntryKind.ABANDON_ORDER ->
            R.string.refusal_order_title

        EntryKind.CORRECT_PLACE -> R.string.refusal_correction_title

        EntryKind.ADD_GOAL -> R.string.refusal_goal_title

        EntryKind.CHANGE_GOAL, EntryKind.REMOVE_GOAL -> R.string.refusal_goal_change_title

        EntryKind.READ_NOTIFICATION, EntryKind.READ_NOTIFICATIONS -> R.string.refusal_read_title

        EntryKind.RENAME_SELF -> R.string.refusal_name_title

        EntryKind.SWITCH_TOPIC -> R.string.refusal_topic_title
    }

private val Refusal.explanation: Int
    get() = when (reason) {
        RefusalReason.DUPLICATE ->
            if (kind == EntryKind.CORRECT_DISH) R.string.refusal_correction_duplicate else R.string.refusal_duplicate

        RefusalReason.TOO_MANY_FAVORITES -> R.string.refusal_too_many_favorites

        RefusalReason.MEAL_GONE -> R.string.refusal_meal_gone

        RefusalReason.REVEALED -> R.string.refusal_revealed

        RefusalReason.ALREADY_RATED -> R.string.refusal_already_rated

        RefusalReason.ALREADY_FILLED -> R.string.refusal_already_filled

        RefusalReason.TOO_FEW_PEOPLE -> R.string.refusal_too_few

        RefusalReason.NOT_AUTHOR -> R.string.refusal_not_author

        RefusalReason.FILLED_BY_OTHERS -> R.string.refusal_filled_by_others

        RefusalReason.NOT_PRESENT -> R.string.refusal_not_present

        RefusalReason.IN_FUTURE -> R.string.refusal_in_future

        RefusalReason.PHOTO_NOT_AUTHOR -> R.string.refusal_photo_not_author

        RefusalReason.OUTING_GONE -> R.string.refusal_outing_gone

        RefusalReason.OUTING_CLOSED -> R.string.refusal_outing_closed

        RefusalReason.OUTING_NOT_AUTHOR -> R.string.refusal_outing_not_author

        RefusalReason.CREW_NOT_READY -> R.string.refusal_crew_not_ready

        RefusalReason.OUTING_LIMIT -> R.string.refusal_outing_limit

        RefusalReason.NOT_PLACE_AUTHOR -> R.string.refusal_not_place_author

        RefusalReason.PLACE_VERIFIED -> R.string.refusal_place_verified

        RefusalReason.TOO_MANY_GOALS -> R.string.refusal_too_many_goals

        RefusalReason.GOAL_GONE -> R.string.refusal_goal_gone

        RefusalReason.OTHER -> kind.unexplained
    }

/** Le serveur n'a rien dit que la personne puisse comprendre : on lui dit quoi vérifier. */
private val EntryKind.unexplained: Int
    get() = when (this) {
        EntryKind.ADD_PLACE -> R.string.refusal_other

        EntryKind.ADD_DISH, EntryKind.CORRECT_DISH -> R.string.refusal_dish

        EntryKind.RECORD_MEAL -> R.string.refusal_meal

        EntryKind.ADD_FAVORITE, EntryKind.REMOVE_FAVORITE -> R.string.refusal_favorite

        EntryKind.ADD_PHOTO -> R.string.refusal_photo

        EntryKind.RATE_MEAL -> R.string.refusal_rating

        EntryKind.START_ORDER, EntryKind.STOP_ORDER, EntryKind.CORRECT_ORDER, EntryKind.ABANDON_ORDER ->
            R.string.refusal_order

        EntryKind.ADD_OUTING, EntryKind.CHANGE_OUTING, EntryKind.ANSWER_OUTING,
        EntryKind.LINK_OUTING_MEAL, EntryKind.DELETE_OUTING -> R.string.refusal_outing

        EntryKind.CORRECT_PLACE -> R.string.refusal_place

        EntryKind.ADD_GOAL, EntryKind.CHANGE_GOAL, EntryKind.REMOVE_GOAL -> R.string.refusal_goal

        EntryKind.READ_NOTIFICATION, EntryKind.READ_NOTIFICATIONS, EntryKind.RENAME_SELF, EntryKind.SWITCH_TOPIC ->
            R.string.refusal_personal

        EntryKind.JOIN_MEAL, EntryKind.LEAVE_MEAL, EntryKind.FILL_SHARE, EntryKind.CORRECT_MEAL,
        EntryKind.DELETE_MEAL, EntryKind.DELETE_PHOTO -> R.string.refusal_change
    }
