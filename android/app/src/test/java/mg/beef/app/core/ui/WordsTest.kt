package mg.beef.app.core.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** « Carte » désigne les plats d'un lieu, « plan » la ville, et « noter » ne sert que pour les notes. */
class WordsTest {
    private val texts = Regex("""<string name="(\w+)">(.*?)</string>""")
        .findAll(File("src/main/res/values/strings.xml").readText())
        .associate { it.groupValues[1] to it.groupValues[2].replace("\\'", "'") }

    /** Textes où « noter » parle bien d'une note donnée à un plat ou à un repas. */
    private val aboutRatings = setOf(
        "crew_reason", "rating_open", "rating_reason", "rating_missing", "rating_correct", "status_to_fill",
        "status_to_fill_late", "status_to_rate", "score_missing", "reveal_not_rated", "refusal_already_rated",
        "notifications_empty", "topic_meals_to_rate", "alerts_offer_reason"
    )

    @Test
    fun `les mots choisis sont en place`() {
        val expected = mapOf(
            "sign_in_promise" to "Note tes restos avec tes potes.",
            "tab_map" to "Plan",
            "rate_meal_action" to "Ajouter un repas",
            "record_meal_here" to "Ajouter un repas ici",
            "add_place_action" to "Ajouter ce lieu",
            "dish_add_action" to "Ajouter ce plat",
            "menu_missing" to "Pas encore de carte",
            "criterion_price" to "Rapport qualité-prix"
        )

        assertEquals(expected, expected.mapValues { texts[it.key] })
    }

    @Test
    fun `noter ne sert que pour les notes`() {
        val rating = Regex("""\b(not(er|ez|é|és|e-les|e ce))\b""", RegexOption.IGNORE_CASE)

        assertEquals(emptySet<String>(), texts.filterValues(rating::containsMatchIn).keys - aboutRatings)
    }

    @Test
    fun `un lieu se trouve sur le plan, pas sur la carte`() {
        val placeOnMenu = Regex("""lieu [^.]*(sur|à) la carte|Retiré de la carte""")

        assertEquals(emptySet<String>(), texts.filterValues(placeOnMenu::containsMatchIn).keys)
    }
}
