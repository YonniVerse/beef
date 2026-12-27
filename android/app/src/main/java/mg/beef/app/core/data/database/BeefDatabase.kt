package mg.beef.app.core.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.serialization.json.Json

class NameListConverter {
    @TypeConverter
    fun write(names: List<String>): String = Json.encodeToString(names)

    @TypeConverter
    fun read(json: String): List<String> = Json.decodeFromString(json)
}

/**
 * Ce que l'écran lit. Un changement de table demande une migration : effacer la base perdrait les saisies en attente.
 * Stocker une nouvelle liste du serveur demande aussi d'oublier le curseur, sinon ses anciens éléments manqueraient.
 */
@Database(
    version = 1,
    entities = [
        CrewEntity::class, CrewMemberEntity::class, PlaceEntity::class, MenuItemEntity::class, FavoriteEntity::class,
        MealEntity::class,
        MealParticipantEntity::class, MealDishEntity::class, MealDishEaterEntity::class, RatingEntity::class,
        PhotoEntity::class, OutingEntity::class, OutingAnswerEntity::class, GoalEntity::class, SyncStateEntity::class,
        OutboxEntity::class, RefusalEntity::class
    ]
)
@TypeConverters(NameListConverter::class)
abstract class BeefDatabase : RoomDatabase() {
    abstract fun crews(): CrewDao

    abstract fun places(): PlaceDao

    abstract fun meals(): MealDao

    abstract fun plans(): PlanDao

    abstract fun favorites(): FavoriteDao

    abstract fun syncState(): SyncStateDao

    abstract fun outbox(): OutboxDao

    abstract fun refusals(): RefusalDao

    companion object {
        const val NAME = "beef.db"

        fun open(context: Context): BeefDatabase = Room.databaseBuilder(context, BeefDatabase::class.java, NAME).build()
    }
}
