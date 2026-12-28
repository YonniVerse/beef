package mg.beef.app.feature.meal

import kotlinx.coroutines.CompletableDeferred
import mg.beef.app.core.domain.GalleryCopies
import mg.beef.app.feature.meal.domain.PhotoImports

/** Une adresse « x » devient la photo « x », sauf celles de [unreadable]. */
class FakePhotoImports(override var galleryCopies: GalleryCopies = GalleryCopies.SKIPPED) : PhotoImports {
    var unreadable = emptySet<String>()
    var isGalleryFull = false
    var gate = CompletableDeferred(Unit)

    /** Dossier des copies, pour un écran qui les montre vraiment. */
    var folder = ""
    val deleted = mutableListOf<String>()
    var copyCount = 0
    var hasCapture = false

    override suspend fun import(address: String): String? {
        gate.await()
        return address.takeUnless { it in unreadable }
    }

    override suspend fun importCapture(): String? {
        hasCapture = true
        return import("prise")
    }

    override suspend fun copyCaptureToGallery(): Boolean {
        check(hasCapture) { "L'original n'est plus là" }
        if (!isGalleryFull) copyCount++
        return !isGalleryFull
    }

    override suspend fun dropCapture() {
        hasCapture = false
    }

    override fun chooseGalleryCopies(isKept: Boolean) {
        galleryCopies = if (isKept) GalleryCopies.KEPT else GalleryCopies.SKIPPED
    }

    override fun addressOf(id: String) = "file:$folder/$id.jpg"

    override suspend fun delete(ids: Collection<String>) {
        deleted += ids
    }
}
