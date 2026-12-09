package uz.fazo.task

import android.app.Activity
import android.app.AlertDialog
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.core.content.edit
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Shell updates. Each GitHub release carries `version.json`; the app reads the newest one (at start, at most once a
 * day, and whenever the site calls `checkUpdate()`). When its versionCode is higher, a native dialog offers the APK,
 * which opens in the browser; the user installs it over the old app (same signing key, data kept). Failures are
 * silent.
 */
class Updater(
    private val activity: Activity,
    private val prefs: SharedPreferences,
    private val userAgent: String,
    private val openDownload: (String) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var dialog: AlertDialog? = null

    /** The daily check; does nothing if the last one was less than a day ago. */
    fun checkDaily() {
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(KEY_CHECKED, 0) in 0 until DAY) return
        prefs.edit { putLong(KEY_CHECKED, now) }
        check { }
    }

    /** Checks now; [done] gets the newer release (after its dialog was shown) or null. */
    fun check(done: (Release?) -> Unit) {
        io.execute {
            val release = Release.newer(Release.parse(fetch()), BuildConfig.VERSION_CODE)
            main.post {
                if (release != null) offer(release)
                done(release)
            }
        }
    }

    private fun fetch(): String? = try {
        val connection = URL(BuildConfig.UPDATE_URL).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = true
            connection.useCaches = false
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != 200) {
                null
            } else {
                connection.inputStream.use { stream -> String(stream.readNBytesCompat(16_384), Charsets.UTF_8) }
            }
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        null
    }

    private fun offer(release: Release) {
        if (activity.isFinishing || activity.isDestroyed || dialog?.isShowing == true) return
        dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.update_title)
            .setMessage(activity.getString(R.string.update_message, release.version))
            .setPositiveButton(R.string.update_download) { _, _ -> openDownload(release.url) }
            .setNegativeButton(R.string.update_later, null)
            .show()
    }

    fun dispose() {
        dialog?.dismiss()
        io.shutdownNow()
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (out.size() < limit) {
            val n = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private companion object {
        const val KEY_CHECKED = "update_checked_at"
        const val DAY = 24L * 60 * 60 * 1000
    }
}
