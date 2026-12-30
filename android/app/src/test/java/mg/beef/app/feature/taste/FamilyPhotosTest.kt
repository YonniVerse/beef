package mg.beef.app.feature.taste

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.album.mealPhotos
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.findFamilyPhotos
import org.junit.Assert.assertEquals
import org.junit.Test

class FamilyPhotosTest {
    private val cheesy = pizza("3 Formaggi", ingredients = "Tomate, mozzarella")
    private val plain = pizza("Marinara")
    private val rice = dish("Riz cantonais", ingredients = "Riz")
    private val drink = Dish("jus", "Jus", DishCategory.DRINK, isCounted = false)

    private fun mealAt(id: String, day: Int, guests: Set<String> = setOf(ANA)): MealPhotos =
        mealPhotos(id, "Su e Giù", momentOf(day), "photo $id").copy(placeId = "p1", guestIds = guests)

    private fun momentOf(day: Int): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(day * DAY), ZoneOffset.UTC)

    private fun Dish.eatenOn(day: Int, personId: String = ANA) =
        eatenBy(personId, taste = null).copy(placeId = "p1", eatenAt = day * DAY)

    @Test
    fun `une famille prend la photo d'un repas où tous les plats en contiennent`() {
        val eaten = listOf(cheesy.eatenOn(1), plain.eatenOn(1, BEN), drink.eatenOn(1))

        val photos = findFamilyPhotos(eaten, listOf(mealAt("m1", 1, setOf(ANA, BEN))), ZoneOffset.UTC)

        assertEquals("Le fromage n'est que dans un plat sur deux", setOf(TasteFamily.PIZZA), photos.keys)
        assertEquals("https://x/photo m1/petite", photos[TasteFamily.PIZZA])
    }

    @Test
    fun `sans savoir ce que tout le monde a mangé, pas de photo`() {
        val meal = mealAt("m1", 1, setOf(ANA, BEN))

        assertEquals(
            emptyMap<TasteFamily, String>(),
            findFamilyPhotos(listOf(plain.eatenOn(1)), listOf(meal), ZoneOffset.UTC)
        )
        assertEquals(emptyMap<TasteFamily, String>(), findFamilyPhotos(emptyList(), listOf(meal), ZoneOffset.UTC))
        val drinkOnly = listOf(drink.eatenOn(1))
        assertEquals(
            emptyMap<TasteFamily, String>(),
            findFamilyPhotos(drinkOnly, listOf(mealAt("m1", 1)), ZoneOffset.UTC)
        )
    }

    @Test
    fun `le repas le plus récent passe devant, et un repas sans photo est ignoré`() {
        val eaten = listOf(plain.eatenOn(1), plain.eatenOn(2), rice.eatenOn(3))
        val meals = listOf(mealAt("m3", 3).copy(photos = emptyList()), mealAt("m2", 2), mealAt("m1", 1))

        val photos = findFamilyPhotos(eaten, meals, ZoneOffset.UTC)

        assertEquals(mapOf(TasteFamily.PIZZA to "https://x/photo m2/petite"), photos)
    }
}
