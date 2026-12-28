package mg.beef.app.feature.session

import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionRulesTest {
    @Test
    fun `un code se lit avec espaces, tirets et minuscules`() {
        assertEquals("BEEF2345", InviteCode.parse(" beef-23 45 ")?.value)
        assertEquals("BEEF 2345", InviteCode.parse("BEEF2345")?.displayed)
    }

    @Test
    fun `un code se retrouve dans le lien, ou dans le message entier`() {
        val code = checkNotNull(InviteCode.parse("BEEF2345"))
        assertEquals(code, InviteCode.parse(code.link))
        assertEquals(code, InviteCode.parse("Rejoins « Bande » avec le code BEEF 2345, ou ouvre ${code.link}"))
        assertNull(InviteCode.parse("beef://rejoindre/AUTRE"))
    }

    @Test
    fun `un code trop court ou avec un signe ambigu est refusé`() {
        listOf("", "BEEF234", "BEEF23456", "BEEF2340", "BEEF234O", "BEEF2341", "BEEF234I", "BEEF234L")
            .forEach { assertNull(it, InviteCode.parse(it)) }
    }

    @Test
    fun `un nom de bande perd ses espaces en trop`() {
        assertEquals("Les trois faims", CrewName.parse("  Les  trois faims ")?.value)
    }

    @Test
    fun `un nom vide ou de plus de 40 caractères est refusé`() {
        assertNull(CrewName.parse("   "))
        assertNull(CrewName.parse("a".repeat(41)))
        assertEquals(40, CrewName.parse("a".repeat(40))?.value?.length)
    }
}
