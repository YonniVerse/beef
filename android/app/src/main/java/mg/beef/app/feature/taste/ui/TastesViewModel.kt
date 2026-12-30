package mg.beef.app.feature.taste.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import mg.beef.app.BeefApplication
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteRepository
import mg.beef.app.feature.taste.domain.findFamilyPhotos

/** [photos] : une photo du groupe pour certaines familles seulement. */
@Immutable
data class TastesUiState(
    val answers: Map<TasteFamily, TasteAnswer> = emptyMap(),
    val photos: Map<TasteFamily, String> = emptyMap()
)

/** Mes réponses, pour le jeu et pour la page du profil. */
class TastesViewModel(
    private val selfId: String,
    private val repository: TasteRepository,
    album: AlbumRepository,
    dispatcher: CoroutineDispatcher
) : ViewModel() {
    /** Ce que je viens de répondre ici, visible sans attendre l'écriture. Une réponse nulle est retirée. */
    private val changes = MutableStateFlow(emptyMap<TasteFamily, TasteAnswer?>())
    private val saving = Mutex()

    private val photos = combine(repository.memory, album.meals()) { memory, meals ->
        memory.answers[selfId].orEmpty() to findFamilyPhotos(memory.eaten, meals, ZoneId.systemDefault())
    }.flowOn(dispatcher)

    /** Nul tant que les réponses ne sont pas lues. */
    val uiState: StateFlow<TastesUiState?> = combine(photos, changes) { (answers, photos), changes ->
        TastesUiState(answers.changedBy(changes), photos)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Une [answer] nulle retire la réponse. Fermer la page tout de suite après ne la perd pas. */
    fun answer(family: TasteFamily, answer: TasteAnswer?) {
        changes.update { it + (family to answer) }
        viewModelScope.launch {
            withContext(NonCancellable) {
                // Une à la fois : la dernière écrite est toujours la plus complète.
                saving.withLock {
                    val known = repository.memory.first().answers[selfId].orEmpty()
                    repository.saveMyAnswers(known.changedBy(changes.value))
                }
            }
        }
    }

    companion object {
        fun factory(selfId: String) = viewModelFactory {
            initializer {
                val services = (this[APPLICATION_KEY] as BeefApplication).services
                TastesViewModel(selfId, services.tasteRepository, services.albumRepository, Dispatchers.Default)
            }
        }
    }
}

private fun Map<TasteFamily, TasteAnswer>.changedBy(changes: Map<TasteFamily, TasteAnswer?>) = buildMap {
    putAll(this@changedBy)
    changes.forEach { (family, answer) -> if (answer == null) remove(family) else put(family, answer) }
}
