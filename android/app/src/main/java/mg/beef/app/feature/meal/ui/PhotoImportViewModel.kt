package mg.beef.app.feature.meal.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.feature.meal.domain.PhotoImports

private const val PICKED = "picked"
private const val MEAL = "meal"
private const val ASKING = "asking"

enum class ImportProblem { UNREADABLE, NOT_IN_GALLERY }
enum class ImportSource { CAMERA, GALLERY }

/** [picked] : photos prêtes, qui attendent d'aller dans un repas. [mealId] : celui qu'on a déjà choisi. */
@Immutable
data class PhotoImportUiState(
    val picked: List<String> = emptyList(),
    val mealId: String? = null,
    val importingSource: ImportSource? = null,
    val isAskingToKeep: Boolean = false,
    val problem: ImportProblem? = null
) {
    val isImporting: Boolean get() = importingSource != null
}

/** Photos choisies ou prises, jusqu'à leur ajout. Le choix survit à une rotation et à l'arrêt de l'app par Android. */
class PhotoImportViewModel(private val saved: SavedStateHandle, private val imports: PhotoImports) : ViewModel() {
    private val mutableState = MutableStateFlow(
        PhotoImportUiState(
            picked = saved.get<ArrayList<String>>(PICKED).orEmpty(),
            mealId = saved[MEAL],
            isAskingToKeep = saved[ASKING] ?: false
        )
    )
    val uiState: StateFlow<PhotoImportUiState> = mutableState.asStateFlow()
    val addressOf: (String) -> String = imports::addressOf

    private fun change(next: (PhotoImportUiState) -> PhotoImportUiState) {
        val state = mutableState.updateAndGet(next)
        saved[PICKED] = ArrayList(state.picked)
        saved[MEAL] = state.mealId
        saved[ASKING] = state.isAskingToKeep
    }

    /** À choisir avant d'ouvrir le sélecteur : l'app peut s'arrêter pendant qu'il est ouvert. */
    fun aim(mealId: String?) = change { it.copy(mealId = mealId) }

    fun import(addresses: List<String>) = prepare(ImportSource.GALLERY, addresses.size) {
        addresses.mapNotNull { imports.import(it) }
    }

    fun importCapture() = prepare(ImportSource.CAMERA, expectedCount = 1) {
        val ids = listOfNotNull(imports.importCapture())
        when (imports.galleryCopies.takeIf { ids.isNotEmpty() }) {
            GalleryCopies.UNDECIDED -> change { it.copy(isAskingToKeep = true) }
            GalleryCopies.KEPT -> copyToGallery()
            GalleryCopies.SKIPPED, GalleryCopies.UNAVAILABLE, null -> imports.dropCapture()
        }
        ids
    }

    private fun prepare(source: ImportSource, expectedCount: Int, read: suspend () -> List<String>) {
        change { it.copy(importingSource = source, problem = null) }
        viewModelScope.launch {
            val ids = read()
            change {
                val problem = if (ids.size < expectedCount) ImportProblem.UNREADABLE else it.problem
                it.copy(picked = it.picked + ids, importingSource = null, problem = problem)
            }
        }
    }

    fun answerKeeping(isKept: Boolean) {
        imports.chooseGalleryCopies(isKept)
        change { it.copy(isAskingToKeep = false) }
        viewModelScope.launch { if (isKept) copyToGallery() else imports.dropCapture() }
    }

    /** L'original porte encore sa position : il ne reste pas dans Beef. */
    private suspend fun copyToGallery() {
        val isCopied = imports.copyCaptureToGallery()
        imports.dropCapture()
        if (!isCopied) change { it.copy(problem = ImportProblem.NOT_IN_GALLERY) }
    }

    fun keepOnly(ids: List<String>) {
        val leftOut = uiState.value.picked - ids.toSet()
        change { it.copy(picked = ids) }
        viewModelScope.launch { imports.delete(leftOut) }
    }

    /** Les photos sont dans un repas. */
    fun clear() = change { it.copy(picked = emptyList(), mealId = null) }

    fun cancel() {
        keepOnly(emptyList())
        clear()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                PhotoImportViewModel(createSavedStateHandle(), services.photoImports)
            }
        }
    }
}
