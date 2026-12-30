package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

/**
 * Propose des lieux et des plats selon les goûts, sur le téléphone et sans réseau. Mêmes données, même réponse.
 * À construire et à appeler hors du fil de l'interface : les cartes de toute la ville sont relues.
 */
class TasteEngine(private val memory: TasteMemory, private val now: Long) {
    private val judge = DishJudge(memory, now)

    /**
     * À envie égale, l'ordre reçu est gardé. [onPlace] est appelé avant chaque lieu : y lever une exception arrête un
     * calcul devenu inutile.
     */
    fun suggestPlaces(places: List<Place>, request: PlaceRequest, onPlace: () -> Unit = { }): PlaceSuggestions {
        val asked = request.copy(personIds = request.personIds.distinct())
        if (asked.personIds.isEmpty()) return PlaceSuggestions()
        val people = asked.personIds.map { judge.knowPerson(it) }
        val planner = PlacePlanner(MealPlanner(judge, people, asked), asked, PlaceScore(asked, memory, now))
        val skippedIds = memory.skips.filter { now < it.hiddenUntil }.map { it.placeId }.toSet()
        val (fitting, toCheck) = places
            .filter { !it.isClosed && !it.isHidden && (asked.hasBars || it.type != PlaceType.BAR) }
            .filter { it.id !in skippedIds }
            .mapNotNull {
                onPlace()
                planner.suggest(it)
            }
            .sortedByDescending { it.score }
            .partition { asked.budget == null || it.total.isExact }
        return PlaceSuggestions(fitting, toCheck, people.filter { it.isLittleKnown }.map { it.id })
    }

    /**
     * « Pour toi » avec une personne, ou les plats qui conviennent à tous avec plusieurs. Seulement ce qui compte dans
     * la carte, sans les plats que l'une d'elles ne mange jamais. À envie égale, l'ordre de la carte est gardé.
     */
    fun rankDishes(dishes: List<Dish>, personIds: List<String>): List<DishSuggestion> {
        val people = personIds.distinct().map { judge.knowPerson(it) }
        if (people.isEmpty()) return emptyList()
        return dishes.filter { it.isOffered }.mapNotNull { suggestDish(ReadDish(it), people) }
            .sortedByDescending { it.score }
    }

    private fun suggestDish(read: ReadDish, people: List<PersonTaste>): DishSuggestion? {
        val appeals = people.map { it to (judge.judge(read, it) ?: return null) }
        return DishSuggestion(
            dish = read.dish,
            score = appeals.map { (_, appeal) -> appeal.liking }.toGroupLiking(),
            newForIds = appeals.filter { (_, appeal) -> appeal.isNew }.map { (person, _) -> person.id },
            doubtIds = appeals.filter { (_, appeal) -> appeal.hasDoubt }.map { (person, _) -> person.id },
            reason = people.map { ExplainedDish(it, read.makeup.families) }.findLovedFamily()
        )
    }
}
