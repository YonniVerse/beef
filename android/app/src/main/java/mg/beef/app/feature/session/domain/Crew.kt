package mg.beef.app.feature.session.domain

data class CrewMember(val id: String, val name: String)

/**
 * [isReady] vient du serveur : c'est lui qui décide si la bande peut enregistrer des repas.
 * [selfId] est la personne connectée sur ce téléphone.
 */
data class Crew(
    val id: String,
    val name: String,
    val inviteCode: InviteCode,
    val isReady: Boolean,
    val members: List<CrewMember>,
    val selfId: String
) {
    val self: CrewMember? get() = members.find { it.id == selfId }

    /** [name] est celui que je viens de choisir, vide si je n'ai rien changé. */
    fun withMyName(name: String?): Crew =
        if (name == null) this else copy(members = members.map { if (it.id == selfId) it.copy(name = name) else it })
}
