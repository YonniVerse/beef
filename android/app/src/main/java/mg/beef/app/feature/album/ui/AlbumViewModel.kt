package mg.beef.app.feature.album.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.feature.album.data.DevicePhotoExporter
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.album.domain.ExportResult
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.album.domain.PhotoExporter

enum class ExportState { RUNNING, SAVED, SHARED, FAILED }

data class PhotoExport(val photoId: String, val state: ExportState)

/** [meals] est nul tant que l'album n'a pas été lu. */
data class AlbumUiState(val meals: List<MealPhotos>? = null, val export: PhotoExport? = null)

/** [original] rend les octets d'une photo tels que le serveur les donne, ou nul s'il n'y arrive pas. */
class AlbumViewModel(
    private val repository: AlbumRepository,
    private val exporter: PhotoExporter,
    private val original: suspend (String) -> ByteArray?
) : ViewModel() {
    private val export = MutableStateFlow<PhotoExport?>(null)
    val uiState: StateFlow<AlbumUiState> = combine(repository.meals(), export, ::AlbumUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, AlbumUiState())

    init {
        viewModelScope.launch { exporter.clean() }
    }

    /** L'adresse des originaux expire : sans ça, seule la vignette s'afficherait. */
    fun onPhotoOpened(mealId: String) {
        viewModelScope.launch { repository.refresh(mealId) }
    }

    fun add(mealId: String, photoIds: List<String>) {
        viewModelScope.launch { repository.add(mealId, photoIds) }
    }

    fun delete(photo: AlbumPhoto) {
        viewModelScope.launch { repository.delete(photo) }
    }

    /** Un seul enregistrement à la fois : deux appuis rapides feraient deux copies. */
    fun export(photo: AlbumPhoto) {
        if (export.value?.state == ExportState.RUNNING) return
        export.value = PhotoExport(photo.id, ExportState.RUNNING)
        viewModelScope.launch {
            val bytes = originalOf(photo)
            val state = when (bytes?.let { exporter.export(it) }) {
                ExportResult.SAVED -> ExportState.SAVED
                ExportResult.SHARED -> ExportState.SHARED
                ExportResult.FAILED, null -> ExportState.FAILED
            }
            export.value = PhotoExport(photo.id, state)
        }
    }

    /** L'adresse connue d'abord : ouverte récemment, la photo est encore sur le téléphone, même sans réseau. */
    private suspend fun originalOf(photo: AlbumPhoto): ByteArray? {
        val known = original(photo.full)
        if (known != null) return known
        repository.refresh(photo.mealId)
        return repository.meals().first().flatMap { it.photos }.find { it.id == photo.id }?.let { original(it.full) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as BeefApplication
                AlbumViewModel(
                    repository = application.services.albumRepository,
                    exporter = DevicePhotoExporter(application),
                    original = application.services.photoLoader::original
                )
            }
        }
    }
}
