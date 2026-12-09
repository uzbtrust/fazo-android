package uz.fazo.task

import android.net.Uri
import android.webkit.WebView
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

/**
 * `window.fazoDesktop` — the contract shared with the desktop shell and the site (README → «Bridge»).
 *
 * The object is defined by a document-start script that runs only in main-frame documents of the app's origins
 * (`WebViewCompat.addDocumentStartJavaScript`, origin-scoped). It talks to the app through one origin-scoped
 * WebMessageListener object; the app answers only `theme` and `checkUpdate`, only from the main frame of those origins.
 * Nothing else is exposed.
 */
class Bridge(
    private val version: String,
    private val onTheme: (dark: Boolean) -> Unit,
    private val onCheckUpdate: (reply: (available: Boolean, version: String?) -> Unit) -> Unit,
) {
    private lateinit var site: Site

    /** Installs the bridge on [web] for [site]'s origins. Returns false when this WebView is too old for it. */
    fun install(web: WebView, site: Site): Boolean {
        this.site = site
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return false
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return false
        WebViewCompat.addWebMessageListener(web, CHANNEL, site.origins, ::onMessage)
        WebViewCompat.addDocumentStartJavaScript(web, script(version), site.origins)
        return true
    }

    @Suppress("UNUSED_PARAMETER")
    private fun onMessage(view: WebView, message: WebMessageCompat, sourceOrigin: Uri, isMainFrame: Boolean, reply: JavaScriptReplyProxy) {
        if (!isMainFrame || !site.isInside(sourceOrigin.toString())) return
        val data = message.data ?: return
        if (data.length > 1024) return
        val o = try {
            JSONObject(data)
        } catch (_: Exception) {
            return
        }
        when (o.optString("cmd")) {
            "theme" -> when (o.optString("arg")) {
                "dark" -> onTheme(true)
                "light" -> onTheme(false)
            }
            "checkUpdate" -> {
                val id = o.optInt("id", -1)
                if (id < 0) return
                onCheckUpdate { available, newVersion ->
                    val value = JSONObject().put("available", available)
                    if (available && newVersion != null) value.put("version", newVersion)
                    try {
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                            reply.postMessage(JSONObject().put("id", id).put("value", value).toString())
                        }
                    } catch (_: Exception) {
                        // The page went away in the meantime.
                    }
                }
            }
        }
    }

    companion object {
        /** Name of the WebMessageListener object; the bridge script takes it off `window` before the page runs. */
        const val CHANNEL = "__fazoAndroidChannel"

        fun script(version: String): String = """
(function () {
  "use strict";
  if (window.top !== window || window.fazoDesktop) return;
  var channel = window.$CHANNEL;
  try { delete window.$CHANNEL; } catch (e) {}
  if (!channel || typeof channel.postMessage !== "function") return;
  var seq = 0, waiting = {};
  channel.onmessage = function (event) {
    try {
      var m = JSON.parse(event.data), done = waiting[m.id];
      if (done) { delete waiting[m.id]; done(m.value); }
    } catch (e) {}
  };
  function send(cmd, arg) {
    try { channel.postMessage(JSON.stringify({ cmd: cmd, arg: arg })); } catch (e) {}
  }
  function ask(cmd, fallback) {
    return new Promise(function (resolve) {
      var id = ++seq, timer = setTimeout(function () { delete waiting[id]; resolve(fallback); }, 20000);
      waiting[id] = function (value) { clearTimeout(timer); resolve(value); };
      try { channel.postMessage(JSON.stringify({ id: id, cmd: cmd })); }
      catch (e) { clearTimeout(timer); delete waiting[id]; resolve(fallback); }
    });
  }
  var app = {
    version: ${JSONObject.quote(version)},
    platform: "android",
    fullscreen: false,
    badge: function (count) {},
    notify: function (title, body) {},
    theme: function (mode) { if (mode === "light" || mode === "dark") send("theme", mode); },
    autostart: function () { return Promise.resolve(false); },
    setAutostart: function (on) { return Promise.resolve(false); },
    checkUpdate: function () {
      return ask("checkUpdate", { available: false }).then(function (v) {
        if (!v || v.available !== true) return { available: false };
        return typeof v.version === "string" ? { available: true, version: v.version } : { available: true };
      }, function () { return { available: false }; });
    }
  };
  Object.freeze(app);
  try {
    Object.defineProperty(window, "fazoDesktop", { value: app, enumerable: true, configurable: false, writable: false });
  } catch (e) { return; }
  var fired = false;
  function ready() {
    if (fired) return;
    fired = true;
    try { window.dispatchEvent(new Event("fazo-desktop")); } catch (e) {}
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", ready, { once: true });
  else setTimeout(ready, 0);
})();
""".trimIndent()
    }
}
