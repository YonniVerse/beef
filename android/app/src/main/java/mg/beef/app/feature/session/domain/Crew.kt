package mg.beef.app.feature.session.domain

data class CrewMember(val id: String, val name: String)

/** [isReady] vient du serveur : c'est lui qui décide si la bande peut enregistrer des repas. */
data class Crew(
    val id: String,
    val name: String,
    val inviteCode: InviteCode,
    val isReady: Boolean,
    val members: List<CrewMember>
)
