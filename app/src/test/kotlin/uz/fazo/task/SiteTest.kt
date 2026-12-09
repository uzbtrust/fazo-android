package uz.fazo.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteTest {
    private val site = Site("https://fazo-task.vercel.app/")

    @Test
    fun originOnlyMatchesTheFazoOrigin() {
        assertTrue(site.isInside("https://fazo-task.vercel.app/"))
        assertTrue(site.isInside("https://fazo-task.vercel.app/#vazifa=42"))
        assertTrue(site.isInside("https://FAZO-TASK.vercel.app:443/api/files/1?download=1"))
        assertFalse(site.isInside("http://fazo-task.vercel.app/"))
        assertFalse(site.isInside("https://fazo-task.vercel.app.evil.com/"))
        assertFalse(site.isInside("https://evil.com/?https://fazo-task.vercel.app/"))
        assertFalse(site.isInside("https://fazo-task.vercel.app:8443/"))
        assertFalse(site.isInside("https://user@evil.com/"))
        assertFalse(site.isInside(null))
    }

    @Test
    fun routes() {
        assertEquals(Route.INSIDE, site.route("https://fazo-task.vercel.app/login"))
        assertEquals(Route.EXTERNAL, site.route("https://accounts.google.com/o/oauth2/v2/auth?x=1"))
        assertEquals(Route.EXTERNAL, site.route("https://t.me/fazo_bot?start=abc"))
        assertEquals(Route.EXTERNAL, site.route("http://example.com/"))
        assertEquals(Route.EXTERNAL, site.route("mailto:someone@example.com"))
        assertEquals(Route.EXTERNAL, site.route("tel:+998901234567"))
        assertEquals(Route.EXTERNAL, site.route("tg://resolve?domain=telegram"))
        assertEquals(Route.INSIDE, site.route("about:blank"))
        assertEquals(Route.BLOCK, site.route("javascript:alert(1)"))
        assertEquals(Route.BLOCK, site.route("JavaScript:alert(1)"))
        assertEquals(Route.BLOCK, site.route("file:///sdcard/x"))
        assertEquals(Route.BLOCK, site.route("content://media/external/1"))
        assertEquals(Route.BLOCK, site.route("intent://scan/#Intent;scheme=zxing;end"))
        assertEquals(Route.BLOCK, site.route("data:text/html,hi"))
        assertEquals(Route.BLOCK, site.route("not a url"))
    }

    @Test
    fun debugDevOriginIsAddedNextToProduction() {
        val dev = Site("http://10.0.2.2:3400/", listOf("https://fazo-task.vercel.app/"))
        assertEquals(setOf("http://10.0.2.2:3400", "https://fazo-task.vercel.app"), dev.origins)
        assertTrue(dev.isInside("http://10.0.2.2:3400/second.html"))
        assertFalse(dev.isInside("http://10.0.2.2:3401/"))
        assertTrue(dev.isInside("https://fazo-task.vercel.app/"))
    }

    @Test
    fun originFormat() {
        assertEquals("https://fazo-task.vercel.app", Site.originOf("https://fazo-task.vercel.app/x?y#z"))
        assertEquals("http://127.0.0.1:3400", Site.originOf("http://127.0.0.1:3400/"))
        assertNull(Site.originOf("ftp://example.com/"))
        assertNull(Site.originOf("https:///nohost"))
    }
}
