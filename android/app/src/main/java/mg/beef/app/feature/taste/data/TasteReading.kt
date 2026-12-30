package mg.beef.app.feature.taste.data

import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.MyTastesPayload
import mg.beef.app.core.data.api.NewRatingPayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MenuItemProgress
import mg.beef.app.core.data.database.TasteAnswerEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.menu.data.toDish
import mg.beef.app.feature.taste.domain.EatenDish
import mg.beef.app.feature.taste.domain.SkippedPlace
import mg.beef.app.feature.taste.domain.TasteAnswer
import mg.beef.app.feature.taste.domain.TasteFamily
import mg.beef.app.feature.taste.domain.TasteMemory

/** À appeler dans une transaction : ce qui quitte la file doit se retrouver dans les tables au même moment. */
internal suspend fun BeefDatabase.readTasteMemory(): TasteMemory {
    val selfId = syncState().current()?.userId
    return TasteMemory(
        answers = readAnswers(selfId),
        eaten = readEatenDishes(selfId),
        skips = skippedPlaces.all().map { SkippedPlace(it.placeId, it.skippedAt, it.hiddenUntil) }
    )
}

/** Mes réponses en attente remplacent toutes celles que le serveur connaît de moi. */
private suspend fun BeefDatabase.readAnswers(selfId: String?): Map<String, Map<TasteFamily, TasteAnswer>> {
    val received = tastes.answers()
    val waiting = pending.ofKinds(listOf(EntryKind.SET_TASTES)).lastOrNull()
    val rows = if (waiting == null || selfId == null) {
        received
    } else {
        val mine = BeefJson.decodeFromString<MyTastesPayload>(waiting.body).answers.map { it.toRow(selfId) }
        received.filter { it.userId != selfId } + mine
    }
    return rows.groupBy {
        it.userId
    }.mapValues { (_, given) -> given.toKnownAnswers() }.filterValues { it.isNotEmpty() }
}

/** Une famille ou une réponse que cette version ne connaît pas est ignorée. */
private fun List<TasteAnswerEntity>.toKnownAnswers(): Map<TasteFamily, TasteAnswer> = mapNotNull { row ->
    val family = TasteFamily.entries.find { it.code == row.family }
    val answer = TasteAnswer.entries.find { it.code == row.answer }
    if (family == null || answer == null) null else family to answer
}.toMap()

private suspend fun BeefDatabase.readEatenDishes(selfId: String?): List<EatenDish> {
    // Sans la moyenne du plat : elle compterait ma note encore secrète.
    val dishes = tastes.tastedItems().associate {
        it.id to
            MenuItemProgress(it, isTasted = true, average = null).toDish()
    }
    val waitingNotes = readWaitingNotes()
    return tastes.eatenDishes().mapNotNull { row ->
        // Un plat peut arriver une page après son repas.
        val dish = dishes[row.dishId] ?: return@mapNotNull null
        val waitingNote = waitingNotes[row.mealId to row.dishId].takeIf { row.personId == selfId }
        EatenDish(row.personId, dish, row.placeId, row.eatenAt, waitingNote ?: row.taste, row.isRevealed)
    }
}

/** Mes notes pas encore parties, par repas et par plat. */
private suspend fun BeefDatabase.readWaitingNotes(): Map<Pair<String?, String>, Int> =
    pending.ofKinds(listOf(EntryKind.RATE_MEAL)).flatMap { entry ->
        BeefJson.decodeFromString<NewRatingPayload>(entry.body).tastes.mapNotNull { taste ->
            taste.score?.let { (entry.parentId to taste.menuItemId) to it }
        }
    }.toMap()
