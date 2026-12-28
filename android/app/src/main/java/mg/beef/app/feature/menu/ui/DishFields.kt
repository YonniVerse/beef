package mg.beef.app.feature.menu.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishForm
import mg.beef.app.feature.menu.domain.DishTag
import mg.beef.app.feature.menu.domain.TypedSize

class SizeFields(val label: TextFieldState, val price: TextFieldState)

/** Champs ouverts du formulaire d'un plat. */
@Stable
class DishFields private constructor(form: DishForm) {
    val name = TextFieldState(form.name)
    val ingredients = TextFieldState(form.ingredients)
    val section = TextFieldState(form.section)
    val note = TextFieldState(form.note)
    var category by mutableStateOf(form.category)
    var tags by mutableStateOf(form.tags)
    val sizes = mutableStateListOf<SizeFields>().apply { form.sizes.forEach { add(it.toFields()) } }

    fun addSize() = sizes.add(TypedSize().toFields())

    fun toForm() = DishForm(
        name = name.text.toString(),
        category = category,
        sizes = sizes.map { TypedSize(it.label.text.toString(), it.price.text.toString()) },
        ingredients = ingredients.text.toString(),
        section = section.text.toString(),
        tags = tags,
        note = note.text.toString()
    )

    companion object {
        private const val TEXT_COUNT = 5

        fun of(form: DishForm) = DishFields(form)

        val Saver: Saver<DishFields, Any> = listSaver(
            save = { fields ->
                val form = fields.toForm()
                listOf(form.name, form.ingredients, form.section, form.note, form.category.name) +
                    form.tags.joinToString(",") { it.name } + form.sizes.flatMap { listOf(it.label, it.price) }
            },
            restore = { saved ->
                val texts = saved.take(TEXT_COUNT)
                val tagNames = saved[TEXT_COUNT].split(",")
                of(
                    DishForm(
                        name = texts[0],
                        ingredients = texts[1],
                        section = texts[2],
                        note = texts[3],
                        category = DishCategory.valueOf(texts.last()),
                        tags = DishTag.entries.filter { it.name in tagNames }.toSet(),
                        sizes = saved.drop(TEXT_COUNT + 1).chunked(2).map { (label, price) -> TypedSize(label, price) }
                    )
                )
            }
        )
    }
}

private fun TypedSize.toFields() = SizeFields(TextFieldState(label), TextFieldState(price))
