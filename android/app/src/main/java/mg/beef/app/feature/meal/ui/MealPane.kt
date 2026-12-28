package mg.beef.app.feature.meal.ui

import androidx.compose.runtime.saveable.Saver
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mg.beef.app.feature.meal.domain.Reveal

/** Ce qui se pose par-dessus la page du repas. */
@Serializable
sealed interface MealPane {
    @Serializable
    data object Rating : MealPane

    @Serializable
    data object Reveal : MealPane

    @Serializable
    data object Facts : MealPane

    @Serializable
    data class Share(val personId: String) : MealPane

    @Serializable
    data class Photo(val photoId: String) : MealPane
}

val MealPaneSaver = Saver<MealPane?, String>(
    save = { Json.encodeToString<MealPane?>(it) },
    restore = { Json.decodeFromString<MealPane?>(it) }
)
