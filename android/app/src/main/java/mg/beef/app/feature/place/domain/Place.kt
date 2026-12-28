package mg.beef.app.feature.place.domain

import mg.beef.app.feature.menu.domain.Dish

/** Mêmes valeurs que le serveur. */
enum class PlaceType(val code: String) {
    RESTAURANT("restaurant"),
    FAST_FOOD("fast_food"),
    CAFE("cafe"),
    BAR("bar"),
    STREET_FOOD("street_food")
}

/** Lieu commun à tous, avec sa carte et ce que la bande y a goûté. */
data class Place(
    val id: String,
    val name: String,
    val type: PlaceType,
    val position: GeoPoint,
    val servesPizza: Boolean = false,
    val address: String? = null,
    val photo: String? = null,
    val dishes: List<Dish> = emptyList(),
    /** Autres noms, pour la recherche. */
    val aliases: List<String> = emptyList(),
    /** Membres de la bande qui ont envie d'y aller. */
    val fanIds: List<String> = emptyList(),
    /** Je suis de ceux-là. */
    val isFavorite: Boolean = false,
    val usual: UsualExtras = UsualExtras(),
    val contact: PlaceContact = PlaceContact(),
    /** Fermé pour de bon : ses repas restent, mais il n'est plus proposé. */
    val isClosed: Boolean = false,
    /** Auteur de [photo], si elle vient de l'administration. */
    val photoCredit: String? = null,
    /** La même photo de l'administration, assez grande pour la page du lieu. */
    val largePhoto: String? = null,
    val origin: PlaceOrigin = PlaceOrigin(),
    /** Retiré de la carte par l'administration : seuls ses anciens repas y mènent encore. */
    val isHidden: Boolean = false
) {
    /** Boissons et suppléments ne font pas avancer la carte. */
    val countedCount: Int = dishes.count { it.isCounted }
    val tastedCount: Int = dishes.count { it.isCounted && it.isTasted }
    val leftCount: Int = countedCount - tastedCount
    val isTasted: Boolean = dishes.any { it.isTasted }

    /** Commencée par la bande, pas encore finie. */
    val isUnfinished: Boolean get() = tastedCount in 1..<countedCount
    val isFullyTasted: Boolean get() = countedCount > 0 && tastedCount == countedCount
    val tastedShare: Float get() = if (countedCount == 0) 0f else tastedCount.toFloat() / countedCount
}

/** D'où vient le lieu. [isMine] : c'est moi qui l'ai ajouté. */
data class PlaceOrigin(
    val isFromCommunity: Boolean = false,
    val isVerified: Boolean = false,
    val isPending: Boolean = false,
    val isMine: Boolean = false
) {
    /** Même règle que le serveur, qui garde le dernier mot. */
    val canBeCorrected: Boolean get() = isMine && !isVerified
}

/** Ce que l'administration a relevé. [openingHours] est un texte libre, sur plusieurs lignes. */
data class PlaceContact(val phone: String? = null, val openingHours: String? = null)

/** Endroit où l'on mange ce qu'on a emporté ou fait livrer : ni carte, ni commande. */
data class Spot(val id: String, val name: String, val aliases: List<String>, val position: GeoPoint)

/** Range les lieux de proche en proche, pour que deux fiches voisines soient aussi voisines sur le plan. */
fun List<Place>.orderedFrom(start: GeoPoint): List<Place> {
    val remaining = toMutableList()
    var here = start
    return buildList {
        while (remaining.isNotEmpty()) {
            val nearest = remaining.minBy { here.metersTo(it.position) }
            remaining.remove(nearest)
            add(nearest)
            here = nearest.position
        }
    }
}
