package mg.beef.app.feature.outing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import mg.beef.app.BeefApplication
import mg.beef.app.feature.outing.domain.Outing
import mg.beef.app.feature.outing.domain.OutingRepository

class OutingsViewModel(repository: OutingRepository) : ViewModel() {
    /** `null` tant que les sorties ne sont pas lues, pour ne pas montrer l'écran vide à tort. */
    val outings: StateFlow<List<Outing>?> =
        repository.outings().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    companion object {
        val Factory = viewModelFactory {
            initializer { OutingsViewModel((this[APPLICATION_KEY] as BeefApplication).services.outingRepository) }
        }
    }
}
