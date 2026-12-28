package mg.beef.app.feature.meal.domain

import mg.beef.app.core.domain.GalleryCopies

/** Copie dans Beef les photos choisies ou prises, réduites et sans position. */
interface PhotoImports {
    val galleryCopies: GalleryCopies

    /** Rend l'identifiant de la copie, ou nul si la photo est illisible. */
    suspend fun import(address: String): String?

    /** La photo que l'appareil vient de prendre. L'original reste jusqu'à [dropCapture]. */
    suspend fun importCapture(): String?

    /** Range l'original dans la galerie. Faux s'il n'a pas pu l'être. */
    suspend fun copyCaptureToGallery(): Boolean

    suspend fun dropCapture()

    fun chooseGalleryCopies(isKept: Boolean)

    /** Adresse de la copie, pour l'afficher. */
    fun addressOf(id: String): String

    suspend fun delete(ids: Collection<String>)
}
