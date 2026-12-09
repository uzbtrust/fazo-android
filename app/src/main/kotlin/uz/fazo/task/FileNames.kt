package uz.fazo.task

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

/** File names for downloads: `Content-Disposition` (RFC 6266 / RFC 5987) first, then a safe file system name. */
object FileNames {

    private const val MAX_LENGTH = 120

    /** The name the server gave, or null. `filename*` (UTF-8, Uzbek letters) wins over plain `filename`. */
    fun fromContentDisposition(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val params = parameters(header)
        params["filename*"]?.let { extended -> decodeExtended(extended)?.let { return it } }
        return params["filename"]?.let(::repairLatin1)
    }

    /** A name that is safe in Downloads: no path parts, no control or reserved characters, bounded length. */
    fun sanitize(name: String?): String? {
        if (name == null) return null
        val base = name.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = buildString {
            for (c in base) append(if (c < ' ' || c == '\u007f' || c in "\\/:*?\"<>|") '_' else c)
        }.trim().trim('.').trim()
        if (cleaned.isEmpty()) return null
        if (cleaned.length <= MAX_LENGTH) return cleaned
        val dot = cleaned.lastIndexOf('.')
        val ext = if (dot > 0 && cleaned.length - dot <= 12) cleaned.substring(dot) else ""
        return cleaned.take(MAX_LENGTH - ext.length).trimEnd() + ext
    }

    private fun parameters(header: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        var i = header.indexOf(';')
        if (i < 0) return result
        while (i < header.length) {
            i++ // skip ';'
            val eq = header.indexOf('=', i)
            if (eq < 0) break
            val key = header.substring(i, eq).trim().lowercase()
            var j = eq + 1
            while (j < header.length && header[j] == ' ') j++
            val value: String
            if (j < header.length && header[j] == '"') {
                val sb = StringBuilder()
                j++
                while (j < header.length && header[j] != '"') {
                    if (header[j] == '\\' && j + 1 < header.length) j++
                    sb.append(header[j])
                    j++
                }
                value = sb.toString()
                val next = header.indexOf(';', j)
                i = if (next < 0) header.length else next
            } else {
                val next = header.indexOf(';', j)
                value = header.substring(j, if (next < 0) header.length else next).trim()
                i = if (next < 0) header.length else next
            }
            if (key.isNotEmpty() && key !in result) result[key] = value
        }
        return result
    }

    /** `UTF-8''%D0%A4ayl.pdf` → `Фayl.pdf`. */
    private fun decodeExtended(value: String): String? {
        val first = value.indexOf('\'')
        val second = if (first >= 0) value.indexOf('\'', first + 1) else -1
        if (first < 0 || second < 0) return null
        val charset = try {
            Charset.forName(value.substring(0, first).trim().ifEmpty { "UTF-8" })
        } catch (_: Exception) {
            return null
        }
        val bytes = ByteArrayOutputStream()
        val encoded = value.substring(second + 1)
        var k = 0
        while (k < encoded.length) {
            val c = encoded[k]
            if (c == '%' && k + 2 < encoded.length) {
                val hex = encoded.substring(k + 1, k + 3).toIntOrNull(16) ?: return null
                bytes.write(hex)
                k += 3
            } else {
                bytes.write(c.code and 0xff)
                k++
            }
        }
        return strictDecode(bytes.toByteArray(), charset)?.takeIf { it.isNotBlank() }
    }

    /** Header values arrive as ISO-8859-1; a server that sent raw UTF-8 in `filename="…"` is decoded back. */
    private fun repairLatin1(value: String): String {
        if (value.none { it.code in 0x80..0xff } || value.any { it.code > 0xff }) return value
        return strictDecode(value.toByteArray(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8) ?: value
    }

    private fun strictDecode(bytes: ByteArray, charset: Charset): String? = try {
        charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: CharacterCodingException) {
        null
    }
}
