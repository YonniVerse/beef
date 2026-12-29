package mg.beef.app.feature.crew.ui

/** Sorties de la bande et du compte. Vrai si la personne accepte de perdre une note incomplète. */
class CrewActions(
    val onLeave: (losesUnfinished: Boolean) -> Unit,
    val onSignOut: (losesUnfinished: Boolean) -> Unit,
    val onDeleteAccount: (losesUnfinished: Boolean) -> Unit,
    val onDismissError: () -> Unit,
    val onRename: (String) -> Unit = { },
    val onRemoveMember: (String) -> Unit = { }
)
