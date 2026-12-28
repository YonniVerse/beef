package mg.beef.app.feature.menu.domain

import mg.beef.app.core.domain.toSearchText

enum class DishFormError { INVALID_NAME, SIZE_NAMES, INVALID_PRICE, ALREADY_KNOWN }

/** Taille telle qu'elle est tapée. */
data class TypedSize(val label: String = "", val price: String = "")

/** Saisie d'un plat, encore en texte. */
data class DishForm(
    val name: String = "",
    val category: DishCategory = DishCategory.MAIN,
    val sizes: List<TypedSize> = listOf(TypedSize()),
    val ingredients: String = "",
    val section: String = "",
    val tags: Set<DishTag> = emptySet(),
    val note: String = ""
) {
    /** [others] sont les autres plats du lieu : un nom n'y apparaît qu'une fois. */
    fun findError(others: List<Dish>): DishFormError? = when {
        name.tidy().length !in 1..MAX_NAME -> DishFormError.INVALID_NAME
        others.any { it.name.toSearchText() == name.tidy().toSearchText() } -> DishFormError.ALREADY_KNOWN
        sizes.any { it.price.isNotBlank() && parsePrice(it.price) == null } -> DishFormError.INVALID_PRICE
        !areSizesNamed() -> DishFormError.SIZE_NAMES
        else -> null
    }

    /** Dès deux tailles, chacune a un nom, différent des autres. */
    private fun areSizesNamed(): Boolean {
        val labels = sizes.map { it.label.tidy().toSearchText() }
        return sizes.size == 1 || (labels.none { it.isEmpty() } && labels.distinct().size == labels.size)
    }

    /** À n'appeler que sur une saisie sans erreur. [known] garde ce que le formulaire ne montre pas. */
    fun toDish(id: String, known: Dish? = null) = (known ?: Dish(id, name = "")).copy(
        name = name.tidy(),
        category = category,
        sizes = sizes.map { DishSize(it.label.tidy().ifEmpty { null }, parsePrice(it.price)) },
        ingredients = ingredients.tidy(),
        section = section.tidy().ifEmpty { null },
        tags = tags,
        note = note.tidy(),
        // En attendant la réponse du serveur, qui décide.
        isCounted = if (category == known?.category) known.isCounted else category !in UncountedByDefault
    )

    companion object {
        const val MAX_NAME = 80
        const val MAX_SECTION = 80
        const val MAX_SIZE_LABEL = 40
        const val MAX_NOTE = 160
        const val MAX_INGREDIENTS = 500
        const val MAX_SIZES = 10
        private val UncountedByDefault = setOf(DishCategory.DRINK, DishCategory.OTHER)

        fun of(dish: Dish) = DishForm(
            name = dish.name,
            category = dish.category,
            sizes = dish.sizes.map { TypedSize(it.label.orEmpty(), it.price?.toString().orEmpty()) },
            ingredients = dish.ingredients,
            section = dish.section.orEmpty(),
            tags = dish.tags,
            note = dish.note
        )
    }
}

private const val MAX_PRICE = 100_000_000L

/** Rend `null` si le serveur n'accepterait pas ce montant en ariary. Les espaces entre les milliers sont permis. */
fun parsePrice(typed: String): Long? =
    typed.filterNot(Char::isWhitespace).takeIf { it.all(Char::isDigit) }?.toLongOrNull()?.takeIf { it <= MAX_PRICE }

private fun String.tidy() = trim().replace(Regex("\\s+"), " ")
