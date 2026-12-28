package mg.beef.app.core.data.database

import mg.beef.app.core.domain.EntryKind

/** Met une saisie en bout de file, au nom de la bande du moment. */
suspend fun BeefDatabase.queue(kind: EntryKind, subjectId: String, body: String, parentId: String? = null) =
    outbox().add(OutboxEntity(crews().currentId(), kind, subjectId, body, parentId))

/** La remplace si elle attendait déjà : seule la dernière version part. */
suspend fun BeefDatabase.requeue(kind: EntryKind, subjectId: String, body: String, parentId: String) {
    outbox().removeEntry(kind, subjectId, parentId)
    queue(kind, subjectId, body, parentId)
}
