package mg.beef.app.core.ui

import android.app.Application
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "w393dp-h786dp")
class MomentFieldsTest {
    @get:Rule
    val screen = ScreenRule()

    @Test
    fun `le jour du DatePicker reste le meme a Madagascar et dans un fuseau negatif`() {
        val date = LocalDate.of(2026, 12, 29)
        val millis = pickerMillisFor(date)

        assertEquals(date, localDateFromPickerMillis(millis))
        assertEquals(date, Instant.ofEpochMilli(millis).atZone(ZoneOffset.ofHours(3)).toLocalDate())
        assertEquals(date.minusDays(1), Instant.ofEpochMilli(millis).atZone(ZoneOffset.ofHours(-8)).toLocalDate())
        assertEquals(date, localDateFromPickerMillis(millis))
    }

    @Test
    fun `les bornes refusent un futur pour un repas et un passe pour une sortie`() {
        val today = LocalDate.now()

        assertFalse(DateBounds(null, today).isSelectableDate(pickerMillisFor(today.plusDays(1))))
        assertFalse(DateBounds(today, null).isSelectableDate(pickerMillisFor(today.minusDays(1))))
    }

    @Test
    fun `choisir valide le jour et annuler ne change rien`() {
        val initial = LocalDateTime.now().withSecond(0).withNano(0)
        val changes = mutableListOf<LocalDateTime>()
        screen.show {
            MomentFields(
                moment = initial,
                dayLabel = "Jour",
                timeLabel = "Heure",
                maxDate = LocalDate.now()
            ) { changes += it }
        }

        screen.tap("Jour")
        assertTrue(screen.isShown("Choisir"))
        screen.tap("Choisir")
        assertEquals(1, changes.size)

        screen.tap("Jour")
        screen.tap("Annuler")
        assertEquals(1, changes.size)
        assertTrue(screen.isShown("Heure"))
    }
}
