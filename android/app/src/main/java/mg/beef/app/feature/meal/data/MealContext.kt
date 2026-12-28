package mg.beef.app.feature.meal.data

import java.io.File
import mg.beef.app.core.data.database.OutboxEntity

/** Ce qui n'est que sur ce téléphone : qui lit, ce qui attend l'envoi et ce qui a déjà été vu. */
class MealContext(
    val selfId: String,
    val pending: List<OutboxEntity>,
    val isRevealSeen: Boolean,
    val photoFile: (String) -> File
)
