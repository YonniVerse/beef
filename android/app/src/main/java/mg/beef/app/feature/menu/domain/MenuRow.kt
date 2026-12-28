package mg.beef.app.feature.menu.domain

import mg.beef.app.core.domain.toSearchText

/** Ligne d'une carte affichée. */
sealed interface MenuRow {
    val key: String

    /**
     * [name] manque pour les plats sans section. [progress] manque pour une section qui ne fait pas avancer la carte ;
     * elle seule se replie.
     */
    data class Section(
        val name: String?,
        val dishCount: Int,
        val isFoldable: Boolean,
        val isOpen: Boolean,
        val progress: SectionProgress? = null
    ) : MenuRow {
        override val key = "section ${name.orEmpty()}"
    }

    data class Item(val dish: Dish) : MenuRow {
        override val key = dish.id
    }
}

/** Plats goûtés de toute la section, même quand une recherche n'en montre qu'une partie. */
data class SectionProgress(val tastedCount: Int, val countedCount: Int)

private fun List<Dish>.progressOf(section: String?): SectionProgress {
    val counted = filter { it.section == section && it.isCounted }
    return SectionProgress(counted.count { it.isTasted }, counted.size)
}

/**
 * Carte prête à défiler, une ligne par élément. Les sections gardent l'ordre de la carte imprimée ; ce qui compte passe
 * devant, avec ce qui reste à goûter en premier. Les autres sont repliées, sauf si une recherche y trouve un plat.
 */
fun List<Dish>.toMenuRows(search: String = "", openSections: Set<String> = emptySet()): List<MenuRow> {
    val query = search.toSearchText()
    val found = if (query.isEmpty()) this else filter { it.matches(query) }
    val sections = found.groupBy { it.section }.entries
    val (counted, others) = sections.partition { (_, dishes) -> dishes.any { it.isCounted } }
    return buildList {
        counted.forEach { (name, dishes) ->
            add(MenuRow.Section(name, dishes.size, isFoldable = false, isOpen = true, progressOf(name)))
            dishes.sortedBy { it.isTasted || !it.isCounted }.forEach { add(MenuRow.Item(it)) }
        }
        others.forEach { (name, dishes) ->
            val isOpen = query.isNotEmpty() || name.orEmpty() in openSections
            add(MenuRow.Section(name, dishes.size, isFoldable = query.isEmpty(), isOpen))
            if (isOpen) dishes.forEach { add(MenuRow.Item(it)) }
        }
    }
}
