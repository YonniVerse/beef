package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.PlaceTones
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.initialOf
import mg.beef.app.feature.outing.domain.Calendar
import mg.beef.app.feature.outing.domain.CalendarDay
import mg.beef.app.feature.outing.domain.CalendarMeal
import mg.beef.app.feature.outing.domain.weeks
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.tone

private val TileShape = RoundedCornerShape(14.dp)
private val BadgeShape = RoundedCornerShape(7.dp)

@Composable
fun MonthGrid(
    month: YearMonth,
    calendar: Calendar,
    places: List<Place>,
    today: LocalDate,
    onOpen: (CalendarDay) -> Unit,
    modifier: Modifier = Modifier
) {
    val weeks = remember(month) { month.weeks() }
    Column(modifier) {
        // La date de chaque case dit déjà son jour.
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics { }) {
            weeks[1].filterNotNull().forEach { day ->
                Text(
                    text = day.shortWeekday(),
                    color = ColorPair.SECONDARY.foreground,
                    style = BeefText.attribution,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    val cell = Modifier.weight(1f).height(48.dp)
                    if (date == null) Spacer(cell) else DayCell(calendar.day(date), places, today, onOpen, cell)
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    places: List<Place>,
    today: LocalDate,
    onOpen: (CalendarDay) -> Unit,
    modifier: Modifier
) {
    val description = day.description(places, today)
    val canOpen = day.count > 0 || day.date >= today
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(TileShape)
            .clickable(enabled = canOpen, role = Role.Button) { onOpen(day) }
            .semantics { contentDescription = description }
    ) {
        Box(Modifier.size(44.dp).clip(TileShape).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            val meal = day.meals.lastOrNull()
            when {
                meal != null -> MealTile(meal, day.date.dayOfMonth, places)
                day.outings.isNotEmpty() -> PlainTile(day.date.dayOfMonth, ColorPair.SELECTED)
                day.date == today -> PlainTile(day.date.dayOfMonth, ColorPair.FIELD)
                else -> DayNumber(day.date, isPast = day.date < today)
            }
            if (day.date == today) {
                Box(Modifier.fillMaxSize().border(2.dp, ColorPair.BODY.foreground, TileShape))
            }
        }
        if (day.count > 1) MoreBadge(day.count - 1)
    }
}

@Composable
private fun DayNumber(date: LocalDate, isPast: Boolean) {
    val color = if (isPast) ColorPair.SECONDARY.foreground else ColorPair.BODY.foreground
    Text(date.dayOfMonth.toString(), color = color, style = BeefText.day)
}

@Composable
private fun PlainTile(number: Int, colors: ColorPair) {
    Box(Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
        Text(number.toString(), color = colors.foreground, style = BeefText.day, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BoxScope.MealTile(meal: CalendarMeal, number: Int, places: List<Place>) {
    // L'initiale se pose en haut de la case : au milieu, le numéro la cacherait.
    PhotoOrInitial(meal.thumbnailUrl, "", places.toneOf(meal.placeId), Modifier.fillMaxSize(), PhotoSize.THUMBNAIL)
    if (meal.thumbnailUrl == null) {
        Text(
            text = initialOf(meal.placeName),
            color = TintedPage.text,
            style = BeefText.badge,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp)
        )
    }
    Text(
        text = number.toString(),
        color = ColorPair.BODY.foreground,
        style = BeefText.badge,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 3.dp)
            .background(ColorPair.BODY.background, BadgeShape)
            .padding(horizontal = 6.dp)
    )
}

/** Ce que la case ne montre pas ce jour-là, et seulement ce jour-là. */
@Composable
private fun BoxScope.MoreBadge(count: Int) {
    Text(
        text = stringResource(R.string.calendar_more, count),
        color = ColorPair.SELECTED.foreground,
        style = BeefText.badge,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .border(1.dp, ColorPair.SELECTED.foreground, BadgeShape)
            .background(ColorPair.SELECTED.background, BadgeShape)
            .padding(horizontal = 4.dp)
            .clearAndSetSemantics { }
    )
}

fun List<Place>.toneOf(placeId: String?) = find { it.id == placeId }?.tone ?: PlaceTones.restaurant

@Composable
private fun CalendarDay.description(places: List<Place>, today: LocalDate): String {
    val parts = mutableListOf(date.dayTitle())
    if (date == today) parts += stringResource(R.string.calendar_today)
    meals.forEach { parts += stringResource(R.string.calendar_meal, it.placeName) }
    outings.forEach { parts += stringResource(R.string.calendar_outing, places.outingTitle(it.placeId)) }
    return parts.joinToString()
}
