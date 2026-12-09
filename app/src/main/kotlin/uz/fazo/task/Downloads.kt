package uz.fazo.task

import android.Manifest
import android.app.DownloadManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

/**
 * Files the site sends as downloads (`Content-Disposition: attachment`, e.g. `/api/files/<id>?download=1`) go to the
 * public Downloads folder through the system DownloadManager, with the WebView's session cookie. The system shows the
 * progress and a "download complete" notification (tapping it opens the file); the app itself needs no notification
 * permission for that.
 */
class Downloads(private val activity: ComponentActivity, private val userAgent: () -> String) {

    private var waiting: (() -> Unit)? = null

    // Android 8–9 only: writing to the public Downloads folder needs the storage permission.
    private val storage = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val job = waiting
        waiting = null
        if (granted) job?.invoke() else toast(activity.getString(R.string.download_needs_storage))
    }

    fun start(url: String, contentDisposition: String?, mimeType: String?) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            toast(activity.getString(R.string.download_failed))
            return
        }
        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase()?.takeIf { it.isNotEmpty() && it != "application/octet-stream" }
        val name = fileName(url, contentDisposition, mime)
        val job = { enqueue(url, name, mime) }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            waiting = job
            storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            job()
        }
    }

    private fun fileName(url: String, contentDisposition: String?, mime: String?): String {
        val fromHeader = FileNames.sanitize(FileNames.fromContentDisposition(contentDisposition))
        val name = fromHeader ?: FileNames.sanitize(URLUtil.guessFileName(url, contentDisposition, mime)) ?: "fayl"
        if (name.contains('.') || mime == null) return name
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
        return if (ext.isNullOrEmpty()) name else "$name.$ext"
    }

    private fun enqueue(url: String, name: String, mime: String?) {
        try {
            val request = DownloadManager.Request(url.toUri())
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                .addRequestHeader("User-Agent", userAgent())
            val type = mime ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
            if (type != null) request.setMimeType(type)
            CookieManager.getInstance().getCookie(url)?.let { request.addRequestHeader("Cookie", it) }
            activity.getSystemService(DownloadManager::class.java).enqueue(request)
            toast(activity.getString(R.string.download_started, name))
        } catch (_: Exception) {
            toast(activity.getString(R.string.download_failed))
        }
    }

    private fun toast(text: String) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()
}
