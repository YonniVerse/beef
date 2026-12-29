package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.feature.meal.ui.dayInSentence
import mg.beef.app.feature.outing.domain.Calendar
import mg.beef.app.feature.outing.domain.CalendarDay
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.place.domain.Place

/** Sous la grille : le jour touché s'il est chargé, sinon les sorties à venir du mois, sinon son dernier repas. */
data class MonthSummary(
    val month: YearMonth,
    val meals: List<CalendarMeal>,
    val outings: List<PlannedOuting>,
    val lastMeal: CalendarMeal?,
    val dayToPlan: LocalDate?
) {
    val isEmpty: Boolean get() = meals.isEmpty() && outings.isEmpty()

    companion object {
        fun of(calendar: Calendar, month: YearMonth, today: LocalDate, shownDay: CalendarDay?): MonthSummary {
            val outings = shownDay?.outings ?: calendar.comingOutings(month, today)
            val meals = shownDay?.meals ?: listOfNotNull(calendar.lastMealIn(month).takeIf { outings.isEmpty() })
            return MonthSummary(month, meals, outings, calendar.lastMeal, calendar.dayToPlan(month, today))
        }
    }
}

@Composable
fun MonthDetails(summary: MonthSummary, places: List<Place>, actions: CalendarActions, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        summary.meals.forEach { meal ->
            SummaryRow(
                picture = { MealPicture(meal, places, it) },
                title = meal.placeName,
                detail = meal.eatenAt.momentText(),
                onOpen = { actions.onOpenMeal(meal.id) }
            )
        }
        summary.outings.forEach { outing ->
            SummaryRow(
                picture = { OutingPicture(outing, places, it) },
                title = places.outingTitle(outing.placeId),
                detail = outing.plannedAt.momentText(),
                onOpen = { actions.onOpenOuting(outing.id) }
            )
        }
        if (summary.isEmpty) Text(summary.emptyText(), Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
        summary.dayToPlan?.let { day ->
            val text = if (summary.isEmpty) {
                stringResource(R.string.calendar_plan_date, day.weekdayAndNumber())
            } else {
                stringResource(R.string.calendar_plan_other)
            }
            BeefButton(text, { actions.onPlan(day) }, style = ButtonStyle.QUIET, icon = R.drawable.ic_calendar)
        }
    }
}

@Composable
private fun MonthSummary.emptyText(): String {
    val empty = stringResource(R.string.calendar_empty_month, month.inSentence())
    val last = lastMeal?.let { stringResource(R.string.calendar_last_meal, it.eatenAt.dayInSentence()) }
    return listOfNotNull(empty, last).joinToString(" ")
}

@Composable
private fun SummaryRow(picture: @Composable (Modifier) -> Unit, title: String, detail: String, onOpen: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 60.dp)
            .padding(4.dp)
    ) {
        picture(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)))
        Column(Modifier.weight(1f)) {
            Text(title, style = BeefText.label)
            Text(detail, color = ColorPair.SECONDARY.foreground)
        }
    }
}

@Composable
private fun MealPicture(meal: CalendarMeal, places: List<Place>, modifier: Modifier) = PhotoOrInitial(
    path = meal.thumbnailUrl,
    name = meal.placeName,
    tone = places.toneOf(meal.placeId),
    modifier = modifier,
    size = PhotoSize.THUMBNAIL,
    initialStyle = BeefText.cardTitle
)

@Composable
private fun OutingPicture(outing: PlannedOuting, places: List<Place>, modifier: Modifier) {
    PhotoOrInitial(
        path = places.find { it.id == outing.placeId }?.photo,
        name = places.outingTitle(outing.placeId),
        tone = places.toneOf(outing.placeId),
        modifier = modifier,
        size = PhotoSize.THUMBNAIL,
        initialStyle = BeefText.cardTitle
    )
}
