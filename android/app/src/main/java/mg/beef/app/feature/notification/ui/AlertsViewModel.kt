package mg.beef.app.feature.notification.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.notification.domain.AlertAccess
import mg.beef.app.feature.notification.domain.AlertState

/** Droit d'afficher des notifications. [onAllowed] rattrape ce qui n'a pas pu s'afficher, comme un chrono lancé. */
class AlertsViewModel(private val access: AlertAccess, private val onAllowed: suspend () -> Unit) : ViewModel() {
    private val mutableState = MutableStateFlow(access.state)
    val state: StateFlow<AlertState> = mutableState.asStateFlow()
    val isSilent: StateFlow<Boolean> = access.isSilent
    private val mutableIsOffering = MutableStateFlow(false)
    val isOffering: StateFlow<Boolean> = mutableIsOffering.asStateFlow()

    /** Au retour dans l'app : le choix se change aussi dans les réglages du téléphone. */
    fun refresh() {
        val wasAllowed = state.value == AlertState.ALLOWED
        mutableState.value = access.state
        if (!wasAllowed && state.value == AlertState.ALLOWED) viewModelScope.launch { onAllowed() }
    }

    /** Un repas ou une sortie vient d'être enregistré : la bande aura bientôt quelque chose à dire. */
    fun offerOnce() {
        if (access.takeOffer()) mutableIsOffering.value = true
    }

    fun endOffer() {
        mutableIsOffering.value = false
    }

    fun silence(isSilent: Boolean) = access.silence(isSilent)

    fun markPrompted() = access.markPrompted()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                AlertsViewModel(services.push.alerts, services.orderNotices::refresh)
            }
        }
    }
}
