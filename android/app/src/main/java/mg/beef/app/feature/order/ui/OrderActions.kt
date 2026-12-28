package mg.beef.app.feature.order.ui

/** Ce qu'on peut faire d'une commande. [onStop] reçoit l'heure du service, ou rien si personne ne la connaît. */
class OrderActions(
    val onClose: () -> Unit,
    val onServed: () -> Unit,
    val onStop: (Long?) -> Unit,
    val onRecordMeal: () -> Unit,
    val onCorrect: (startedAt: Long?, stoppedAt: Long?) -> Unit,
    val onAbandon: () -> Unit
)
