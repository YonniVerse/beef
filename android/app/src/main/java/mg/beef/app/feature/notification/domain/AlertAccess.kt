package mg.beef.app.feature.notification.domain

import kotlinx.coroutines.flow.StateFlow

/** [IN_APP_ONLY] : cette version de Beef a été construite sans le service qui réveille le téléphone. */
enum class AlertState { IN_APP_ONLY, NOT_ASKED, REFUSED, ALLOWED }

/** Droit d'afficher des notifications hors de l'app. Beef ne le demande qu'une fois de lui-même. */
interface AlertAccess {
    val state: AlertState

    /** Choix de ce téléphone : les notifications s'affichent sans son ni vibration. */
    val isSilent: StateFlow<Boolean>

    fun silence(isSilent: Boolean)

    /** Vrai une seule fois, si la question a encore un sens. */
    fun takeOffer(): Boolean

    /** Vrai une seule fois pour le chrono, qui n'a pas besoin de Firebase. Un refus donné plus tôt vaut pour lui. */
    fun takePrompt(): Boolean

    /** Android a posé sa question : ensuite, seuls les réglages du téléphone y changent quelque chose. */
    fun markPrompted()
}
