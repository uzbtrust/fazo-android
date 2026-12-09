package uz.fazo.task

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.Insets
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * The whole app: one Activity with one WebView showing https://fazo-task.vercel.app.
 *
 * Rotation, dark-mode switches, the keyboard and window resizes are handled in place (manifest `configChanges`), so the
 * page is never reloaded by them. The system may still kill the process in the background; then the last Fazo address
 * is restored from the saved instance state.
 */
class MainActivity : ComponentActivity(), Popups.Host {

    private lateinit var prefs: SharedPreferences
    private lateinit var currentSite: Site
    override val site: Site get() = currentSite

    private lateinit var root: FrameLayout
    private lateinit var refresh: PullToRefresh
    private lateinit var web: FazoWebView
    private lateinit var offline: View
    private lateinit var retryButton: Button
    private lateinit var popups: Popups
    private lateinit var files: FileChooser
    private lateinit var downloads: Downloads
    private lateinit var updater: Updater
    private lateinit var userAgent: String

    private val main = Handler(Looper.getMainLooper())
    private var keepSplash = true
    private var dark = false
    private var webGone = false
    private var loadFailed = false
    private var failedUrl: String? = null
    private var lastUrl: String? = null
    private var dailyCheckScheduled = false
    private var pendingMic: PermissionRequest? = null
    private var watchingNetwork = false

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val request = pendingMic ?: return@registerForActivityResult
        pendingMic = null
        if (granted) {
            request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
        } else {
            request.deny()
            toast(getString(R.string.mic_denied))
        }
    }

    // Debug builds only: a dev server on the local network needs Android 17's local network permission.
    private val localNetwork = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && !webGone) web.reload()
    }

    /**
     * Back: viewer → an open sheet, form or menu on the page (closed like Escape, see [PageBack]) → page history → app to the
     * background (never finished, so the page stays as it is). The keyboard is hidden by the system before this runs.
     */
    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            when {
                popups.back() -> Unit
                failedUrl != null || webGone -> moveTaskToBack(true)
                backProbe != null -> Unit // the page is being asked already (at most BACK_PROBE_MS)
                else -> closeDialogOrGoBack()
            }
        }
    }
    private var backProbe: Runnable? = null

    private val retryRunnable = Runnable { retry() }

    /** Asks the page for an open sheet, form or menu; answers later than [BACK_PROBE_MS] count as "none". */
    private fun closeDialogOrGoBack() {
        val timeout = Runnable {
            backProbe = null
            historyBackOrBackground()
        }
        backProbe = timeout
        main.postDelayed(timeout, BACK_PROBE_MS)
        web.evaluateJavascript(PageBack.PROBE) { result ->
            if (backProbe !== timeout) return@evaluateJavascript // too late: Back already went on
            backProbe = null
            main.removeCallbacks(timeout)
            if (webGone) return@evaluateJavascript
            if (PageBack.openLayers(result) > 0) pressEscape() else historyBackOrBackground()
        }
    }

    private fun historyBackOrBackground() {
        if (!webGone && failedUrl == null && web.canGoBack()) web.goBack() else moveTaskToBack(true)
    }

    /** A real Escape key press in the WebView; if it does not reach the page, the topmost dialog is asked to close. */
    private fun pressEscape() {
        val now = SystemClock.uptimeMillis()
        web.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE, 0))
        web.dispatchKeyEvent(KeyEvent(now, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE, 0))
        main.postDelayed({
            if (!webGone) {
                web.evaluateJavascript(PageBack.CONFIRM) { how ->
                    if (BuildConfig.DEBUG) android.util.Log.d("Fazo", "back closed a dialog via $how")
                }
            }
        }, ESCAPE_CHECK_MS)
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            main.post { if (failedUrl != null) scheduleRetry(RETRY_AFTER_NETWORK_MS) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { keepSplash }
        main.postDelayed({ keepSplash = false }, SPLASH_MAX_MS)

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val home = homeUrl()
        currentSite = Site(home, if (home == BuildConfig.HOME_URL) emptyList() else listOf(BuildConfig.HOME_URL))
        userAgent = WebSettings.getDefaultUserAgent(this) + " FazoMobile/" + BuildConfig.VERSION_NAME
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)

        files = FileChooser(this)
        downloads = Downloads(this) { userAgent }

        setContentView(R.layout.activity_main)
        root = findViewById(R.id.root)
        refresh = findViewById(R.id.refresh)
        web = findViewById(R.id.web)
        offline = findViewById(R.id.offline)
        retryButton = findViewById(R.id.retry)
        popups = Popups(this, findViewById(R.id.viewer), findViewById(R.id.viewer_frame), findViewById(R.id.viewer_title))
        findViewById<ImageButton>(R.id.viewer_close).setOnClickListener { popups.close() }
        retryButton.setOnClickListener { retry() }

        // Edge-to-edge: the content sits inside the system bars, display cutouts and the keyboard; the strips behind the
        // bars take the page's background colour. The WebView gets those insets zeroed, so the page never pads twice.
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val types = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            val bars = insets.getInsets(types)
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.Builder(insets)
                .setInsets(types, Insets.NONE)
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.NONE)
                .build()
        }

        configure(web, popup = false)
        applyTheme(storedDark())
        refresh.web = web
        refresh.setColorSchemeColors(BLUE)
        refresh.setOnRefreshListener { if (!webGone) web.reload() }

        Bridge(
            BuildConfig.VERSION_NAME,
            onTheme = ::onSiteTheme,
            onCheckUpdate = { reply -> updater.check { release -> reply(release != null, release?.version) } },
        ).install(web, site)
        web.webViewClient = MainClient()
        web.webChromeClient = MainChrome()
        web.setDownloadListener { url, _, contentDisposition, mimeType, _ -> downloads.start(url, contentDisposition, mimeType) }

        updater = Updater(this, prefs, userAgent) { url -> openExternal(url.toUri()) }
        onBackPressedDispatcher.addCallback(this, back)

        val restored = savedInstanceState?.getString(STATE_URL)?.takeIf(site::isInside)
        web.loadUrl(restored ?: linkFrom(intent) ?: home)
        files.cleanUp()
        if (BuildConfig.DEBUG) askLocalNetwork(home)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val link = linkFrom(intent) ?: return
        popups.close()
        if (!webGone) web.loadUrl(link)
    }

    override fun onStart() {
        super.onStart()
        if (!webGone) web.resumeTimers()
        watchNetwork(true)
    }

    override fun onResume() {
        super.onResume()
        if (!webGone) web.onResume()
    }

    override fun onPause() {
        if (!webGone) web.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onStop() {
        watchNetwork(false)
        CookieManager.getInstance().flush()
        if (!webGone) web.pauseTimers()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val url = lastUrl ?: if (webGone) null else web.url
        if (url != null && site.isInside(url)) outState.putString(STATE_URL, url)
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        popups.destroyAll()
        updater.dispose()
        if (!webGone) {
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
            webGone = true
        }
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // A dark-mode switch: follow it unless the site chose a theme of its own (it reports again via theme()).
        // Posted: the window re-applies the theme's own bar appearance after this callback.
        main.post { applyTheme(storedDark()) }
    }

    // ---- WebView setup -----------------------------------------------------------------------------------------

    @SuppressLint("SetJavaScriptEnabled")
    override fun configure(web: WebView, popup: Boolean) {
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(false)
            // The main page opens windows (handled by Popups); the viewer keeps everything in itself.
            setSupportMultipleWindows(!popup)
            javaScriptCanOpenWindowsAutomatically = !popup
            // Pinch zoom only in the viewer (images, documents); the app itself behaves like an app.
            builtInZoomControls = popup
            displayZoomControls = false
            userAgentString = userAgent
        }
        web.setBackgroundColor(background(dark))
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
    }

    private inner class MainClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) return false
            return when (site.route(request.url.toString())) {
                Route.INSIDE -> false
                Route.EXTERNAL -> {
                    openExternal(request.url)
                    true
                }
                Route.BLOCK -> true
            }
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            loadFailed = false
            if (site.isInside(url)) lastUrl = url
        }

        override fun onPageCommitVisible(view: WebView, url: String) {
            if (!loadFailed) {
                hideOffline()
                keepSplash = false
            }
        }

        override fun onPageFinished(view: WebView, url: String) {
            refresh.isRefreshing = false
            retryButton.isEnabled = true
            if (!loadFailed) {
                hideOffline()
                keepSplash = false
                if (!dailyCheckScheduled) {
                    dailyCheckScheduled = true
                    main.postDelayed({ updater.checkDaily() }, UPDATE_CHECK_DELAY_MS)
                }
            }
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
            if (site.isInside(url)) lastUrl = url
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (!request.isForMainFrame) return
            loadFailed = true
            refresh.isRefreshing = false
            retryButton.isEnabled = true
            showOffline(request.url.toString())
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            // The page's renderer died (usually killed for memory in the background). Start again with a fresh view;
            // the last address survives in the saved state.
            if (view === web && !webGone) {
                webGone = true
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
                recreate()
            }
            return true
        }
    }

    private inner class MainChrome : WebChromeClient() {
        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean =
            popups.create(resultMsg)

        override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean =
            files.open(callback, params)

        override fun onPermissionRequest(request: PermissionRequest) {
            val audio = PermissionRequest.RESOURCE_AUDIO_CAPTURE
            // Microphone only, and only for the app's own origin (voice notes). Camera, MIDI, protected media: no.
            if (request.resources.toSet() != setOf(audio) || !site.isInside(request.origin.toString())) {
                request.deny()
                return
            }
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                request.grant(arrayOf(audio))
            } else {
                pendingMic?.deny()
                pendingMic = request
                micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        override fun onPermissionRequestCanceled(request: PermissionRequest) {
            if (pendingMic === request) pendingMic = null
        }

        override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
            callback.invoke(origin, false, false)
        }
    }

    // ---- Popups.Host -------------------------------------------------------------------------------------------

    override fun openExternal(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast(getString(R.string.no_app))
        } catch (_: SecurityException) {
            toast(getString(R.string.no_app))
        }
    }

    override fun startDownload(url: String, contentDisposition: String?, mimeType: String?) =
        downloads.start(url, contentDisposition, mimeType)

    override fun onViewerChanged() {
        refresh.isEnabled = !popups.isShowing
    }

    // ---- Theme -------------------------------------------------------------------------------------------------

    /** `fazoDesktop.theme(mode)`: bars, backgrounds and the next splash screen follow the site's theme. */
    private fun onSiteTheme(isDark: Boolean) {
        // The same as the system: the site follows the system theme (or happens to match it) — keep following it.
        val stored = if (isDark == systemDark()) THEME_SYSTEM else if (isDark) THEME_DARK else THEME_LIGHT
        if (prefs.getString(KEY_THEME, THEME_SYSTEM) != stored) {
            prefs.edit { putString(KEY_THEME, stored) }
            rememberSplash(stored)
        }
        if (isDark != dark) applyTheme(isDark)
    }

    private fun storedDark(): Boolean = when (prefs.getString(KEY_THEME, THEME_SYSTEM)) {
        THEME_DARK -> true
        THEME_LIGHT -> false
        else -> systemDark()
    }

    private fun systemDark() =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun applyTheme(isDark: Boolean) {
        dark = isDark
        val bg = background(isDark)
        root.setBackgroundColor(bg)
        if (!webGone) web.setBackgroundColor(bg)
        val bars = if (isDark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)

        val primary = if (isDark) 0xFFF5F5F7.toInt() else 0xFF1D1D1F.toInt()
        val secondary = if (isDark) 0xFF98989D.toInt() else 0xFF6E6E73.toInt()
        findViewById<TextView>(R.id.offline_title).setTextColor(primary)
        findViewById<TextView>(R.id.offline_text).setTextColor(secondary)
        findViewById<ImageView>(R.id.offline_icon).setColorFilter(secondary)
        findViewById<View>(R.id.viewer).setBackgroundColor(bg)
        findViewById<TextView>(R.id.viewer_title).setTextColor(primary)
        findViewById<ImageButton>(R.id.viewer_close).setColorFilter(primary)
        findViewById<View>(R.id.viewer_divider).setBackgroundColor(if (isDark) 0x33FFFFFF else 0x1F000000)
        refresh.setProgressBackgroundColorSchemeColor(if (isDark) 0xFF2C2C2E.toInt() else Color.WHITE)
    }

    /** Android 13+: the splash screen of the next launch uses the site's theme as well. */
    private fun rememberSplash(stored: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val theme = when (stored) {
            THEME_DARK -> R.style.Theme_Fazo_Starting_Dark
            THEME_LIGHT -> R.style.Theme_Fazo_Starting_Light
            else -> R.style.Theme_Fazo_Starting
        }
        try {
            splashScreen.setSplashScreenTheme(theme)
        } catch (_: Exception) {
            // Not worth failing for.
        }
    }

    // ---- Offline -----------------------------------------------------------------------------------------------

    private fun showOffline(url: String) {
        failedUrl = url
        offline.visibility = View.VISIBLE
        refresh.visibility = View.INVISIBLE
        keepSplash = false
    }

    private fun hideOffline() {
        if (failedUrl == null && offline.visibility != View.VISIBLE) return
        failedUrl = null
        main.removeCallbacks(retryRunnable)
        offline.visibility = View.GONE
        refresh.visibility = View.VISIBLE
    }

    private fun retry() {
        val url = failedUrl ?: return
        if (webGone) return
        retryButton.isEnabled = false
        web.loadUrl(url)
    }

    private fun scheduleRetry(delay: Long) {
        main.removeCallbacks(retryRunnable)
        main.postDelayed(retryRunnable, delay)
    }

    /** While the app is visible: when a network comes back and the offline screen is up, try again by itself. */
    private fun watchNetwork(on: Boolean) {
        if (on == watchingNetwork) return
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        try {
            if (on) cm.registerDefaultNetworkCallback(networkCallback) else cm.unregisterNetworkCallback(networkCallback)
            watchingNetwork = on
        } catch (_: Exception) {
            watchingNetwork = false
        }
    }

    // ---- Start address -----------------------------------------------------------------------------------------

    /** An App Link (or any VIEW intent) to a Fazo address opens that address. */
    private fun linkFrom(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        return intent.dataString?.takeIf(site::isInside)
    }

    /**
     * The site address. Debug builds only: `adb shell am start -n uz.fazo.task.debug/uz.fazo.task.MainActivity
     * --es dev_url http://10.0.2.2:3400/` points the app at a dev server (remembered; `--es dev_url prod` resets it).
     * Release builds never read it.
     */
    private fun homeUrl(): String {
        if (!BuildConfig.DEBUG) return BuildConfig.HOME_URL
        intent?.getStringExtra(EXTRA_DEV_URL)?.let { value ->
            prefs.edit { if (value.isBlank() || value == "prod") remove(KEY_DEV_URL) else putString(KEY_DEV_URL, value.trim()) }
        }
        return prefs.getString(KEY_DEV_URL, null)?.takeIf { Site.originOf(it) != null } ?: BuildConfig.HOME_URL
    }

    private fun askLocalNetwork(home: String) {
        if (Build.VERSION.SDK_INT < 37) return
        val host = home.toUri().host ?: return
        val local = host.startsWith("10.") || host.startsWith("192.168.") || host.endsWith(".local") ||
            Regex("""^172\.(1[6-9]|2\d|3[01])\.""").containsMatchIn(host)
        if (!local || ContextCompat.checkSelfPermission(this, PERMISSION_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED) return
        localNetwork.launch(PERMISSION_LOCAL_NETWORK)
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private companion object {
        const val PREFS = "fazo"
        const val KEY_THEME = "theme"
        const val KEY_DEV_URL = "dev_url"
        const val EXTRA_DEV_URL = "dev_url"
        const val STATE_URL = "fazo:url"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        const val PERMISSION_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
        const val SPLASH_MAX_MS = 4_000L
        const val RETRY_AFTER_NETWORK_MS = 800L
        const val UPDATE_CHECK_DELAY_MS = 3_000L
        const val BLUE = 0xFF0071E3.toInt()
        const val BACK_PROBE_MS = 400L
        const val ESCAPE_CHECK_MS = 300L

        /** The site's `theme-color`: white in light mode, black in dark mode. */
        fun background(dark: Boolean) = if (dark) Color.BLACK else Color.WHITE
    }
}
