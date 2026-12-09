package uz.fazo.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileNamesTest {
    @Test
    fun extendedNameWins() {
        // What the site sends (lib/files.ts): an ASCII fallback plus the real UTF-8 name.
        val header = "attachment; filename=\"Hisobot_____.pdf\"; filename*=UTF-8''Hisobot%20o%E2%80%98quv%20yili.pdf"
        assertEquals("Hisobot o‘quv yili.pdf", FileNames.fromContentDisposition(header))
    }

    @Test
    fun plainAndQuotedNames() {
        assertEquals("a b.txt", FileNames.fromContentDisposition("attachment; filename=\"a b.txt\""))
        assertEquals("plain.txt", FileNames.fromContentDisposition("attachment; filename=plain.txt"))
        assertEquals("q\"uote.txt", FileNames.fromContentDisposition("attachment; filename=\"q\\\"uote.txt\""))
        assertEquals("semi;colon.txt", FileNames.fromContentDisposition("attachment; filename=\"semi;colon.txt\"; size=3"))
        assertNull(FileNames.fromContentDisposition("attachment"))
        assertNull(FileNames.fromContentDisposition(null))
    }

    @Test
    fun rawUtf8InLatin1HeaderIsRepaired() {
        val mangled = String("Ҳисобот.pdf".toByteArray(Charsets.UTF_8), Charsets.ISO_8859_1)
        assertEquals("Ҳисобот.pdf", FileNames.fromContentDisposition("attachment; filename=\"$mangled\""))
    }

    @Test
    fun brokenExtendedValueFallsBack() {
        assertEquals("ok.txt", FileNames.fromContentDisposition("attachment; filename*=UTF-8''%ZZ; filename=\"ok.txt\""))
    }

    @Test
    fun sanitize() {
        assertEquals("passwd", FileNames.sanitize("../../etc/passwd"))
        assertEquals("a_b_c.txt", FileNames.sanitize("a:b*c.txt"))
        assertEquals("x.pdf", FileNames.sanitize("C:\\Users\\x.pdf"))
        assertNull(FileNames.sanitize("..."))
        assertNull(FileNames.sanitize("   "))
        val long = "n".repeat(300) + ".docx"
        val safe = FileNames.sanitize(long)!!
        assertEquals(120, safe.length)
        assertEquals(".docx", safe.takeLast(5))
    }
}
