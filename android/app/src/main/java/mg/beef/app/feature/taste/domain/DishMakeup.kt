package mg.beef.app.feature.taste.domain

import mg.beef.app.core.domain.toSearchText
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishTag

private val NotLetters = Regex("[^a-z0-9]+")

/** « sans fromage » ne doit pas classer le plat dans les fromages. */
private val Without = Regex("\\bsans [a-z]+")

/** Une section comme « Kebab, tacos et burgers » en réunit plusieurs : elle ne dit rien d'un plat précis. */
private val SeveralThings = Regex("[,/&]| et | ou ")

private val MeatAndSea =
    setOf(TasteFamily.PORK, TasteFamily.BEEF, TasteFamily.CHICKEN, TasteFamily.FISH, TasteFamily.SEAFOOD)

/** Le nom ou la catégorie suffit à les voir. Les autres peuvent se cacher dans un plat mal décrit. */
private val PlainToSee = setOf(TasteFamily.PIZZA, TasteFamily.BURGER, TasteFamily.NOODLES, TasteFamily.SWEET)

/** Ce que la carte dit d'un plat. [families] est certain, le reste passe par [mayHide]. */
class DishMakeup internal constructor(
    val families: Set<TasteFamily>,
    private val doubtful: Set<TasteFamily>,
    private val excluded: Set<TasteFamily>,
    private val isDescribed: Boolean
) {
    /** Le plat contient peut-être [family], sans que la carte permette de le savoir. */
    fun mayHide(family: TasteFamily): Boolean = family !in families && family !in excluded &&
        (family in doubtful || (!isDescribed && family !in PlainToSee))
}

/** Les étiquettes de la carte l'emportent sur les mots : un chorizo « sans porc » existe. */
fun Dish.readMakeup(): DishMakeup {
    val words = "$name $ingredients".toWords()
    val excluded = tags.flatMap { it.excludedFamilies }.toSet()
    return DishMakeup(
        families = SureWords.familiesOf(words) + sectionFamilies() + category.families - excluded,
        doubtful = DoubtfulWords.familiesOf(words),
        excluded = excluded,
        isDescribed = ingredients.isNotBlank()
    )
}

/** La pizza se lit dans la catégorie : la section « Panini pan pizza » n'en contient pas. */
private fun Dish.sectionFamilies(): Set<TasteFamily> {
    val title = section?.toSearchText()?.takeIf { SeveralThings !in it } ?: return emptySet()
    return SureWords.familiesOf(title.toWords()) - TasteFamily.PIZZA
}

private fun String.toWords(): List<String> {
    val text = JoinedWords.entries.fold(toSearchText()) { text, (words, joined) -> text.replace(words, joined) }
    return text.replace(Without, " ").split(NotLetters)
}

private fun Map<String, Set<TasteFamily>>.familiesOf(words: List<String>): Set<TasteFamily> =
    words.flatMapTo(mutableSetOf()) { this[it].orEmpty() }

private val DishTag.excludedFamilies: Set<TasteFamily>
    get() = when (this) {
        DishTag.NO_PORK -> setOf(TasteFamily.PORK)
        DishTag.VEGETARIAN -> MeatAndSea
    }

private val DishCategory.families: Set<TasteFamily>
    get() = when (this) {
        DishCategory.PIZZA -> setOf(TasteFamily.PIZZA)
        DishCategory.DESSERT -> setOf(TasteFamily.SWEET)
        else -> emptySet()
    }
