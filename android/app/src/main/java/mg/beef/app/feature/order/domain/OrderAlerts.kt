package mg.beef.app.feature.order.domain

/** Chrono visible hors de l'app. Sans autorisation, il continue dans l'app seulement. */
interface OrderAlerts {
    /** Vrai une seule fois, au premier départ. */
    fun shouldAsk(): Boolean

    /** Accorde les notifications aux commandes en cours. */
    suspend fun refresh()
}

/** Commande ouverte depuis une notification. [isServed] : la personne a touché « C'est servi ». */
data class OrderLink(val orderId: String, val isServed: Boolean)
