package mg.beef.app.feature.taste.domain

/** Familles d'aliments. Mêmes codes que le serveur. */
enum class TasteFamily(val code: String) {
    CHEESE("cheese"),
    PORK("pork"),
    BEEF("beef"),
    CHICKEN("chicken"),
    FISH("fish"),
    SEAFOOD("seafood"),
    SPICY("spicy"),
    MUSHROOM("mushroom"),
    VEGETABLES("vegetables"),
    SWEET("sweet"),
    FRIED("fried"),
    PIZZA("pizza"),
    BURGER("burger"),
    RICE("rice"),
    NOODLES("noodles")
}

/** Ce qu'une personne dit d'une famille. Mêmes codes que le serveur ; sans réponse, il n'y a rien. */
enum class TasteAnswer(val code: String) { LOVE("love"), MEH("meh"), NEVER("never") }
