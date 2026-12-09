package uz.fazo.task

import org.json.JSONObject

/** One published shell build, as described by the release asset `version.json`. */
data class Release(val version: String, val versionCode: Int, val url: String) {

    companion object {
        private val VERSION = Regex("""\d+(\.\d+){0,3}""")

        /** Parses `version.json`; anything unexpected (or a non-https download link) is ignored. */
        fun parse(json: String?): Release? {
            if (json.isNullOrBlank() || json.length > 16_384) return null
            return try {
                val o = JSONObject(json)
                val version = o.optString("version")
                val code = o.optInt("versionCode", -1)
                val url = o.optString("url")
                if (!VERSION.matches(version) || code <= 0 || !url.startsWith("https://")) null else Release(version, code, url)
            } catch (_: Exception) {
                null
            }
        }

        /** The release, if it is newer than the running build. */
        fun newer(release: Release?, currentCode: Int): Release? = release?.takeIf { it.versionCode > currentCode }
    }
}
