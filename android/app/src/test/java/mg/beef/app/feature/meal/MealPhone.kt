package mg.beef.app.feature.meal

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.PageJson
import mg.beef.app.core.data.ServerRule
import mg.beef.app.core.data.USER_ID
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.SyncStateEntity
import mg.beef.app.core.data.dishJson
import mg.beef.app.core.data.placeJson
import mg.beef.app.feature.meal.data.RoomMealDraftRepository
import mg.beef.app.feature.meal.data.RoomMealEditRepository
import mg.beef.app.feature.meal.data.RoomMealRepository
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.DishChoice
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealRating
import mockwebserver3.RecordedRequest

/** Le téléphone d'Ana, qui connaît le lieu `p1` et les plats `d1` et `d2`. */
class MealPhone(private val rule: ServerRule) {
    var now = 0L
    val drafts = RoomMealDraftRepository(rule.database, rule.photos, rule.scheduler) { now }
    val meals = RoomMealRepository(rule.database, rule.entryApi.meals, rule.photos, rule.scheduler)
    val edits = RoomMealEditRepository(rule.database, rule.scheduler)
    val draft = MealDraft("m1", USER_ID, eatenAt = 1_000_000, placeId = "p1", provenPlaceId = "p1").togglePerson("u2")
    private val synchronizer = rule.synchronizer { 0 }

    fun start(vararg receivedMeals: String) {
        runBlocking {
            rule.database.syncState().save(SyncStateEntity(USER_ID))
            rule.tokens.save("jeton")
        }
        answerPage(
            "places" to listOf(placeJson("p1")),
            "menuItems" to listOf(dishJson("d1"), dishJson("d2")),
            "meals" to receivedMeals.toList()
        )
        sync()
        requests()
    }

    fun answerPage(vararg lists: Pair<String, List<String>>) = answer(PageJson("k", lists = lists.toMap()))

    fun answer(page: PageJson) = rule.answer(200, page.toString())

    fun answerMeal(json: String, code: Int = 200) = rule.answer(code, """{"data":$json}""")

    fun refuse(code: Int, reason: String) = rule.answer(code, """{"code":"$reason","message":""}""")

    fun sync() = runBlocking { synchronizer.run() }

    fun requests(): List<RecordedRequest> = generateSequence { rule.server.takeRequest(0, TimeUnit.SECONDS) }.toList()

    fun find(id: String): Meal? = runBlocking { meals.observe(id).first() }

    fun meal(id: String = "m1"): Meal = checkNotNull(find(id))

    fun fill(
        vararg dishIds: String,
        personId: String = USER_ID,
        mealId: String = "m1",
        sharedWith: List<String> = emptyList()
    ) = runBlocking { edits.fillShare(mealId, personId, dishIds.map { DishChoice(it, sharedWith = sharedWith) }) }

    fun rate(vararg tastes: Pair<String, Int>, mealId: String = "m1") = runBlocking {
        val scores = listOf(Criterion.QUANTITY, Criterion.PRICE, Criterion.AMBIANCE, Criterion.WELCOME)
        meals.rate(mealId, MealRating(USER_ID, tastes.toMap(), scores.associateWith { 3 }))
    }

    /** La file d'un repas, dans l'ordre d'envoi, notes incomplètes comprises. */
    fun waiting(mealId: String = "m1"): List<OutboxEntity> = runBlocking { rule.database.outbox().dependents(mealId) }

    fun refusal() = runBlocking { rule.database.syncState().observeFirstRefusal().first() }
}

fun RecordedRequest.text() = body?.utf8().orEmpty()
