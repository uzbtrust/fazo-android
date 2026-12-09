package uz.fazo.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AcceptTest {
    private val ext = mapOf("pdf" to "application/pdf", "png" to "image/png", "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    private fun mimes(vararg accept: String) = Accept.mimeTypes(arrayOf(*accept)) { ext[it] }

    @Test
    fun conversions() {
        assertEquals(listOf("*/*"), mimes())
        assertEquals(listOf("*/*"), mimes(""))
        assertEquals(listOf("image/*"), mimes("image/*"))
        assertEquals(listOf("image/*", "application/pdf"), mimes("image/*,.pdf"))
        assertEquals(listOf("image/*", "application/pdf"), mimes("image/*", ".PDF"))
        assertEquals(listOf("*/*"), mimes("image/*,.unknownext"))
        assertEquals(listOf("*/*"), mimes("*/*"))
    }

    @Test
    fun capture() {
        assertEquals("image", Accept.captureKind(listOf("image/*")))
        assertEquals("image", Accept.captureKind(listOf("image/png", "image/jpeg")))
        assertEquals("video", Accept.captureKind(listOf("video/*")))
        assertEquals("image", Accept.captureKind(listOf("*/*")))
        assertNull(Accept.captureKind(listOf("image/*", "application/pdf")))
    }
}
