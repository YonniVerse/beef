package mg.beef.app.feature.session.ui

import androidx.annotation.StringRes
import mg.beef.app.R
import mg.beef.app.feature.session.domain.SessionError

@get:StringRes
val SessionError.message: Int
    get() = when (this) {
        SessionError.OFFLINE -> R.string.error_offline
        SessionError.SERVICE_UNAVAILABLE -> R.string.error_service_unavailable
        SessionError.SIGN_IN_NOT_CONFIGURED -> R.string.error_sign_in_not_configured
        SessionError.NO_GOOGLE_ACCOUNT -> R.string.error_no_google_account
        SessionError.OTHER_ACCOUNT_PENDING -> R.string.error_other_account_pending
        SessionError.ENTRIES_PENDING -> R.string.error_entries_pending
        SessionError.UNFINISHED_ENTRY -> R.string.error_unfinished_rating
        SessionError.SIGN_IN_REFUSED -> R.string.error_sign_in_refused
        SessionError.INVALID_CREW_NAME -> R.string.error_invalid_crew_name
        SessionError.INVALID_INVITE_CODE -> R.string.error_invalid_invite_code
        SessionError.UNKNOWN_INVITE_CODE -> R.string.error_unknown_invite_code
        SessionError.ALREADY_IN_CREW -> R.string.error_already_in_crew
        SessionError.NOT_CREW_CREATOR -> R.string.error_not_crew_creator
        SessionError.CANNOT_REMOVE_SELF -> R.string.error_cannot_remove_self
        SessionError.CREW_MEMBER_NOT_FOUND -> R.string.error_crew_member_not_found
        SessionError.TOO_MANY_ATTEMPTS -> R.string.error_too_many_attempts
    }
