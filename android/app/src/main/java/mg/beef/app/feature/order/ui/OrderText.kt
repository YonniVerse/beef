package mg.beef.app.feature.order.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import mg.beef.app.R
import mg.beef.app.feature.meal.ui.dayInSentence
import mg.beef.app.feature.meal.ui.hourText
import mg.beef.app.feature.meal.ui.label
import mg.beef.app.feature.meal.ui.toLocalDateTime
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderProblem

/** « À emporter, commandé à 19 h 12 ». */
@Composable
fun Order.startSentence(): String =
    stringResource(R.string.order_started, stringResource(mode.label), startedAt.momentInSentence())

@Composable
fun Order.endSentence(): String = stoppedAt
    ?.let { stringResource(R.string.order_stopped, it.momentInSentence()) }
    ?: stringResource(R.string.order_stopped_unknown)

/** « à 19 h 12 », avec le jour si ce n'est pas aujourd'hui. */
@Composable
fun Long.momentInSentence(): String {
    val moment = toLocalDateTime()
    return if (moment.toLocalDate() == LocalDate.now()) {
        stringResource(R.string.order_moment_today, moment.hourText())
    } else {
        stringResource(R.string.meal_moment, moment.dayInSentence(), moment.hourText())
    }
}

@get:StringRes
val OrderProblem.message: Int
    get() = when (this) {
        OrderProblem.IN_FUTURE -> R.string.error_order_future
        OrderProblem.SERVED_BEFORE_ORDER -> R.string.error_order_inverted
    }
