package mg.beef.app.feature.order.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.feature.meal.ui.hourText
import mg.beef.app.feature.meal.ui.label
import mg.beef.app.feature.meal.ui.toLocalDateTime
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderProblem

/** « À emporter, commandé à 19 h 12 ». */
@Composable
fun Order.startSentence(): String =
    stringResource(R.string.order_started, stringResource(mode.label), startedAt.toLocalDateTime().hourText())

@Composable
fun Order.endSentence(): String = stoppedAt
    ?.let { stringResource(R.string.order_stopped, it.toLocalDateTime().hourText()) }
    ?: stringResource(R.string.order_stopped_unknown)

@get:StringRes
val OrderProblem.message: Int
    get() = when (this) {
        OrderProblem.IN_FUTURE -> R.string.error_order_future
        OrderProblem.SERVED_BEFORE_ORDER -> R.string.error_order_inverted
    }
