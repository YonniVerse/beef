package mg.beef.app.core.data.photo

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mg.beef.app.core.domain.GalleryCopies

private const val COPIES_KEY = "gallery_copies"

/** Choix gardé sur ce téléphone seulement, même après une déconnexion. */
class GalleryStore(context: Context) {
    private val preferences = context.getSharedPreferences("photos", Context.MODE_PRIVATE)
    private val mutableCopies = MutableStateFlow(read())
    val copies: StateFlow<GalleryCopies> = mutableCopies.asStateFlow()

    /** Jusqu'à Android 9, écrire dans la galerie demande l'accès à tous les fichiers : Beef s'en passe. */
    private fun read(): GalleryCopies = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> GalleryCopies.UNAVAILABLE
        !preferences.contains(COPIES_KEY) -> GalleryCopies.UNDECIDED
        preferences.getBoolean(COPIES_KEY, false) -> GalleryCopies.KEPT
        else -> GalleryCopies.SKIPPED
    }

    fun choose(isKept: Boolean) {
        preferences.edit { putBoolean(COPIES_KEY, isKept) }
        mutableCopies.value = read()
    }
}
