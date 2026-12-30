package mg.beef.app.feature.taste.domain

/**
 * Tous les réglages du moteur. Une envie vaut environ de -1 (à éviter) à 1 (adoré), 0 si l'on ne sait rien.
 * Après un changement, relancer `TasteReplayTest`, qui compare le moteur au hasard.
 */
internal object TasteSettings {
    const val MIDDLE_NOTE = 3.0

    /** Écart entre la note du milieu et la meilleure : ramène une note entre -1 et 1. */
    const val NOTE_SPAN = 2.0

    /** Goûts déclarés. Deux familles aimées dans un plat valent le maximum. */
    const val LOVE = 0.5
    const val MEH = -0.4

    /** Une habitude devinée reste toujours plus faible qu'un goût déclaré. */
    const val HABIT_LIMIT = 0.3

    /** Notes qu'il faut pour croire une habitude à moitié : n / (n + 3). */
    const val HABIT_DOUBT = 3.0

    /** Une note perd la moitié de son poids en six mois. */
    const val HALF_LIFE_DAYS = 180.0

    /** Pour dire à l'écran « untel aime ça » sans qu'il l'ait déclaré. */
    const val SHOWN_HABIT = 0.15
    const val SHOWN_HABIT_NOTES = 3

    /** Sous ce nombre de notes, et sans goût déclaré, la personne est dite peu connue. */
    const val KNOWN_NOTES = 3

    /** Sa propre note d'un plat. Sous 1, pour qu'un plat nouveau très prometteur puisse passer devant. */
    const val OWN_NOTE_WEIGHT = 0.8

    /** Moyenne révélée du groupe, elle aussi tirée vers zéro quand peu de personnes ont noté. */
    const val CREW_WEIGHT = 0.4
    const val CREW_DOUBT = 2.0

    /** Plat jamais goûté par la personne : le but de Beef est de goûter toute la carte. */
    const val NEW_DISH_BONUS = 0.2

    /** Entre deux plats aussi tentants, celui dont on connaît la composition ou le prix passe devant. */
    const val DOUBT_COST = 0.1
    const val UNKNOWN_PRICE_COST = 0.1

    /** La plus grande taille, si le budget la permet. Trop petit pour changer le choix du plat. */
    const val LARGEST_SIZE_BONUS = 0.02

    /** Part de la personne la moins contente dans l'avis du groupe, le reste est la moyenne. */
    const val LEAST_HAPPY_WEIGHT = 0.35

    /** Tranches du calcul de budget, en ariary : plus fin ne change rien aux prix réels. */
    const val SMALLEST_SLOT = 100L
    const val MOST_SLOTS = 10_000L

    /** Bonus et malus d'un lieu, au plus. */
    const val FAVORITE_BONUS = 0.15
    const val DISCOVERY_BONUS = 0.1
    const val DISTANCE_COST = 0.15
    const val FAR_METERS = 2_000.0
    const val RECENT_VISIT_COST = 0.2
    const val RECENT_DAYS = 30.0

    /** Après un « Pas ce soir », une fois le lieu de nouveau proposé. */
    const val SKIP_COST = 0.15
    const val SKIP_DAYS = 14.0

    const val MOST_REASONS = 2

    /** Tirage : plus c'est petit, plus les meilleurs lieux sortent. [SMALLEST_CHANCE] reste à tout lieu possible. */
    const val DRAW_SPREAD = 0.35
    const val SMALLEST_CHANCE = 0.05

    /** Écart sous lequel deux envies sont égales : les calculs à virgule ne tombent pas toujours juste. */
    const val SAME = 1e-9
}
