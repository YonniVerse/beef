package mg.beef.app.feature.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import mg.beef.app.BeefApplication

private const val STOP_MILLIS = 5_000L

class NetworkViewModel(isOnline: Flow<Boolean>) : ViewModel() {
    /** Faux le temps de le savoir : le signe n'apparaît pas pour rien à l'ouverture. */
    val isOffline: StateFlow<Boolean> =
        isOnline.map { !it }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MILLIS), false)

    companion object {
        val Factory = viewModelFactory {
            initializer { NetworkViewModel((this[APPLICATION_KEY] as BeefApplication).services.network.isOnlineNow) }
        }
    }
}
