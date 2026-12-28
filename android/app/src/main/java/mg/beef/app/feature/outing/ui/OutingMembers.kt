package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

/** Toute la bande, y compris qui n'a pas encore répondu. */
@Composable
fun OutingMembers(outing: PlannedOuting, crew: Crew, modifier: Modifier = Modifier) {
    Column(modifier) {
        crew.members.forEachIndexed { index, member ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(TintedPage.divider))
            MemberRow(member, crew, outing.answers[member.id])
        }
    }
}

@Composable
private fun MemberRow(member: CrewMember, crew: Crew, answer: OutingAnswer?) {
    val name = if (member.id == crew.selfId) stringResource(R.string.member_self, member.name) else member.name
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { }
            .heightIn(min = 64.dp)
            .padding(vertical = 8.dp)
    ) {
        MemberFaces(listOf(member), crew, ring = Color.Transparent, size = 46.dp)
        Column(Modifier.weight(1f)) {
            Text(name, color = TintedPage.text, style = BeefText.label)
            Text(stringResource(answer.stateText), color = TintedPage.text)
        }
    }
}
