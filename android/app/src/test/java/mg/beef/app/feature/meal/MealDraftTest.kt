package mg.beef.app.feature.meal

import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealExtras
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealProblem
import mg.beef.app.feature.meal.domain.ProofType
import mg.beef.app.feature.meal.domain.isAtPlace
import mg.beef.app.feature.meal.domain.toggle
import mg.beef.app.feature.meal.domain.toggleCompanion
import mg.beef.app.feature.meal.domain.withSize
import mg.beef.app.feature.place.domain.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 1_000L

class MealDraftTest {
    private val empty = MealDraft("m1", authorId = "ana", eatenAt = NOW, placeId = "p1")

    /** Ana et Ben, sur place. Personne n'a encore choisi de plat. */
    private val complete = empty.togglePerson("ben")
        .copy(provenPlaceId = "p1")

    @Test
    fun `un repas s'ouvre sans aucun plat`() = assertNull(complete.findProblem(NOW))

    @Test
    fun `chaque oubli est signalé dans l'ordre de la saisie`() {
        val problems = listOf(
            complete.copy(placeId = null),
            complete.copy(eatenAt = NOW + 1),
            complete.togglePerson("ben"),
            complete.copy(provenPlaceId = null)
        ).map { it.findProblem(NOW) }

        assertEquals(MealProblem.entries, problems)
    }

    @Test
    fun `l'auteur du repas y est toujours`() = assertEquals(setOf("ana"), empty.togglePerson("ana").participantIds)

    @Test
    fun `retirer une personne retire ses plats, et seulement les siens`() {
        val shared = complete.withShare("ana", listOf(DishChoice("reine", "M")))
            .withShare("ben", listOf(DishChoice("reine", "L")))

        assertEquals(mapOf("ana" to listOf(DishChoice("reine", "M"))), shared.togglePerson("ben").shares)
    }

    @Test
    fun `retirer une personne la retire aussi des plats partagés`() {
        val shared = complete.togglePerson("chloé")
            .withShare("ana", listOf(DishChoice("reine", sharedWith = listOf("ben", "chloé"))))

        assertEquals(listOf("chloé"), shared.togglePerson("ben").shareOf("ana").single().sharedWith)
    }

    @Test
    fun `toucher un visage partage le plat, le toucher encore le rend`() {
        val chosen = listOf(DishChoice("reine"), DishChoice("royale"))

        val shared = chosen.toggleCompanion("reine", "ben")

        assertEquals(listOf(listOf("ben"), emptyList()), shared.map { it.sharedWith })
        assertEquals(chosen, shared.toggleCompanion("reine", "ben"))
    }

    @Test
    fun `chacun a sa taille du même plat, et un second appui le retire`() {
        val chosen = emptyList<DishChoice>().toggle(DishChoice("reine", "M")).withSize("reine", "L")

        assertEquals(listOf(DishChoice("reine", "L")), chosen)
        assertTrue(chosen.toggle(DishChoice("reine", "M")).isEmpty())
    }

    @Test
    fun `un membre parti depuis quitte le brouillon`() {
        assertEquals(setOf("ana"), complete.keepOnly(setOf("ana", "chloé")).participantIds)
        assertEquals(complete, complete.keepOnly(setOf("ana", "ben")))
    }

    @Test
    fun `changer de lieu oublie les plats et la position`() {
        val moved = complete.withShare("ana", listOf(DishChoice("reine"))).at("p2")

        assertTrue(moved.shares.isEmpty())
        assertFalse(moved.isPositionProven)
        assertEquals(complete, complete.at("p1"))
    }

    @Test
    fun `une livraison se prouve par une photo, jamais par la position`() {
        val delivery = complete.copy(mode = MealMode.DELIVERY)
        assertEquals(MealProblem.NO_PROOF, delivery.findProblem(NOW))
        assertEquals(ProofType.PHOTO, delivery.copy(photoIds = listOf("f1")).proof)
        assertEquals(ProofType.POSITION, complete.copy(mode = MealMode.TAKEAWAY, photoIds = listOf("f1")).proof)
    }

    @Test
    fun `chaque mode ne garde que ses détails`() {
        val extras = MealExtras(waitMinutes = 20, packagingFee = 1000, deliveryFee = 3000, spotId = "s1")
        assertEquals(MealExtras(), extras.allowedFor(MealMode.ON_SITE))
        assertEquals(extras.copy(deliveryFee = null), extras.allowedFor(MealMode.TAKEAWAY))
        assertEquals(extras, extras.allowedFor(MealMode.DELIVERY))
    }

    @Test
    fun `on est au lieu à 150 m près, plus l'erreur du téléphone, sans excès`() {
        val here = GeoPoint(49.0, 0.0)
        fun metersNorth(meters: Double) = GeoPoint(49.0, meters / 111_320.0)
        assertTrue(isAtPlace(metersNorth(140.0), accuracyMeters = 0, here))
        assertFalse(isAtPlace(metersNorth(200.0), accuracyMeters = 10, here))
        assertTrue(isAtPlace(metersNorth(200.0), accuracyMeters = 60, here))
        assertFalse(isAtPlace(metersNorth(900.0), accuracyMeters = 2000, here))
    }
}
