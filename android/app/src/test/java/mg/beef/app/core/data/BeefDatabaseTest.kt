package mg.beef.app.core.data

import android.app.Application
import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.database.BeefDatabase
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
}
