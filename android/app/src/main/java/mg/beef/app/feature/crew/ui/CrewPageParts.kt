package mg.beef.app.feature.crew.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

private val MIN_TOUCH_SIZE = 48.dp
private val HEADER_ICON_SIZE = 20.dp

@Composable
fun CrewHeaderEditButton(onRename: () -> Unit) {
    val label = stringResource(R.string.crew_rename)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(MIN_TOUCH_SIZE)
            .clip(CircleShape)
            .pressable(onRename)
            .semantics { contentDescription = label }
    ) {
        Icon(
            painterResource(R.drawable.ic_edit),
            contentDescription = null,
            tint = ColorPair.SECONDARY.foreground,
            modifier = Modifier.size(HEADER_ICON_SIZE)
        )
    }
}

@Composable
fun CrewMemberAvatar(member: CrewMember, crew: Crew, onViewPhoto: () -> Unit) {
    val viewPhotoLabel = stringResource(R.string.profile_photo_open, member.name)
    val clickable = if (member.photo != null) {
        Modifier.clickable(onClickLabel = viewPhotoLabel, role = Role.Button, onClick = onViewPhoto)
    } else {
        Modifier
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .sizeIn(minWidth = MIN_TOUCH_SIZE, minHeight = MIN_TOUCH_SIZE)
            .clip(CircleShape)
            .then(clickable)
    ) {
        MemberFaces(listOf(member), crew, size = 46.dp)
    }
}
