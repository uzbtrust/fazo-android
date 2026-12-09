package uz.fazo.task

import java.net.URI
import java.util.Locale

/** What the shell does with a navigation. */
enum class Route {
    /** Load inside the app (the Fazo origin). */
    INSIDE,

    /** Hand to the system: browser for other web sites, the matching app for mailto:, tel:, tg:, t.me … */
    EXTERNAL,

    /** Never load and never pass on (javascript:, file:, content:, data: … in the main frame). */
    BLOCK,
}

/**
 * The origins that belong to the app. Release builds: only https://fazo-task.vercel.app. Debug builds may add the dev
 * origin (README → «Ishlab chiqish»). Plain Kotlin, no Android types: covered by JVM unit tests.
 */
class Site(val home: String, extraOrigins: Collection<String> = emptyList()) {

    val origins: Set<String> = (listOf(home) + extraOrigins).mapNotNull(::originOf).toSet()

    fun isInside(url: String?): Boolean = url != null && originOf(url) in origins

    fun route(url: String): Route {
        val scheme = schemeOf(url) ?: return Route.BLOCK
        return when (scheme) {
            "http", "https" -> if (isInside(url)) Route.INSIDE else if (originOf(url) != null) Route.EXTERNAL else Route.BLOCK
            "about" -> Route.INSIDE
            in NEVER -> Route.BLOCK
            else -> Route.EXTERNAL
        }
    }

    companion object {
        private val NEVER = setOf("javascript", "file", "content", "data", "blob", "filesystem", "chrome", "android-app", "intent")

        fun schemeOf(url: String): String? {
            val colon = url.indexOf(':')
            if (colon <= 0) return null
            val scheme = url.substring(0, colon)
            if (!scheme.first().isLetter() || scheme.any { !(it.isLetterOrDigit() || it == '+' || it == '-' || it == '.') }) return null
            return scheme.lowercase(Locale.ROOT)
        }

        /** `scheme://host[:port]` (default port dropped, lower case) for http(s) URLs; null otherwise. */
        fun originOf(url: String): String? {
            val uri = try {
                URI(url.trim())
            } catch (_: Exception) {
                return null
            }
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "http" && scheme != "https") return null
            val host = uri.host?.lowercase(Locale.ROOT)?.trimEnd('.')?.takeIf { it.isNotEmpty() } ?: return null
            val defaultPort = if (scheme == "https") 443 else 80
            val port = uri.port.takeIf { it != -1 && it != defaultPort }
            return if (port == null) "$scheme://$host" else "$scheme://$host:$port"
        }
    }
}
