package me.kaegr.seldom.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExtraKeysTest {
    @Test
    fun parsesLatchLevels() {
        assertEquals(
            mapOf(
                Modifier.CONTROL to Latch.ONCE,
                Modifier.ALT to Latch.OFF,
                Modifier.SHIFT to Latch.LOCKED,
                Modifier.META to Latch.OFF,
            ),
            parseLatches("""{"Control":1,"Alt":0,"Shift":2,"Meta":0}"""),
        )
    }

    @Test
    fun rejectsMissingOrUnknownLevels() {
        assertNull(parseLatches("""{"Control":1,"Alt":0,"Shift":2}"""))
        assertNull(parseLatches("""{"Control":3,"Alt":0,"Shift":0,"Meta":0}"""))
        assertNull(parseLatches("""{"Control":"1","Alt":0,"Shift":0,"Meta":0}"""))
    }

    @Test
    fun rejectsMalformedMessages() {
        assertNull(parseLatches("not json"))
        assertNull(parseLatches("[1]"))
    }

    @Test
    fun scriptsQuoteTheirArguments() {
        assertEquals(
            """window.__seldomKeys && __seldomKeys.tap("Control")""",
            extraKeyScript(ExtraKey.Mod(Modifier.CONTROL)),
        )
        assertEquals(
            """window.__seldomKeys && __seldomKeys.press("ArrowLeft", "ArrowLeft")""",
            extraKeyScript(ExtraKey.Press("←", "ArrowLeft")),
        )
    }
}
