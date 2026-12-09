package uz.fazo.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageBackTest {
    @Test
    fun parsesTheProbeAnswer() {
        assertEquals(2, PageBack.openLayers("2"))
        assertEquals(0, PageBack.openLayers("0"))
        assertEquals(0, PageBack.openLayers("null"))
        assertEquals(0, PageBack.openLayers(null))
        assertEquals(0, PageBack.openLayers("-1"))
        assertEquals(0, PageBack.openLayers("\"x\""))
    }

    @Test
    fun scriptsLookForModalsAndMenus() {
        assertTrue(PageBack.PROBE.contains("dialog:modal"))
        assertTrue(PageBack.PROBE.contains("aria-expanded=true"))
        assertTrue(PageBack.CONFIRM.contains("requestClose"))
    }
}
