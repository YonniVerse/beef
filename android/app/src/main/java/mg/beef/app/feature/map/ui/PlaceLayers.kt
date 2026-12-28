package mg.beef.app.feature.map.ui

import android.graphics.Bitmap
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.neq
import org.maplibre.android.style.layers.PropertyFactory.iconOpacity
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.textOpacity
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val NAME_SIZE = 13f
private const val SELECTED_NAME_SIZE = 14f

/** Au-delà, les noms se chevauchent et disparaissent. */
private const val MAX_NAME_SCALE = 1.4f

/** Une image par lieu : sa photo et sa position changent ainsi dans la même image du plan. */
private fun pinNameOf(placeId: String) = "pin-$placeId"

/** Lieux posés sur le plan, sous le nom que rend [nameOf]. Les couches et leurs couleurs sont dans `style.json`. */
class PlaceLayers(private val style: Style, fontScale: Float, private val nameOf: (Place) -> String) {
    private val names = checkNotNull(style.getLayerAs<SymbolLayer>("place-names"))
    private val places = checkNotNull(style.getSourceAs<GeoJsonSource>("places"))
    private val selected = checkNotNull(style.getSourceAs<GeoJsonSource>("selected-place"))
    private val here = style.getSourceAs<GeoJsonSource>("here")
    private val leaving = style.getSourceAs<GeoJsonSource>("leaving-place")
    private val selectedLayer = style.getLayerAs<SymbolLayer>("selected-place")
    private val leavingLayer = style.getLayerAs<SymbolLayer>("leaving-place")
    private var currentPlace: Place? = null
    private var leavingId: String? = null

    init {
        val scale = fontScale.coerceAtMost(MAX_NAME_SCALE)
        names.setProperties(textSize(NAME_SIZE * scale))
        selectedLayer?.setProperties(textSize(SELECTED_NAME_SIZE * scale))
        leavingLayer?.setProperties(textSize(SELECTED_NAME_SIZE * scale))
    }

    fun showPlaces(shown: List<Place>) = places.setGeoJson(FeatureCollection.fromFeatures(shown.map(::featureOf)))

    /** Affiche [place] avec [pin] et garde l'ancien lieu pour le laisser repartir en point. */
    fun showSelected(place: Place, pin: Bitmap): Boolean {
        val previous = currentPlace
        val isSwitch = previous != null && previous.id != place.id
        if (isSwitch) letGo(previous)
        currentPlace = place
        style.addImage(pinNameOf(place.id), pin)
        selected.setGeoJson(featureOf(place))
        // Son nom est déjà écrit sous la photo.
        names.setFilter(neq(get("id"), literal(place.id)))
        return isSwitch
    }

    /** Plus aucun lieu choisi : le dernier repart en point. */
    fun clearSelected() {
        currentPlace?.let(::letGo)
        currentPlace = null
        selected.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        names.setFilter(literal(true))
    }

    private fun letGo(place: Place) {
        clearLeaving()
        leavingId = place.id
        leaving?.setGeoJson(featureOf(place))
    }

    /** [point] : où est la personne, si elle l'a demandé. */
    fun showHere(point: GeoPoint?) {
        val shown = listOfNotNull(point).map { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) }
        here?.setGeoJson(FeatureCollection.fromFeatures(shown))
    }

    fun setSelectedLook(scale: Float, alpha: Float) {
        selectedLayer?.setProperties(iconSize(scale), iconOpacity(alpha), textOpacity(alpha))
    }

    fun setLeavingLook(scale: Float, alpha: Float) {
        leavingLayer?.setProperties(iconSize(scale), iconOpacity(alpha), textOpacity(alpha))
    }

    fun clearLeaving() {
        val id = leavingId ?: return
        leavingId = null
        leaving?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        if (id != currentPlace?.id) style.removeImage(pinNameOf(id))
    }

    private fun featureOf(place: Place): Feature =
        Feature.fromGeometry(Point.fromLngLat(place.position.longitude, place.position.latitude)).apply {
            addStringProperty("id", place.id)
            addStringProperty("name", nameOf(place))
            addStringProperty("pin", pinNameOf(place.id))
            addBooleanProperty("isTasted", place.isTasted)
        }
}
