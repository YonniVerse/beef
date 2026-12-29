package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import mg.beef.app.BuildConfig
import mg.beef.app.R
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.core.ui.FigureRow
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SwitchRow
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.SignOutAction
import mg.beef.app.feature.meal.ui.GalleryQuestion
import mg.beef.app.feature.meal.ui.PhotoImportViewModel
import mg.beef.app.feature.profile.domain.PersonFigures
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.SessionUiState

/** Mon profil (identité et chiffres) ou mes réglages, selon [start]. */
@Composable
fun ProfileScreen(
    crew: Crew,
    session: SessionUiState,
    uiState: ProfileUiState,
    crewActions: CrewActions,
    actions: ProfileActions,
    start: ProfilePart = ProfilePart.TOP,
    imports: PhotoImportViewModel = viewModel(factory = PhotoImportViewModel.Factory)
) {
    val photoState by imports.uiState.collectAsStateWithLifecycle()
    if (photoState.isAskingToKeep) GalleryQuestion(imports::answerKeeping)
    photoState.picked.firstOrNull()?.let { photoId ->
        CropScreen(imports.addressOf(photoId), onClose = imports::cancel) { frame ->
            actions.identity.onPhoto(photoId, frame)
            imports.clear()
        }
        return
    }
    if (start == ProfilePart.TOP) {
        ProfileOverview(crew, uiState, actions, imports)
    } else {
        SettingsContent(session, uiState, crewActions, actions, start)
    }
}

@Composable
private fun ProfileOverview(
    crew: Crew,
    uiState: ProfileUiState,
    actions: ProfileActions,
    imports: PhotoImportViewModel
) {
    PageFrame(stringResource(R.string.profile_title), actions.onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            ProfileIdentity(crew, actions.identity, imports)
            uiState.figures?.let { Figures(it) }
            Section(stringResource(R.string.profile_crew)) {
                val members = pluralStringResource(R.plurals.profile_crew_size, crew.members.size, crew.members.size)
                LinkRow(crew.name, members, actions.onOpenCrew)
                RowDivider()
                LinkRow(
                    stringResource(R.string.crew_settings),
                    stringResource(R.string.crew_settings_detail),
                    actions.onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun SettingsContent(
    session: SessionUiState,
    uiState: ProfileUiState,
    crewActions: CrewActions,
    actions: ProfileActions,
    start: ProfilePart
) {
    val scroll = rememberScrollState()
    val placeOf = rememberPlacing(start, scroll)
    PageFrame(stringResource(R.string.crew_settings), actions.onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            ThemeChoices(uiState.theme, actions.settings.onTheme, Modifier.padding(top = 0.dp))
            ColorChoices(uiState.colors, actions.settings.onColors, Modifier.padding(top = 20.dp))
            GallerySwitch(uiState.galleryCopies, actions.settings.onCopyToGallery)
            NotificationSettings(uiState, actions.settings, placeOf(ProfilePart.NOTIFICATIONS))
            Section(stringResource(R.string.profile_account)) {
                SignOutAction(session, crewActions, text = R.string.profile_sign_out)
                DeleteAccountAction(session, crewActions)
            }
            RowDivider(Modifier.padding(top = 16.dp, bottom = 4.dp))
            LinkRow(
                stringResource(R.string.profile_about),
                stringResource(R.string.profile_version, BuildConfig.VERSION_NAME),
                actions.onOpenAbout
            )
        }
    }
}

/** Défile une seule fois jusqu'à [start] dès que la section est posée, sans attendre le réseau. */
@Composable
private fun rememberPlacing(start: ProfilePart, scroll: ScrollState): (ProfilePart) -> Modifier {
    val tops = remember { mutableMapOf<ProfilePart, Float>() }
    var hasScrolled by rememberSaveable { mutableStateOf(start != ProfilePart.NOTIFICATIONS) }
    var placedCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(placedCount) {
        if (hasScrolled || tops[start] == null) return@LaunchedEffect
        withFrameNanos { }
        tops[start]?.let { scroll.scrollTo(it.roundToInt()) }
        hasScrolled = true
    }
    return { part ->
        Modifier.onPlaced {
            tops[part] = it.positionInParent().y
            placedCount++
        }
    }
}

@Composable
private fun Figures(figures: PersonFigures) = Section(stringResource(R.string.profile_figures)) {
    FigureRow(figures.mealCount, R.plurals.profile_meals)
    RowDivider()
    FigureRow(figures.dishCount, R.plurals.profile_dishes)
    RowDivider()
    FigureRow(figures.photoCount, R.plurals.profile_photos)
}

@Composable
private fun GallerySwitch(copies: GalleryCopies, onCopy: (Boolean) -> Unit) {
    if (copies == GalleryCopies.UNAVAILABLE) return
    Section(stringResource(R.string.photos_title)) {
        SwitchRow(
            label = stringResource(R.string.gallery_setting),
            isOn = copies == GalleryCopies.KEPT,
            onChange = onCopy,
            reason = stringResource(R.string.gallery_setting_reason)
        )
    }
}
