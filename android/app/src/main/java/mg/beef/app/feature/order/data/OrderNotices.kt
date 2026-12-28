package mg.beef.app.feature.order.data

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.edit
import androidx.core.content.getSystemService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mg.beef.app.feature.order.domain.Order
import mg.beef.app.feature.order.domain.OrderAlerts
import mg.beef.app.feature.order.domain.OrderRepository
import mg.beef.app.feature.order.domain.offeredAt

private const val NOTICE_ID = 1
private const val ASKED = "isPermissionAsked"

/** Réveillé pile à la limite, rien n'aurait encore changé. */
private const val PAST_LIMIT_MILLIS = 1_000L

/**
 * Une notification par commande lancée sur ce téléphone. Le chronomètre est celui du système, calculé depuis l'heure de
 * départ : aucun service ne tourne. Les commandes des autres se voient dans l'app seulement : ce téléphone ne saurait
 * pas quand elles s'arrêtent.
 */
class OrderNotices(private val context: Context, private val repository: OrderRepository, private val now: () -> Long) :
    OrderAlerts {
    private val manager = checkNotNull(context.getSystemService<NotificationManager>())
    private val settings by lazy { context.getSharedPreferences("orders", Context.MODE_PRIVATE) }
    private val oneAtATime = Mutex()

    /** Déjà montrées : une notification balayée ne revient pas à chaque synchronisation. */
    private var shown = emptyMap<String, Notice>()

    private data class Notice(val startedAt: Long, val isForgotten: Boolean)

    override fun shouldAsk(): Boolean {
        val isNeeded = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (!isNeeded || settings.getBoolean(ASKED, false)) return false
        settings.edit { putBoolean(ASKED, true) }
        return true
    }

    override suspend fun refresh() = show(repository.orders.first())

    /** Suit les commandes tant que l'app vit. */
    suspend fun follow() = repository.orders.collect { show(it) }

    private suspend fun show(orders: List<Order>) = oneAtATime.withLock {
        if (!manager.areNotificationsEnabled()) return@withLock
        val running = orders.offeredAt(now()).filter { it.isStartedHere && !it.isStopped }
        val notices = running.associate { it.id to Notice(it.startedAt, it.isForgotten(now())) }
        manager.activeNotifications.filter { it.id == NOTICE_ID && it.tag !in notices }
            .forEach { manager.cancel(it.tag, NOTICE_ID) }
        running.filter { notices[it.id] != shown[it.id] }
            .forEach { manager.notify(it.id, NOTICE_ID, context.orderNotice(it, it.isForgotten(now()))) }
        val isChanged = notices != shown
        shown = notices
        if (isChanged) scheduleNextChange(running)
    }

    /** À trois heures elle demande la durée, à 48 heures elle s'éteint, même si l'app est fermée. */
    private fun scheduleNextChange(running: List<Order>) {
        val next = running.minOfOrNull { if (it.isForgotten(now())) it.expiresAt else it.forgottenAt } ?: return
        OrderNoticeWorker.schedule(context, next - now() + PAST_LIMIT_MILLIS)
    }
}
