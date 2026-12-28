package mg.beef.app.feature.order.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import mg.beef.app.R
import mg.beef.app.feature.order.domain.Order

private const val SECOND = 1_000L

/** L'heure, relue à chaque seconde tant que l'app est visible. */
@Composable
fun rememberNow(): State<Long> {
    val owner = LocalLifecycleOwner.current
    return produceState(System.currentTimeMillis(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = System.currentTimeMillis()
                delay(SECOND - value % SECOND)
            }
        }
    }
}

/** Le temps passé. TalkBack lit des minutes, pas chaque seconde. */
@Composable
fun OrderClock(order: Order, color: Color, style: TextStyle, modifier: Modifier = Modifier) {
    val now by rememberNow()
    val elapsed = order.elapsedAt(now)
    val spoken = stringResource(R.string.fact_wait, elapsed.milliseconds.inWholeMinutes.toInt())
    Text(
        text = clockText(elapsed),
        color = color,
        style = style.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken }
    )
}

/** « 04:09 », puis « 1:04:09 » passé une heure. */
fun clockText(elapsedMillis: Long): String = elapsedMillis.milliseconds.toComponents { hours, minutes, seconds, _ ->
    val rest = String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    if (hours > 0) "$hours:$rest" else rest
}
