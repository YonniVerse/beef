package mg.beef.app.feature.order.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.order.domain.Order

/** Quand la bande en suit plusieurs à la fois. */
@Composable
fun OrderListScreen(orders: List<Order>, onClose: () -> Unit, onOpen: (Order) -> Unit) {
    PageFrame(stringResource(R.string.order_list_title), onClose) {
        if (orders.isEmpty()) {
            Text(stringResource(R.string.order_list_empty), Modifier.padding(horizontal = 20.dp))
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp)) {
            items(orders, key = { it.id }) { order ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onOpen(order) }
                        .heightIn(min = 68.dp)
                        .padding(vertical = 8.dp)
                ) { OrderLine(order, ColorPair.BODY.foreground) }
            }
        }
    }
}
