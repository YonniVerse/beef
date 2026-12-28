package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.outing.domain.Calendar
import mg.beef.app.feature.outing.domain.CalendarDay
import mg.beef.app.feature.place.domain.Place

/** Dix ans avant et après : un repas ou une sortie plus loin n'existe pas. */
private const val MONTHS_EACH_WAY = 120

class CalendarActions(
    val onOpenMeal: (String) -> Unit,
    val onOpenOuting: (String) -> Unit,
    val onPlan: (LocalDate) -> Unit
)

/** Un mois par geste. [today] vient d'en haut : la grille ne lit pas l'horloge. */
@Composable
fun CalendarScreen(
    calendar: Calendar,
    places: List<Place>,
    today: LocalDate,
    actions: CalendarActions,
    modifier: Modifier = Modifier
) {
    // Gardé avec la page : passer minuit un 31 ne décale pas le mois affiché.
    val origin = rememberSaveable { YearMonth.from(today) }
    val pager = rememberPagerState(MONTHS_EACH_WAY) { 2 * MONTHS_EACH_WAY + 1 }
    val monthAt = { page: Int -> origin.plusMonths((page - MONTHS_EACH_WAY).toLong()) }
    // Un jour à plusieurs repas ne peut pas en ouvrir un au hasard : il se détaille sous la grille.
    var detailed by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val open = { day: CalendarDay ->
        when {
            day.count > 1 -> detailed = day.date
            day.meals.isNotEmpty() -> actions.onOpenMeal(day.meals.single().id)
            day.outings.isNotEmpty() -> actions.onOpenOuting(day.outings.single().id)
            else -> actions.onPlan(day.date)
        }
    }
    Column(modifier) {
        MonthHeader(pager, monthAt)
        HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
            val month = monthAt(page)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                MonthGrid(month, calendar, places, today, open, Modifier.padding(horizontal = 12.dp))
                val shownDay = detailed?.takeIf { YearMonth.from(it) == month }?.let(calendar::day)
                MonthDetails(
                    summary = remember(calendar, month, today, shownDay) {
                        MonthSummary.of(calendar, month, today, shownDay)
                    },
                    places = places,
                    actions = actions,
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun MonthHeader(pager: PagerState, monthAt: (Int) -> YearMonth) {
    val scope = rememberCoroutineScope()
    val page = pager.targetPage
    val goTo = { target: Int ->
        scope.launch {
            if (BeefMotion.isAllowed()) {
                pager.animateScrollToPage(target, animationSpec = BeefMotion.surface())
            } else {
                pager.scrollToPage(target)
            }
        }
        Unit
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp, top = 4.dp)
    ) {
        Text(
            text = monthAt(page).title(),
            style = BeefText.sheetTitle,
            modifier = Modifier.weight(1f).semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            }
        )
        if (page > 0) MonthButton(monthAt(page - 1)) { goTo(page - 1) }
        if (page < pager.pageCount - 1) MonthButton(monthAt(page + 1)) { goTo(page + 1) }
    }
}

@Composable
private fun MonthButton(month: YearMonth, onClick: () -> Unit) {
    val name = month.title()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name }
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .padding(horizontal = 6.dp)
    ) {
        Text(month.shortTitle(), color = ColorPair.SECONDARY.foreground, style = BeefText.label)
    }
}
