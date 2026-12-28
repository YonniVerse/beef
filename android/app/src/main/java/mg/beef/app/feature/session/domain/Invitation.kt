package mg.beef.app.feature.session.domain

/** Code reçu par un lien. [isNew] : le lien vient d'être ouvert, et non relu parce que l'écran a tourné. */
class Invitation(val code: InviteCode, val isNew: Boolean)
