package mg.beef.app.feature.order.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import kotlin.time.Duration.Companion.minutes
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.Stepper
import mg.beef.app.feature.meal.domain.MAX_WAIT_MINUTES
import mg.beef.app.feature.meal.ui.hourText
import mg.beef.app.feature.meal.ui.toLocalDateTime
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderProblem
import mg.beef.app.feature.order.domain.findTimeProblem

private const val MINUTES_PER_STEP = 5
private val StepMillis = MINUTES_PER_STEP.minutes.inWholeMilliseconds

/** Plus de trois heures : la durée se demande, et « Je ne sais plus » est une réponse. */
@Composable
fun ForgottenOrder(order: Order, actions: OrderActions, others: @Composable ColumnScope.() -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(0) }
    var isMissingShown by rememberSaveable { mutableStateOf(false) }
    PageFrame(order.placeName, actions.onClose, action = {
        val keep = {
            isMissingShown = minutes == 0
            if (minutes > 0) actions.onStop(order.startedAt + minutes.minutes.inWholeMilliseconds)
        }
        if (isMissingShown && minutes == 0) ErrorMessage(stringResource(R.string.error_order_no_wait))
        BeefButton(stringResource(R.string.order_keep_wait), keep)
        BeefButton(stringResource(R.string.order_unknown_wait), { actions.onStop(null) }, style = ButtonStyle.QUIET)
    }) {
        OrderBody(order) {
            Text(stringResource(R.string.order_forgotten), style = BeefText.action)
            Stepper(
                label = stringResource(R.string.extras_wait_label),
                value = if (minutes == 0) {
                    stringResource(R.string.extras_unknown)
                } else {
                    stringResource(R.string.extras_wait_value, minutes)
                },
                onLess = { minutes = (minutes - MINUTES_PER_STEP).coerceAtLeast(0) },
                onMore = { minutes = (minutes + MINUTES_PER_STEP).coerceAtMost(longestWaitOf(order)) }
            )
            others()
        }
    }
}

/** Une attente plus longue que le temps passé finirait dans l'avenir, et le serveur la refuserait. */
private fun longestWaitOf(order: Order): Int =
    (order.elapsedAt(System.currentTimeMillis()) / 1.minutes.inWholeMilliseconds)
        .coerceAtMost(MAX_WAIT_MINUTES.toLong()).toInt()

/** Corriger les heures. Celle du service n'apparaît qu'une fois la commande arrêtée. */
@Composable
fun OrderTimesScreen(order: Order, onClose: () -> Unit, onSave: (startedAt: Long?, stoppedAt: Long?) -> Unit) {
    var startedAt by rememberSaveable { mutableLongStateOf(order.startedAt) }
    var stoppedAt by rememberSaveable { mutableStateOf(order.stoppedAt) }
    var problem by rememberSaveable { mutableStateOf<OrderProblem?>(null) }
    val save = {
        problem = findTimeProblem(startedAt, stoppedAt, System.currentTimeMillis())
        if (problem == null) {
            onSave(startedAt.takeIf { it != order.startedAt }, stoppedAt.takeIf { it != order.stoppedAt })
        }
    }
    PageFrame(stringResource(R.string.order_correct), onClose, action = {
        problem?.let { ErrorMessage(stringResource(it.message)) }
        BeefButton(stringResource(R.string.facts_save), save)
    }) {
        OrderBody(order) {
            HourStepper(R.string.order_start_label, startedAt) { step -> startedAt += step }
            if (order.isStopped) {
                HourStepper(R.string.order_stop_label, stoppedAt) { step ->
                    stoppedAt = (stoppedAt ?: startedAt) + step
                }
            }
        }
    }
}

@Composable
private fun HourStepper(label: Int, moment: Long?, onStep: (Long) -> Unit) = Stepper(
    label = stringResource(label),
    value = moment?.toLocalDateTime()?.hourText() ?: stringResource(R.string.extras_unknown),
    onLess = { onStep(-StepMillis) },
    onMore = { onStep(StepMillis) }
)
