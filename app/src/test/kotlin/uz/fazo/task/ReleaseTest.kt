package uz.fazo.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseTest {
    private val json = """{"version":"1.0.1","versionCode":2,"url":"https://github.com/uzbtrust/fazo-android/releases/latest/download/Fazo.apk"}"""

    @Test
    fun parsesVersionJson() {
        val r = Release.parse(json)!!
        assertEquals("1.0.1", r.version)
        assertEquals(2, r.versionCode)
        assertEquals("https://github.com/uzbtrust/fazo-android/releases/latest/download/Fazo.apk", r.url)
    }

    @Test
    fun newerOnlyByVersionCode() {
        val r = Release.parse(json)
        assertEquals(r, Release.newer(r, 1))
        assertNull(Release.newer(r, 2))
        assertNull(Release.newer(r, 3))
        assertNull(Release.newer(null, 1))
    }

    @Test
    fun rejectsBadInput() {
        assertNull(Release.parse(null))
        assertNull(Release.parse(""))
        assertNull(Release.parse("<html>"))
        assertNull(Release.parse("""{"version":"1.0.1","versionCode":2,"url":"http://example.com/x.apk"}"""))
        assertNull(Release.parse("""{"version":"1.0.1","versionCode":0,"url":"https://example.com/x.apk"}"""))
        assertNull(Release.parse("""{"version":"<script>","versionCode":2,"url":"https://example.com/x.apk"}"""))
    }
}
