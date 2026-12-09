package uz.fazo.task

import java.util.Locale

/** `<input accept="…">` → MIME types for the system picker. */
object Accept {

    /**
     * MIME types for ACTION_GET_CONTENT. An empty list, a wildcard, or an extension the system does not know means
     * any file (better to show everything than to hide what the site accepts).
     */
    fun mimeTypes(accept: Array<String>?, mimeForExtension: (String) -> String?): List<String> {
        val parts = accept.orEmpty().flatMap { it.split(',') }.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return listOf(ANY)
        val result = LinkedHashSet<String>()
        for (part in parts) {
            when {
                part == ANY || part == "*" -> return listOf(ANY)
                part.startsWith(".") -> result += mimeForExtension(part.drop(1)) ?: return listOf(ANY)
                '/' in part -> result += part
                else -> return listOf(ANY)
            }
        }
        return result.toList()
    }

    fun acceptsImages(mimes: List<String>) = mimes.any { it == ANY || it.startsWith("image/") }

    fun acceptsVideo(mimes: List<String>) = mimes.any { it == ANY || it.startsWith("video/") }

    /** Capture straight from the camera only when the input asks for images or video alone. */
    fun captureKind(mimes: List<String>): String? = when {
        mimes.isNotEmpty() && mimes.all { it.startsWith("image/") } -> "image"
        mimes.isNotEmpty() && mimes.all { it.startsWith("video/") } -> "video"
        mimes == listOf(ANY) -> "image"
        else -> null
    }

    const val ANY = "*/*"
}
