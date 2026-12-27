package mg.beef.app

import java.time.LocalDateTime
import mg.beef.app.feature.outing.domain.Outing
import mg.beef.app.feature.place.domain.Dish
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.CrewMember

// Plats, notes, sorties et photos inventés pour voir les écrans. Les photos ne montrent aucun restaurant de Diego.

val ExampleT = CrewMember("1", "T. (exemple)")
val ExampleA = CrewMember("2", "A. (exemple)")
val ExampleB = CrewMember("3", "B. (exemple)")

private class ExampleMenu(val name: String, val address: String?, val photo: String, val dishes: List<Dish>)

private const val SU_E_GIU = "node/6642612485"
private const val COCO_PIZZA = "node/14078692241"

private fun toTaste(name: String, ingredients: String) = Dish(name, name, ingredients)

private fun tasted(name: String, ingredients: String, rating: Double?, photo: String) =
    Dish(name, name, ingredients, isTasted = true, rating = rating, photo = "photos/$photo.jpg")

private val Menus = mapOf(
    SU_E_GIU to ExampleMenu(
        name = "Su e Giù",
        address = "85 rue Colbert",
        photo = "21",
        dishes = listOf(
            tasted("Caserta", "Tomate, mozzarella, basilic, origan", 4.7, "24"),
            tasted("Royal", "Tomate, mozzarella, poivrons, maïs", 3.9, "22"),
            tasted("Classique", "Tomate, poivre sauvage, ail", null, "23"),
            toTaste("Quatre fromages", "Mozzarella, gorgonzola, chèvre, parmesan"),
            toTaste("Reine", "Tomate, jambon, champignons"),
            toTaste("Végétarienne", "Tomate, aubergine, courgette, oignon"),
            toTaste("Calzone", "Pliée, jambon, œuf, mozzarella"),
            toTaste("Fruits de mer", "Tomate, crevettes, calamars, ail")
        )
    ),
    COCO_PIZZA to ExampleMenu(
        name = "Coco Pizza",
        address = "avenue Lally Tollendal",
        photo = "24",
        dishes = listOf(
            tasted("Margherita", "Tomate, mozzarella, basilic", 4.1, "24"),
            toTaste("Coco", "Crème, poulet, coco"),
            toTaste("Zébu", "Tomate, viande hachée, oignon"),
            toTaste("Napolitaine", "Tomate, anchois, câpres")
        )
    ),
    "node/11088670222" to ExampleMenu("La Bouffe", null, "00", emptyList())
)

fun withExampleMenu(place: Place): Place = Menus[place.id]?.let { menu ->
    place.copy(
        name = menu.name,
        address = menu.address,
        photo = "photos/${menu.photo}.jpg",
        dishes = menu.dishes
    )
} ?: place

val ExampleOutings = listOf(
    Outing(
        id = "1",
        title = "Trois pizzas chez Su e Giù",
        date = LocalDateTime.of(2026, 12, 12, 19, 30),
        placeId = SU_E_GIU,
        members = listOf(ExampleA, ExampleT, ExampleB),
        photo = "photos/21.jpg"
    ),
    Outing(
        id = "2",
        title = "Coco Pizza en livraison",
        date = LocalDateTime.of(2026, 11, 20, 20, 0),
        placeId = COCO_PIZZA,
        members = listOf(ExampleT, ExampleB),
        photo = "photos/24.jpg"
    ),
    Outing(
        id = "3",
        title = "Première sortie de la bande",
        date = LocalDateTime.of(2026, 10, 17, 20, 0),
        placeId = SU_E_GIU,
        members = listOf(ExampleB, ExampleA, ExampleT),
        photo = "photos/26.jpg"
    )
)
