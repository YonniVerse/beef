package mg.beef.app.feature.crew.domain

/** Ce que l'attente doit retenir même si l'app se ferme. */
interface WaitingMemory {
    /** Bande vue avec une seule personne. Effacée une fois l'arrivée du pote montrée. */
    var waitedCrewId: String?

    /** Bande dont on a fermé l'invitation pour découvrir les restaurants. */
    var exploredCrewId: String?
}
