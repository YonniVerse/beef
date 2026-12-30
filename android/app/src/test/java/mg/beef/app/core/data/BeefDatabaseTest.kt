package mg.beef.app.core.data

import android.app.Application
import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.SkippedPlaceEntity
import mg.beef.app.core.data.database.TasteAnswerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class BeefDatabaseTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BeefDatabase::class.java)

    /** Part toujours de la version 1 : une version suivante sans migration fait échouer ce test. */
    @Test
    fun `la première base publiée s'ouvre avec la version actuelle, saisies en attente comprises`() {
        helper.createDatabase(BeefDatabase.NAME, 1).use {
            it.execSQL("INSERT INTO places VALUES ('p1', 'Un', NULL, 'bar', '[]', -12.28, 49.29)")
            it.execSQL("INSERT INTO meal_drafts VALUES ('c1', '{\"id\":\"m1\"}')")
            it.execSQL("INSERT INTO sync_state VALUES ('u1', 'k1', 0, 1)")
            it.execSQL(
                "INSERT INTO outbox (crewId, kind, subjectId, body, isReady) VALUES (NULL, 'ADD_PLACE', 'p1', '{}', 1)"
            )
        }
        val context: Context = RuntimeEnvironment.getApplication()

        val database = BeefDatabase.open(context)

        runBlocking {
            assertEquals("p1", database.outbox().next()?.subjectId)
            assertEquals("{\"id\":\"m1\"}", database.mealDrafts().ofCrew("c1").single().body)
            assertNull("Les commandes déjà ouvertes doivent arriver", database.syncState().current()?.cursor)
            assertEquals("Un", database.places().observePlaces().first().single().name)
        }
        database.close()
    }

    @Test
    fun `la deuxième base s'ouvre sans perdre une saisie et relit tout pour connaître les lieux de la communauté`() {
        helper.createDatabase(BeefDatabase.NAME, 2).use {
            it.execSQL(
                "INSERT INTO places (id, name, type, aliases, latitude, longitude) " +
                    "VALUES ('p1', 'Un', 'bar', '[]', -12.28, 49.29)"
            )
            it.execSQL("INSERT INTO meal_drafts (crewId, body) VALUES ('c1', '{\"id\":\"m1\"}')")
            it.execSQL("INSERT INTO rating_drafts VALUES ('m2', '{}')")
            it.execSQL("INSERT INTO sync_state VALUES ('u1', 'k1', 0, 1)")
            it.execSQL(
                "INSERT INTO outbox (crewId, kind, subjectId, body, isReady) VALUES (NULL, 'ADD_PLACE', 'p1', '{}', 1)"
            )
        }

        val database = BeefDatabase.open(RuntimeEnvironment.getApplication())

        runBlocking {
            assertEquals("p1", database.outbox().next()?.subjectId)
            assertEquals("{\"id\":\"m1\"}", database.mealDrafts().ofCrew("c1").single().body)
            assertEquals("{}", database.ratingDrafts.body("m2"))
            assertNull("Les étiquettes déjà passées doivent arriver", database.syncState().current()?.cursor)
            val place = database.places().observePlaces().first().single()
            assertEquals("Un" to false, place.name to (place.isHidden || place.isFromCommunity || place.isVerified))
        }
        database.close()
    }

    @Test
    fun `un plat déjà enregistré reste à chacun, et tout se relit pour connaître les partages`() {
        helper.createDatabase(BeefDatabase.NAME, 5).use {
            it.execSQL(
                "INSERT INTO meals (id, authorId, placeId, eatenAt, mode, proofType, isRevealed) " +
                    "VALUES ('m1', 'u1', 'p1', 0, 'on_site', 'photo', 0)"
            )
            it.execSQL("INSERT INTO meal_dish_eaters (mealId, menuItemId, userId) VALUES ('m1', 'd1', 'u1')")
            it.execSQL("INSERT INTO sync_state VALUES ('u1', 'k1', 0, 1)")
        }

        val database = BeefDatabase.open(RuntimeEnvironment.getApplication())

        runBlocking {
            assertEquals(emptyList<String>(), database.mealPages().dishesOf("m1", "u1").single().sharedWith)
            assertNull("Les partages déjà passés doivent arriver", database.syncState().current()?.cursor)
        }
        database.close()
    }

    @Test
    fun `la sixième base garde ses favoris et ses saisies, et relit tout pour connaître les goûts`() {
        helper.createDatabase(BeefDatabase.NAME, 6).use {
            it.execSQL("INSERT INTO favorites VALUES ('u1', 'p1')")
            it.execSQL("INSERT INTO sync_state VALUES ('u1', 'k1', 0, 1)")
            it.execSQL(
                "INSERT INTO outbox (crewId, kind, subjectId, body, isReady) VALUES (NULL, 'ADD_PLACE', 'p2', '{}', 1)"
            )
        }

        val database = BeefDatabase.open(RuntimeEnvironment.getApplication())

        runBlocking {
            assertEquals("p1", database.places().observeFavorites().first().single().placeId)
            assertEquals("p2", database.outbox().next()?.subjectId)
            assertNull("Les goûts déjà donnés doivent arriver", database.syncState().current()?.cursor)
            database.tastes.insertAnswers(listOf(TasteAnswerEntity("u1", "pork", "never")))
            assertEquals("pork", database.tastes.answers().single().family)
            assertEquals(emptyList<SkippedPlaceEntity>(), database.skippedPlaces.all())
        }
        database.close()
    }
}
