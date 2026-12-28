package mg.beef.app.core.data

const val USER_ID = "u1"

fun crewJson(id: String = "c1") = """{"id":"$id","name":"Bande","city":{"id":"v","slug":"diego","name":"Diego"},
    "inviteCode":"BEEF2345","isReady":true,"members":[{"id":"$USER_ID","name":"Ana","avatarUrl":null},
    {"id":"u2","name":"Ben","avatarUrl":null}]}"""

fun placeJson(id: String, name: String = id, type: String = "restaurant") =
    """{"id":"$id","name":"$name","address":null,"type":"$type","aliases":["Autre nom"],
    "latitude":-12.28,"longitude":49.29,"champInconnu":true}"""

fun goalJson(id: String) = """{"id":"$id","type":"outing_count","period":"month","isWholeCrewRequired":false,
    "placeId":null,"count":1,"total":4,"isAchieved":false,"periodEndsAt":"2027-01-01T00:00:00+03:00"}"""

/** Plat de la carte de `p1`. */
fun dishJson(id: String, name: String = id, isRetired: Boolean = false, isCounted: Boolean = true) =
    """{"id":"$id","placeId":"p1","name":"$name","category":"pizza","sizes":[{"label":null,"price":32000}],
    "ingredients":null,"section":"Pizzas","position":0,"tags":["no_pork","futur"],"note":null,
    "isCounted":$isCounted,"isRetired":$isRetired}"""

/** Une personne du repas. Sans [filledById], elle n'a rien rempli. */
fun personJson(id: String, name: String, filledById: String? = id, dishIds: List<String> = listOf("d1")): String {
    val dishes = dishIds.joinToString { """{"menuItemId":"$it","sizeLabel":null,"price":32000}""" }
    val filler = filledById?.let { "\"$it\"" }
    return """{"id":"$id","name":"$name","avatarUrl":null,"filledById":$filler,"dishes":[$dishes]}"""
}

val EveryoneAte = listOf(personJson(USER_ID, "Ana"), personJson("u2", "Ben"))

/** Repas à emporter ouvert par Ana, où chacun a mangé le plat `d1`, avec une seule note visible : 4. */
fun mealJson(
    id: String,
    photoIds: List<String> = emptyList(),
    people: List<String> = EveryoneAte,
    isRated: Boolean = true
) = """{"id":"$id","authorId":"$USER_ID","placeId":"p1",
    "eatenAt":"2026-12-12T19:30:00+03:00","mode":"takeaway","proofType":"photo","waitMinutes":25,
    "packagingFee":1000,"deliveryFee":null,"participants":[${people.joinToString()}],
    "isRevealed":false,"revealsAt":"2026-12-14T19:30:00+03:00",
    "ratedUserIds":[${if (isRated) "\"$USER_ID\",\"u2\"" else ""}],
    "ratings":[${if (isRated) RATING else ""}],
    "photos":[${photoIds.joinToString {
    """{"id":"$it","authorId":"u2","thumbnailUrl":"https://x/$it","url":"https://x/o"}"""
}}]}"""

private const val RATING = """{"userId":"$USER_ID","tastes":[{"menuItemId":"d1","score":4}],"quantity":3,"price":4,
    "ambiance":null,"welcome":null,"service":5,"comment":null}"""

/** Commande à emporter lancée par Ben au lieu `p1`, à 19 h 00. */
fun orderJson(
    id: String,
    authorId: String = "u2",
    startedAt: String = "2026-12-12T19:00:00+03:00",
    isStopped: Boolean = false,
    stoppedAt: String? = null
) = """{"id":"$id","authorId":"$authorId","placeId":"p1","mode":"takeaway","startedAt":"$startedAt",
    "stoppedAt":${stoppedAt?.let { "\"$it\"" }},"isStopped":$isStopped}"""

/** Sortie proposée par Ben au lieu `p1`. [answers] associe une personne à sa réponse. */
fun outingJson(id: String, authorId: String = "u2", mealId: String? = null, answers: Map<String, String> = emptyMap()) =
    """{"id":"$id","authorId":"$authorId","plannedAt":"2027-01-05T19:00:00+03:00","placeId":"p1",
    "mealId":${mealId?.let { "\"$it\"" }},
    "answers":[${answers.entries.joinToString { """{"userId":"${it.key}","answer":"${it.value}"}""" }}]}"""

/** Page de `/sync` ; chaque liste est du JSON déjà écrit. */
data class PageJson(
    val cursor: String,
    val hasMore: Boolean = false,
    val reset: Boolean = false,
    val crew: String? = crewJson(),
    val lists: Map<String, List<String>> = emptyMap(),
    val deletedPhotoIds: List<String> = emptyList(),
    val cancelledOutingIds: List<String> = emptyList(),
    val deletedMealIds: List<String> = emptyList(),
    val deletedOrderIds: List<String> = emptyList()
) {
    override fun toString(): String {
        val names = listOf("places", "menuItems", "meals", "outings", "goals", "favorites", "notifications", "orders")
        val written = names.joinToString { """"$it":[${lists[it].orEmpty().joinToString()}]""" }
        return """{"reset":$reset,"hasMore":$hasMore,"nextCursor":"$cursor","crew":$crew,$written,
            "deletions":{"photoIds":${deletedPhotoIds.quoted()},"outingIds":${cancelledOutingIds.quoted()},
            "mealIds":${deletedMealIds.quoted()},"orderIds":${deletedOrderIds.quoted()}}}"""
    }

    private fun List<String>.quoted() = joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
}
