package mg.beef.app.feature.update.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.StateFlow
import mg.beef.app.BeefApplication
import mg.beef.app.feature.update.data.AndroidUpdateInstaller
import mg.beef.app.feature.update.data.InstallState
import mg.beef.app.feature.update.data.UpdateManager
import mg.beef.app.feature.update.data.UpdateState
import mg.beef.app.feature.update.domain.Release

class UpdateViewModel(private val manager: UpdateManager, private val installer: AndroidUpdateInstaller) : ViewModel() {
    val state: StateFlow<UpdateState> = manager.state
    val installation: StateFlow<InstallState> = installer.state

    fun checkNow() = manager.checkNow(isManual = true)

    fun dismiss(versionCode: Int) = manager.dismiss(versionCode)

    fun markNewsSeen() = manager.markNewsSeen()

    fun install(release: Release) = installer.install(release)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                UpdateViewModel(services.updateManager, services.updateInstaller)
            }
        }
    }
}
