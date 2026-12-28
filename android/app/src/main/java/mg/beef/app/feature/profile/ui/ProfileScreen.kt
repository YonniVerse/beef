package mg.beef.app.feature.profile.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import mg.beef.app.BuildConfig
import mg.beef.app.R
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.FigureRow
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SwitchRow
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.crew.ui.CrewActions
import mg.beef.app.feature.crew.ui.SignOutAction
import mg.beef.app.feature.profile.domain.NotificationTopic
import mg.beef.app.feature.profile.domain.PersonFigures
import mg.beef.app.feature.profile.domain.PersonName
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces
import mg.beef.app.feature.session.ui.SessionUiState

/** Mon compte, puis mes réglages par catégories. [start] : la catégorie à montrer d'abord. */
@Composable
fun ProfileScreen(
    crew: Crew,
    session: SessionUiState,
    uiState: ProfileUiState,
    crewActions: CrewActions,
    actions: ProfileActions,
    start: ProfilePart = ProfilePart.TOP
) {
    val scroll = rememberScrollState()
    val tops = remember { mutableMapOf<ProfilePart, Float>() }
    var hasScrolled by rememberSaveable { mutableStateOf(start == ProfilePart.TOP) }
    // Une fois les réglages reçus : la page ne bouge plus ensuite.
    LaunchedEffect(uiState.mutedTopics != null) {
        if (hasScrolled || uiState.mutedTopics == null) return@LaunchedEffect
        // Les réglages viennent d'agrandir la page : attendre qu'elle soit mesurée.
        withFrameNanos { }
        tops[start]?.let { scroll.scrollTo(it.roundToInt()) }
        hasScrolled = true
    }
    val placeOf = { part: ProfilePart -> Modifier.onPlaced { tops[part] = it.positionInParent().y } }
    PageFrame(stringResource(R.string.profile_title), actions.onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 20.dp)) {
            Identity(crew, actions.onRename)
            uiState.figures?.let { Figures(it) }
            Column(placeOf(ProfilePart.SETTINGS)) {
                ThemeChoices(uiState.theme, actions.settings.onTheme)
                ColorChoices(uiState.colors, actions.settings.onColors, Modifier.padding(top = 20.dp))
            }
            GallerySwitch(uiState.galleryCopies, actions.settings.onCopyToGallery)
            TopicSwitches(uiState.mutedTopics, actions.settings.onSwitch, placeOf(ProfilePart.NOTIFICATIONS))
            Section(stringResource(R.string.profile_crew)) {
                val members = pluralStringResource(R.plurals.profile_crew_size, crew.members.size, crew.members.size)
                LinkRow(crew.name, members, actions.onOpenCrew)
            }
            Section(stringResource(R.string.profile_account)) {
                SignOutAction(session, crewActions, text = R.string.profile_sign_out)
                DeleteAccountAction(session, crewActions)
            }
            Section(stringResource(R.string.profile_about), Modifier.padding(bottom = 24.dp)) {
                Text(stringResource(R.string.profile_version, BuildConfig.VERSION_NAME))
                TextLink(stringResource(R.string.photo_credits_title), actions.onOpenCredits)
            }
        }
    }
}

@Composable
private fun Identity(crew: Crew, onRename: (PersonName) -> Unit) {
    val self = crew.self ?: return
    var isRenaming by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        MemberFaces(listOf(self), crew, size = 76.dp)
        Text(self.name, Modifier.weight(1f), style = BeefText.screenTitle)
    }
    BeefButton(
        text = stringResource(R.string.profile_rename),
        onClick = { isRenaming = true },
        modifier = Modifier.padding(top = 18.dp),
        style = ButtonStyle.QUIET
    )
    if (!isRenaming) return
    RenameSheet(self.name, onDismiss = { isRenaming = false }) { name ->
        isRenaming = false
        onRename(name)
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

/** Un type coupé n'est plus créé par le serveur : il ne vient ni dans la liste, ni dans le compteur. */
@Composable
private fun TopicSwitches(
    mutedTopics: Set<NotificationTopic>?,
    onSwitch: (NotificationTopic, Boolean) -> Unit,
    modifier: Modifier = Modifier
) = Section(stringResource(R.string.notifications_title), modifier) {
    if (mutedTopics == null) {
        Text(stringResource(R.string.profile_topics_waiting), color = ColorPair.SECONDARY.foreground)
        return@Section
    }
    Text(stringResource(R.string.profile_topics_reason), color = ColorPair.SECONDARY.foreground)
    NotificationTopic.entries.forEachIndexed { index, topic ->
        if (index > 0) RowDivider()
        SwitchRow(stringResource(topic.label), topic !in mutedTopics, onChange = { onSwitch(topic, it) })
    }
}

@get:StringRes
private val NotificationTopic.label: Int
    get() = when (this) {
        NotificationTopic.MEALS_TO_RATE -> R.string.topic_meals_to_rate
        NotificationTopic.RATINGS_REVEALED -> R.string.topic_ratings_revealed
        NotificationTopic.OUTINGS -> R.string.topic_outings
        NotificationTopic.GOALS -> R.string.goals_title_short
        NotificationTopic.MEMBERS -> R.string.topic_members
        NotificationTopic.PHOTOS -> R.string.topic_photos
    }
