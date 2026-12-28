package mg.beef.app.feature.place

import mg.beef.app.feature.place.domain.MealExtrasRecord
import mg.beef.app.feature.place.domain.Usual
import mg.beef.app.feature.place.domain.toUsual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsualExtrasTest {
    @Test
    fun `une attente exceptionnelle ne change pas l'habitude`() {
        val usual = listOf(20, 180, 25).map { MealExtrasRecord(it, null, null) }.toUsual()
        assertEquals(Usual(25, 3), usual.wait)
        assertNull(usual.packaging)
    }

    @Test
    fun `chaque ligne ne compte que les repas renseignés, et zéro en est un`() {
        val usual = listOf(
            MealExtrasRecord(null, 0, 3000),
            MealExtrasRecord(10, 1000, null),
            MealExtrasRecord(15, null, null)
        ).toUsual()
        assertEquals(Usual(13, 2), usual.wait)
        assertEquals(Usual(500, 2), usual.packaging)
        assertEquals(Usual(3000, 1), usual.delivery)
    }

    @Test
    fun `sans information, rien ne s'affiche`() {
        assertTrue(listOf(MealExtrasRecord(null, null, null)).toUsual().isEmpty)
    }
}
