package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.BottomSheet
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

private const val PER_ROW = 4
private const val PER_ROW_LARGE_TEXT = 2
private val FaceSize = 76.dp
private val PlusSize = 32.dp

/** Les amis de la bande, en grand, et une place pour le prochain. Mon visage ouvre mon profil, un autre sa photo. */
@Composable
fun CrewFaces(crew: Crew, onOpenProfile: () -> Unit, onViewPhoto: (String) -> Unit, onInvite: () -> Unit) {
    val perRow = if (isLargeText()) PER_ROW_LARGE_TEXT else PER_ROW
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 26.dp)) {
        val cell = Modifier.width(maxWidth / perRow)
        // La place vide suit le dernier ami.
        val places: List<CrewMember?> = crew.members + null
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            places.chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.Center) {
                    row.forEach { member ->
                        if (member == null) {
                            InviteFace(onInvite, cell)
                        } else {
                            MemberCell(member, crew, onOpenProfile, onViewPhoto, cell)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberCell(
    member: CrewMember,
    crew: Crew,
    onOpenProfile: () -> Unit,
    onViewPhoto: (String) -> Unit,
    modifier: Modifier
) {
    val isSelf = member.id == crew.selfId
    val spoken = when {
        isSelf -> stringResource(R.string.crew_open_profile)
        member.photo != null -> stringResource(R.string.profile_photo_open, member.name)
        else -> member.name
    }
    val press = when {
        isSelf -> Modifier.pressable(onOpenProfile)
        member.photo != null -> Modifier.pressable({ onViewPhoto(member.id) })
        else -> Modifier
    }
    val name = if (isSelf) stringResource(R.string.crew_self) else member.name
    FaceCell(name, spoken, modifier.then(press)) {
        MemberFaces(listOf(member), crew, Modifier.clearAndSetSemantics { }, size = FaceSize)
    }
}

@Composable
private fun InviteFace(onInvite: () -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.crew_invite_short)
    FaceCell(label, stringResource(R.string.crew_invite_title), modifier.pressable(onInvite)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(FaceSize).background(ColorPair.FIELD.background, CircleShape)
        ) {
            Icon(
                painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = ColorPair.FIELD.foreground,
                modifier = Modifier.size(PlusSize)
            )
        }
    }
}

@Composable
private fun FaceCell(name: String, spoken: String, modifier: Modifier, face: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken }
    ) {
        face()
        // Le nom passe à la ligne entre deux mots et rétrécit un peu, plutôt que d'être coupé au milieu d'un mot.
        Text(
            text = name.replaceFirst(' ', '\n'),
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = BeefText.small.fontSize),
            modifier = Modifier.padding(horizontal = 3.dp),
            style = BeefText.small.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

/** Le code à dicter ou à copier, et le partage du lien. */
@Composable
fun InviteSheet(crew: Crew, onDismiss: () -> Unit) = BottomSheet(onDismiss) {
    SheetTitle(R.string.crew_invite_title)
    Text(stringResource(R.string.crew_invite_reason))
    InviteCodeField(crew.inviteCode)
    BeefButton(stringResource(R.string.invite_share_action), rememberInvitation(crew))
}
