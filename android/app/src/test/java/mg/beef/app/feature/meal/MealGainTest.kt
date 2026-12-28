package mg.beef.app.feature.meal

import android.app.Application
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.mealJson
import mg.beef.app.core.data.personJson
import mg.beef.app.feature.meal.domain.MealGain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Ce qu'un repas ajoute à l'avancée de son lieu. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class MealGainTest {
    @get:Rule
    val rule = ServerRule()
    private val phone by lazy { MealPhone(rule) }

    private fun meal(id: String, vararg dishIds: String, day: String = "12") = mealJson(
        id,
        people = listOf(personJson(USER_ID, "Ana", dishIds = dishIds.toList()), personJson("u2", "Ben"))
    ).replace("2026-12-12T19", "2026-12-${day}T19")

    @Test
    fun `seuls les plats jamais goûtés avant ce repas comptent`() {
        phone.start(meal("avant", "d1", day = "10"), meal("m1", "d1", "d2"))

        assertEquals(MealGain(newCount = 1, tastedCount = 2, countedCount = 2), phone.meal().gain)
        assertEquals(MealGain(newCount = 1, tastedCount = 2, countedCount = 2), phone.meal("avant").gain)
    }

    @Test
    fun `un repas plus récent n'enlève rien à celui-ci`() {
        phone.start(meal("m1", "d1", "d2"), meal("apres", "d1", "d2", day = "14"))

        assertEquals(2, phone.meal().gain?.newCount)
        assertEquals(0, phone.meal("apres").gain?.newCount)
    }

    @Test
    fun `les boissons ne comptent pas`() {
        phone.start()
        phone.answerPage(
            "menuItems" to listOf(dishJson("d1"), dishJson("d2"), dishJson("eau", isCounted = false)),
            "meals" to listOf(meal("m1", "d1", "eau"))
        )
        phone.sync()

        assertEquals(MealGain(newCount = 1, tastedCount = 1, countedCount = 2), phone.meal().gain)
    }

    @Test
    fun `un plat que le téléphone ne connaît pas empêche de compter`() {
        phone.start(meal("m1", "d1", "inconnu"))

        assertNull(phone.meal().gain)
    }

    @Test
    fun `sans plat choisi, il n'y a rien à dire`() {
        val nobody = listOf(personJson(USER_ID, "Ana", null, emptyList()), personJson("u2", "Ben", null, emptyList()))
        phone.start(mealJson("m1", people = nobody, isRated = false))

        assertNull(phone.meal().gain)
    }

    @Test
    fun `la barre sépare ce qui était goûté de ce qui vient de l'être`() {
        val gain = MealGain(newCount = 3, tastedCount = 43, countedCount = 112)

        assertEquals(43f / 112, gain.share, 0.001f)
        assertEquals(3f / 112, gain.newShare, 0.001f)
    }
}
