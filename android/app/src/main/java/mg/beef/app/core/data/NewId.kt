package mg.beef.app.core.data

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** UUIDv7, créé sur le téléphone pour que rejouer un envoi ne fasse pas de doublon. */
@OptIn(ExperimentalUuidApi::class)
fun newId(): String = Uuid.generateV7().toString()
