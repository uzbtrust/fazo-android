package uz.fazo.task

import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.net.toUri

/**
 * New windows from the page (`target=_blank`, `window.open`).
 *
 * Every new window gets a temporary, invisible WebView. Its first real navigation decides what it becomes:
 * another origin (or mailto:, tel:, tg:, t.me …) is handed to the system and the temporary view is thrown away —
 * the page that opened it stays exactly as it was; this also covers `window.open(url, "_blank", "noopener")` after an
 * `await` and `window.open("")` followed by `tab.location = url`. A Fazo address opens in the in-app viewer: a
 * full-screen page with a close button over the app (no bridge there), closed with Back or ✕.
 */
class Popups(
    private val host: Host,
    private val viewer: View,
    private val frame: FrameLayout,
    private val title: TextView,
) {
    interface Host {
        val site: Site
        fun configure(web: WebView, popup: Boolean)
        fun openExternal(uri: Uri)
        fun startDownload(url: String, contentDisposition: String?, mimeType: String?)
        fun onViewerChanged()
    }

    private val main = Handler(Looper.getMainLooper())
    private val pending = mutableSetOf<WebView>()
    private var shown: WebView? = null

    val isShowing get() = shown != null

    fun create(resultMsg: Message): Boolean {
        val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
        val popup = WebView(frame.context)
        host.configure(popup, popup = true)
        popup.webViewClient = Client(popup)
        popup.webChromeClient = Chrome()
        popup.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            host.startDownload(url, contentDisposition, mimeType)
            if (popup !== shown) discard(popup)
        }
        pending += popup
        // A window that never navigates (window.open("") and nothing else) is dropped after a minute.
        main.postDelayed({ if (popup in pending) discard(popup) }, 60_000)
        transport.webView = popup
        resultMsg.sendToTarget()
        return true
    }

    /** Back in the viewer: its own history first, then close it. */
    fun back(): Boolean {
        val web = shown ?: return false
        if (web.canGoBack()) web.goBack() else close()
        return true
    }

    fun close() {
        val web = shown ?: return
        shown = null
        viewer.visibility = View.GONE
        frame.removeView(web)
        web.destroy()
        host.onViewerChanged()
    }

    fun destroyAll() {
        pending.toList().forEach(::discard)
        close()
    }

    private fun show(web: WebView) {
        if (shown === web) return
        pending -= web
        shown?.let { old ->
            frame.removeView(old)
            old.destroy()
        }
        shown = web
        title.text = ""
        (web.parent as? ViewGroup)?.removeView(web)
        frame.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        viewer.visibility = View.VISIBLE
        host.onViewerChanged()
    }

    private fun discard(web: WebView) {
        pending -= web
        if (web === shown) {
            close()
            return
        }
        main.post { web.destroy() }
    }

    private inner class Client(private val web: WebView) : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) return false
            return when (host.site.route(request.url.toString())) {
                Route.INSIDE -> false
                Route.EXTERNAL -> {
                    host.openExternal(request.url)
                    if (web !== shown) discard(web)
                    true
                }
                Route.BLOCK -> {
                    if (web !== shown) discard(web)
                    true
                }
            }
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            if (url == "about:blank") return
            when (host.site.route(url)) {
                // Shown only once a page really starts: a download (attachment) never becomes a blank viewer.
                Route.INSIDE -> show(web)
                // Some WebView versions do not ask shouldOverrideUrlLoading about a new window's first address.
                Route.EXTERNAL -> {
                    view.stopLoading()
                    host.openExternal(url.toUri())
                    if (web !== shown) discard(web)
                }
                Route.BLOCK -> {
                    view.stopLoading()
                    if (web !== shown) discard(web)
                }
            }
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            discard(web)
            return true
        }
    }

    private inner class Chrome : WebChromeClient() {
        override fun onCloseWindow(window: WebView) {
            discard(window)
        }

        override fun onReceivedTitle(view: WebView, title: String?) {
            if (view === shown) this@Popups.title.text = title.orEmpty()
        }
    }
}
