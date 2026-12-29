package mg.beef.app.feature.session.domain

/** [photo] : adresse de la photo choisie, sinon une initiale. [isPhotoWaiting] : pas encore envoyée. */
data class CrewMember(val id: String, val name: String, val photo: String? = null, val isPhotoWaiting: Boolean = false)

/** Ce que j'ai changé de moi et que le serveur n'a pas encore. */
data class PendingSelf(val name: String? = null, val photo: PendingPhoto? = null)

/** Une [address] nulle retire la photo. */
data class PendingPhoto(val address: String?)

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
    val selfId: String,
    val createdAt: String = "",
    val creatorId: String? = null
) {
    val self: CrewMember? get() = members.find { it.id == selfId }

    val isCreator: Boolean get() = creatorId == selfId

    fun with(pending: PendingSelf): Crew = copy(members = members.map { if (it.id == selfId) it.with(pending) else it })
}

private fun CrewMember.with(pending: PendingSelf): CrewMember {
    val renamed = copy(name = pending.name ?: name)
    val photo = pending.photo ?: return renamed
    return renamed.copy(photo = photo.address, isPhotoWaiting = photo.address != null)
}
