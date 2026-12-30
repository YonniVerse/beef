package mg.beef.app.feature.choose.domain

import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

/** D'où vient le tirage. */
enum class DrawSource { FAVORITES, AROUND, SELECTION }

/**
 * Ce que la personne a demandé au hasard. [selectedIds] ne sert qu'à une sélection à la main. [companionIds] : qui
 * vient avec moi, seulement utile avec [isByTaste].
 */
data class DrawRequest(
    val source: DrawSource = DrawSource.FAVORITES,
    val radius: Radius = Radius.WALK,
    val hasBars: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val isByTaste: Boolean = false,
    val companionIds: Set<String> = emptySet()
)

/** Les lieux demandés, bars compris mais jamais fermés pour de bon, du plus proche au plus loin si [here] est connu. */
fun List<Place>.askedBy(request: DrawRequest, here: GeoPoint?): List<Place> = when (request.source) {
    DrawSource.FAVORITES -> filter { it.fanIds.isNotEmpty() && !it.isClosed }
    DrawSource.AROUND -> here?.let { center -> around(center, request.radius).map { it.place } }.orEmpty()
    DrawSource.SELECTION -> filter { it.id in request.selectedIds && !it.isClosed }
}

/** Les bars sortent du tirage, sauf demande. Un bar coché à la main a été voulu : il reste. */
fun List<Place>.candidatesOf(request: DrawRequest): List<Place> =
    if (request.hasBars || request.source == DrawSource.SELECTION) this else filter { it.type != PlaceType.BAR }
