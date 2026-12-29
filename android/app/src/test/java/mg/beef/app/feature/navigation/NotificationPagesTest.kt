package mg.beef.app.feature.navigation

import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.notification.domain.NotificationTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationPagesTest {
    private val writing = RecordMealKey("p1", isChosen = true)

    private fun opened(target: NotificationTarget?, vararg pages: NavKey): List<NavKey> =
        mutableListOf(NoPageKey, *pages).apply { openTarget(target) }

    @Test
    fun `l'appui ouvre la bonne page, au-dessus d'une saisie en cours`() {
        val meal = NotificationTarget.Meal("m1")
        assertEquals(listOf(NoPageKey, writing, MealKey("m1")), opened(meal, writing))
        assertEquals(listOf(NoPageKey, MealKey("m2"), MealKey("m1")), opened(meal, MealKey("m2")))
        assertEquals(listOf(NoPageKey, OutingKey("s1")), opened(NotificationTarget.Outing("s1")))
        assertEquals(listOf(NoPageKey, CrewKey), opened(NotificationTarget.Crew))
    }

    @Test
    fun `une page déjà ouverte revient dessus, sans doublon ni saisie perdue`() {
        val rating = MealKey("m1", startsWithRating = true)
        val meal = NotificationTarget.Meal("m1")
        assertEquals(listOf(NoPageKey, rating), opened(meal, rating))
        assertEquals(listOf(NoPageKey, writing, rating), opened(meal, rating, writing))
    }

    @Test
    fun `sans rien à ouvrir, la liste dit ce qui s'est passé`() {
        assertEquals(listOf(NoPageKey, NotificationsKey), opened(null))
    }
}
