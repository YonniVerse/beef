package mg.beef.app.feature.profile.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mg.beef.app.BeefApplication
import mg.beef.app.core.data.display.ThemeStore
import mg.beef.app.core.data.photo.GalleryStore
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.core.domain.ThemeChoice
import mg.beef.app.core.ui.theme.ColorTheme
import mg.beef.app.feature.notification.domain.AlertState
import mg.beef.app.feature.profile.domain.FavoriteDish
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.domain.PersonFigures
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.profile.domain.PhotoFrame
import mg.beef.app.feature.profile.domain.ProfileRepository

/** [mutedTopics] nul : le serveur n'a pas encore donné les réglages. [alerts] et [isSilent] viennent du téléphone. */
@Immutable
data class ProfileUiState(
    val figures: PersonFigures? = null,
    val favorite: FavoriteDish? = null,
    val mutedTopics: Set<NotificationTopic>? = null,
    val theme: ThemeChoice = ThemeChoice.PHONE,
    val colors: ColorTheme = ColorTheme.DEFAULT,
    val galleryCopies: GalleryCopies = GalleryCopies.UNAVAILABLE,
    val alerts: AlertState = AlertState.IN_APP_ONLY,
    val isSilent: Boolean = false
)

class ProfileViewModel(
    private val selfId: String,
    private val repository: ProfileRepository,
    private val themes: ThemeStore,
    private val gallery: GalleryStore
) : ViewModel() {
    val uiState: StateFlow<ProfileUiState> =
        combine(
            combine(repository.figuresOf(selfId), repository.favoriteDishOf(selfId), ::Pair),
            repository.mutedTopics,
            themes.theme,
            themes.colors,
            gallery.copies
        ) { (figures, favorite), mutedTopics, theme, colors, copies ->
            ProfileUiState(figures, favorite, mutedTopics, theme, colors, copies)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, initialState())

    private fun initialState() = ProfileUiState(
        theme = themes.theme.value,
        colors = themes.colors.value,
        galleryCopies = gallery.copies.value
    )

    init {
        viewModelScope.launch { repository.refresh() }
    }

    fun rename(name: PersonName) {
        viewModelScope.launch { repository.rename(selfId, name) }
    }

    fun changePhoto(photoId: String, frame: PhotoFrame) {
        viewModelScope.launch { repository.changePhoto(selfId, photoId, frame) }
    }

    fun removePhoto() {
        viewModelScope.launch { repository.removePhoto(selfId) }
    }

    fun switchTopic(topic: NotificationTopic, isEnabled: Boolean) {
        viewModelScope.launch { repository.switchTopic(topic, isEnabled) }
    }

    fun chooseTheme(theme: ThemeChoice) = themes.choose(theme)

    fun chooseColors(colors: ColorTheme) = themes.chooseColors(colors)

    fun copyToGallery(isKept: Boolean) = gallery.choose(isKept)

    companion object {
        fun factory(selfId: String) = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as BeefApplication
                val services = application.services
                ProfileViewModel(selfId, services.profileRepository, application.themeStore, services.galleryStore)
            }
        }
    }
}
