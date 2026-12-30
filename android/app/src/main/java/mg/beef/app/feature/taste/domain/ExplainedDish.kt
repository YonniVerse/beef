package mg.beef.app.feature.taste.domain

/** Un plat retenu pour une personne, avec ce qu'il faut pour l'expliquer. */
internal class ExplainedDish(val person: PersonTaste, val families: Set<TasteFamily>)

/** La famille aimée par le plus de monde ; à égalité, l'ordre de [TasteFamily]. */
internal fun List<ExplainedDish>.findLovedFamily(): SuggestionReason.LovedFamily? = TasteFamily.entries
    .map { family ->
        val fans = filter { family in it.families && family in it.person.lovedFamilies }
        SuggestionReason.LovedFamily(family, fans.map { it.person.id }.distinct())
    }
    .filter { it.personIds.isNotEmpty() }
    .maxByOrNull { it.personIds.size }
