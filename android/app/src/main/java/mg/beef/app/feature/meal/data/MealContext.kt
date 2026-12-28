package mg.beef.app.feature.meal.data

import java.io.File
import mg.beef.app.core.data.database.DishName
import mg.beef.app.core.data.database.OutboxEntity

/** Ce qui se superpose au repas reçu : qui lit, ce qui attend l'envoi et ce qui a déjà été vu. */
class MealContext(
    val selfId: String,
    val memberNames: Map<String, String>,
    val dishNames: List<DishName>,
    val pending: List<OutboxEntity>,
    val isRevealSeen: Boolean,
    val photoFile: (String) -> File
)
