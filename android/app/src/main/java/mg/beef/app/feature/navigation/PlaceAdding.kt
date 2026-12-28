package mg.beef.app.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import mg.beef.app.feature.addplace.ui.AddPlaceSheet
import mg.beef.app.feature.meal.ui.AddedPlace
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.ui.PlacesUiState

/** L'ajout d'un lieu, ouvert depuis l'accueil, une recherche ou la saisie d'un repas. */
class PlaceAdding(name: MutableState<String?>, mealPlaceId: MutableState<String?>) {
    /** Vide si rien n'est tapé. Nul : le panneau d'ajout est fermé. */
    private var name by name
    private var mealPlaceId by mealPlaceId
    val isOpen: Boolean get() = name != null

    /** Lieu que la saisie d'un repas attend. */
    val forMeal: AddedPlace? get() = mealPlaceId?.let { AddedPlace(it, onTaken = { mealPlaceId = null }) }

    fun open(typed: String) {
        name = typed
    }

    /** Ajouté pendant la saisie d'un repas, le lieu lui revient ; sinon [onShow] le montre sur le plan. */
    @Composable
    fun Sheet(uiState: PlacesUiState, pages: List<NavKey>, onShow: (String) -> Unit) {
        val typed = name ?: return
        val start = uiState.selected?.position ?: CityArea.center
        AddPlaceSheet(start, typed, onDismiss = { name = null }, onAdded = { id ->
            name = null
            if (pages.last() is RecordMealKey) mealPlaceId = id else onShow(id)
        })
    }
}

@Composable
fun rememberPlaceAdding(): PlaceAdding {
    val name = rememberSaveable { mutableStateOf<String?>(null) }
    val mealPlaceId = rememberSaveable { mutableStateOf<String?>(null) }
    return remember(name, mealPlaceId) { PlaceAdding(name, mealPlaceId) }
}
