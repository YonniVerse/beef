package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.taste.domain.TasteFamily.BEEF
import mg.beef.app.feature.taste.domain.TasteFamily.BURGER
import mg.beef.app.feature.taste.domain.TasteFamily.CHEESE
import mg.beef.app.feature.taste.domain.TasteFamily.CHICKEN
import mg.beef.app.feature.taste.domain.TasteFamily.FISH
import mg.beef.app.feature.taste.domain.TasteFamily.FRIED
import mg.beef.app.feature.taste.domain.TasteFamily.MUSHROOM
import mg.beef.app.feature.taste.domain.TasteFamily.NOODLES
import mg.beef.app.feature.taste.domain.TasteFamily.PIZZA
import mg.beef.app.feature.taste.domain.TasteFamily.PORK
import mg.beef.app.feature.taste.domain.TasteFamily.RICE
import mg.beef.app.feature.taste.domain.TasteFamily.SEAFOOD
import mg.beef.app.feature.taste.domain.TasteFamily.SPICY
import mg.beef.app.feature.taste.domain.TasteFamily.SWEET
import mg.beef.app.feature.taste.domain.TasteFamily.VEGETABLES

/** Expressions réunies en un mot, pour qu'un « fruits de mer » ou une « salade de fruits » ne trompe pas. */
internal val JoinedWords = mapOf("fruits de mer" to "fruitsdemer", "salade de fruits" to "saladedefruits")

/**
 * Mots sans accents qui prouvent une famille, tirés des cartes de Su e Giù et de K-Bar Grill, avec quelques mots
 * courants en plus, malgaches compris. « pates » seulement au pluriel : le singulier est aussi celui du pâté.
 */
internal val SureWords: Map<String, Set<TasteFamily>> = indexWords(
    CHEESE to "fromage fromages formaggi formaggio cheese mozzarella brie parmesan gorgonzola emmental cheddar " +
        "camembert chevre feta raclette cheeseburger cheeseburgers",
    PORK to "porc jambon bacon lardon lardons chorizo prosciutto salami pancetta charcuterie charcuteries " +
        "henakisoa kisoa",
    BEEF to "boeuf zebu hachee bolognaise bolognese steak entrecote omby",
    CHICKEN to "poulet poulets chicken pollo volaille akoho",
    FISH to "poisson poissons thon anchois sardine sardines saumon tilapia trondro",
    SEAFOOD to "fruitsdemer crevette crevettes calamar calamars calamari crabe crabes langouste langoustes " +
        "poulpe poulpes camaron camarons moules",
    SPICY to "piment piments pimente pimentee epice epicee arrabbiata harissa sakay",
    MUSHROOM to "champignon champignons funghi cepes",
    VEGETABLES to "legume legumes courgette courgettes aubergine aubergines poivron poivrons carotte carottes " +
        "crudites salade epinards brocoli bredes",
    SWEET to "nutella chocolat caramel chantilly sucre sucree milkshake tiramisu",
    FRIED to "frit frits frite frites fries beignet beignets nuggets tempura sambos samosa samosas nem nems " +
        "tender tenders wings",
    PIZZA to "pizza pizzas calzone",
    BURGER to "burger burgers hamburger hamburgers cheeseburger cheeseburgers",
    RICE to "riz risotto vary",
    NOODLES to "pasta pates spaghetti spaghettis tagliatelle tagliatelles lasagne lasagnes nouille nouilles sao " +
        "penne macaroni ravioli raviolis"
)

/** Mots qui laissent un doute : la viande n'est pas nommée, ou le piquant dépend de la recette. */
internal val DoubtfulWords: Map<String, Set<TasteFamily>> = indexWords(
    PORK to "viande viandes saucisse saucisses mixte ravitoto romazava",
    BEEF to "viande viandes saucisse saucisses mixte merguez kebab burger burgers hamburger hamburgers " +
        "cheeseburger cheeseburgers tacos ravitoto romazava",
    CHICKEN to "viande viandes saucisse saucisses mixte kebab burger burgers cheeseburger cheeseburgers tacos nuggets",
    SPICY to "chorizo merguez curry epices"
)

private fun indexWords(vararg lists: Pair<TasteFamily, String>): Map<String, Set<TasteFamily>> =
    lists.flatMap { (family, words) -> words.split(' ').map { it to family } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, families) -> families.toSet() }
