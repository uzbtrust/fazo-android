package uz.fazo.task

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.webkit.ValueCallback
import android.webkit.WebChromeClient.FileChooserParams
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * `<input type="file">`: the system file picker (several files where the input has `multiple`), with the camera
 * offered next to it for inputs that take images or video; `capture` opens the camera directly. Photos are written to
 * the app's cache through a FileProvider, so no camera or storage permission is needed.
 */
class FileChooser(private val activity: ComponentActivity) {

    private var callback: ValueCallback<Array<Uri>>? = null
    private var captured: File? = null

    private val launcher = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        deliver(result.resultCode, result.data)
    }

    fun open(cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
        callback?.onReceiveValue(null)
        callback = cb
        captured = null
        val mimes = Accept.mimeTypes(params.acceptTypes) { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }

        if (params.isCaptureEnabled) {
            val direct = when (Accept.captureKind(mimes)) {
                "image" -> cameraIntent(MediaStore.ACTION_IMAGE_CAPTURE, "IMG", ".jpg")
                "video" -> cameraIntent(MediaStore.ACTION_VIDEO_CAPTURE, "VID", ".mp4")
                else -> null
            }
            if (direct != null && launch(direct)) return true
            captured = null
        }

        val pick = Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE)
        pick.type = if (mimes.size == 1) mimes[0] else Accept.ANY
        if (mimes.size > 1) pick.putExtra(Intent.EXTRA_MIME_TYPES, mimes.toTypedArray())
        if (params.mode == FileChooserParams.MODE_OPEN_MULTIPLE) pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)

        val extra = when {
            Accept.acceptsImages(mimes) -> cameraIntent(MediaStore.ACTION_IMAGE_CAPTURE, "IMG", ".jpg")
            Accept.acceptsVideo(mimes) -> cameraIntent(MediaStore.ACTION_VIDEO_CAPTURE, "VID", ".mp4")
            else -> null
        }
        val chooser = Intent.createChooser(pick, activity.getString(R.string.file_chooser_title))
        if (extra != null) chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(extra))
        if (!launch(chooser)) {
            deliver(Activity.RESULT_CANCELED, null)
        }
        return true
    }

    private fun launch(intent: Intent): Boolean = try {
        launcher.launch(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    /** A camera intent that writes into the app cache, or null when the device has no camera app. */
    private fun cameraIntent(action: String, prefix: String, suffix: String): Intent? {
        val intent = Intent(action)
        if (intent.resolveActivity(activity.packageManager) == null) return null
        return try {
            val dir = File(activity.cacheDir, CAPTURE_DIR).apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
            val file = File(dir, "${prefix}_$stamp$suffix")
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.files", file)
            captured = file
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
                .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .also { it.clipData = ClipData.newRawUri("", uri) }
        } catch (_: Exception) {
            null
        }
    }

    private fun deliver(resultCode: Int, data: Intent?) {
        val cb = callback ?: return
        callback = null
        if (resultCode != Activity.RESULT_OK) {
            cb.onReceiveValue(null)
            return
        }
        val picked = buildList {
            val clip = data?.clipData
            if (clip != null) for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let(::add)
            if (isEmpty()) data?.data?.let(::add)
        }
        val photo = captured?.takeIf { it.length() > 0 }
        val uris = when {
            picked.isNotEmpty() -> picked
            photo != null -> listOf(FileProvider.getUriForFile(activity, "${activity.packageName}.files", photo))
            else -> emptyList()
        }
        cb.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    /** Deletes camera files older than a day (they were uploaded long ago). */
    fun cleanUp() {
        val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
        File(activity.cacheDir, CAPTURE_DIR).listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
    }

    private companion object {
        const val CAPTURE_DIR = "captures"
    }
}
