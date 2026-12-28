package mg.beef.app.feature.album

import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import mg.beef.app.feature.album.domain.AlbumPhoto
import mg.beef.app.feature.album.domain.AlbumRepository
import mg.beef.app.feature.album.domain.MealPhotos

/** Deux photos à « La Bouffe » le 12 décembre, une à « Coco Pizza » le 20 novembre. */
class MemoryAlbum : AlbumRepository {
    val meals = MutableStateFlow(
        listOf(
            mealPhotos("m2", "La Bouffe", LocalDateTime.of(2026, 12, 12, 20, 0), "f1", "f2"),
            mealPhotos("m1", "Coco Pizza", LocalDateTime.of(2026, 11, 20, 12, 15), "f3")
        )
    )
    val refreshed = mutableListOf<String>()
    val added = mutableListOf<Pair<String, List<String>>>()

    override fun meals() = meals

    override suspend fun add(mealId: String, photoIds: List<String>) {
        added += mealId to photoIds
        change(mealId) { photos -> photos + photoIds.map { photoOf(it, mealId).copy(isSent = false) } }
    }

    override suspend fun refresh(mealId: String) {
        refreshed += mealId
        change(mealId) { photos -> photos.map { it.copy(full = "${it.full}/neuf") } }
    }

    override suspend fun delete(photo: AlbumPhoto) = change(photo.mealId) { it - photo }

    fun change(mealId: String, photos: (List<AlbumPhoto>) -> List<AlbumPhoto>) = meals.update { all ->
        all.map { if (it.mealId == mealId) it.copy(photos = photos(it.photos)) else it }
    }
}

fun mealPhotos(id: String, placeName: String, eatenAt: LocalDateTime, vararg photoIds: String) =
    MealPhotos(id, placeName, eatenAt, photoIds.map { photoOf(it, id) }, photoRoom = 20 - photoIds.size)

fun photoOf(id: String, mealId: String) =
    AlbumPhoto(id, mealId, authorId = "ana", "https://x/$id/petite", "https://x/$id", isMine = true)
