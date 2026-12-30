package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SwitchRow
import mg.beef.app.feature.choose.ui.QuietAction
import mg.beef.app.feature.crew.ui.CrewActions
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
    PageFrame(
        title = null,
        onClose = actions.onClose,
        trailing = { QuietAction(stringResource(R.string.crew_settings), actions.onOpenSettings) }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            ProfileIdentity(crew, actions.identity, imports)
            Spacer(Modifier.height(20.dp))
            LinkRow(
                title = stringResource(R.string.tastes_title),
                onOpen = actions.identity.onOpenTastes,
                detail = stringResource(R.string.tastes_profile_detail)
            )
            uiState.favorite?.let { FavoriteDishCard(it, onOpen = { actions.onOpenMeal(it.mealId) }) }
            uiState.figures?.let { Figures(it) }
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
            ThemeChoices(uiState.theme, actions.settings.onTheme, topPadding = 8.dp)
            ColorChoices(uiState.colors, actions.settings.onColors, Modifier.padding(top = 16.dp))
            NotificationSettings(uiState, actions.settings, placeOf(ProfilePart.NOTIFICATIONS))
            GallerySwitch(uiState.galleryCopies, actions.settings.onCopyToGallery)
            Section(stringResource(R.string.profile_account)) {
                SignOutRow(session, crewActions)
                RowDivider()
                DeleteAccountAction(session, crewActions)
                RowDivider()
                LinkRow(stringResource(R.string.profile_about), actions.onOpenAbout, value = BuildConfig.VERSION_NAME)
            }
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
private fun Figures(figures: PersonFigures) {
    if (figures.mealCount == 0) return
    Section(stringResource(R.string.profile_figures)) {
        Text(
            text = pluralStringResource(R.plurals.profile_meals, figures.mealCount, figures.mealCount),
            style = BeefText.screenTitle
        )
        val dishes = pluralStringResource(R.plurals.dish_count, figures.dishCount, figures.dishCount)
        val photos = pluralStringResource(R.plurals.photo_count, figures.photoCount, figures.photoCount)
        val detail = if (figures.photoCount == 0) {
            stringResource(R.string.profile_figures_detail, dishes)
        } else {
            stringResource(R.string.profile_figures_detail_photos, dishes, photos)
        }
        Text(detail, Modifier.padding(top = 6.dp), color = ColorPair.SECONDARY.foreground)
    }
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
