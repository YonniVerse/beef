package mg.beef.app.feature.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class SwitchToTest {
    private val backStack = mutableListOf<NavKey>(MapKey)

    @Test
    fun `la carte reste au fond de la pile`() {
        backStack.switchTo(OutingsKey)
        backStack.switchTo(OutingsKey)

        assertEquals(listOf(MapKey, OutingsKey), backStack)
    }

    @Test
    fun `revenir à la carte vide la pile`() {
        backStack.switchTo(OutingsKey)
        backStack.switchTo(MapKey)

        assertEquals(listOf<NavKey>(MapKey), backStack)
    }
}
