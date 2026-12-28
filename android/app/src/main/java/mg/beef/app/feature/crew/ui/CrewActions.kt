package mg.beef.app.feature.crew.ui

/** Sorties de la bande et du compte. Vrai si la personne accepte de perdre une note incomplète. */
class CrewActions(
    val onLeave: (losesRatings: Boolean) -> Unit,
    val onSignOut: (losesRatings: Boolean) -> Unit,
    val onKeepRating: () -> Unit
)
