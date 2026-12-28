package mg.beef.app.feature.navigation

import mg.beef.app.feature.session.domain.Crew

/** Passage des actions qui se font à plusieurs. Dans une bande trop petite, [onTooFew] dit pourquoi à la place. */
class CrewGate(private val crew: Crew, private val onTooFew: () -> Unit) {
    fun through(action: () -> Unit) = if (crew.isReady) action() else onTooFew()
}
