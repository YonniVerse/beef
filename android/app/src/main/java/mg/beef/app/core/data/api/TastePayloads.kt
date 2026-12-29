package mg.beef.app.core.data.api

import kotlinx.serialization.Serializable
import mg.beef.app.core.data.database.TasteAnswerEntity

/** Goûts déclarés par une personne du groupe. */
@Serializable
data class PersonTastesPayload(val userId: String, val answers: List<TasteAnswerPayload>) {
    fun toRows() = answers.map { it.toRow(userId) }
}

@Serializable
data class TasteAnswerPayload(val family: String, val answer: String) {
    fun toRow(userId: String) = TasteAnswerEntity(userId, family, answer)
}

/** Toutes mes réponses. Sans valeur par défaut : une liste vide doit s'écrire, elle efface les précédentes. */
@Serializable
data class MyTastesPayload(val answers: List<TasteAnswerPayload>)
