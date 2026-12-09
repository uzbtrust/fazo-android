package uz.fazo.task

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BridgeScriptTest {
    @Test
    fun scriptCarriesTheContract() {
        val js = Bridge.script("1.2.3")
        assertTrue(js.contains("version: \"1.2.3\""))
        assertTrue(js.contains("platform: \"android\""))
        assertTrue(js.contains("fullscreen: false"))
        for (name in listOf("badge", "notify", "theme", "autostart", "setAutostart", "checkUpdate")) {
            assertTrue(name, js.contains("$name: function"))
        }
        assertTrue(js.contains("new Event(\"fazo-desktop\")"))
        assertTrue(js.contains("window.top !== window"))
        assertFalse(js.contains("\$"))
    }

    @Test
    fun versionIsQuotedSafely() {
        assertTrue(Bridge.script("1\"; alert(1); \"").contains("version: \"1\\\"; alert(1); \\\"\""))
    }
}
