package uz.fazo.task

/**
 * Back while the site shows a sheet or form. Every sheet on the site is a native `<dialog>` opened with `showModal()`,
 * and the site closes its layers on Escape in the right order (an open «…» menu first, then the sheet). So Back does
 * what a keyboard's Escape does:
 *
 * 1. [PROBE] asks the page how many layers are open: modal dialogs, plus open popup menus (a button with
 *    `aria-haspopup` and `aria-expanded="true"`, like the account menu in the header) — and notes whether the next
 *    keydown is an Escape;
 * 2. if any, the shell presses a real Escape key in the WebView (a trusted event: the dialog's own cancel path runs);
 * 3. [CONFIRM] runs a moment later: if that Escape never reached the page, the topmost dialog gets `requestClose()`
 *    (the same cancel → close path), so Back is never dead.
 *
 * Nothing open, no answer in time, or an older WebView without `:modal` → Back behaves as before.
 */
object PageBack {

    /** Number of open layers (0 when there are none or the WebView cannot tell). */
    const val PROBE = """(function () {
  try {
    var open = document.querySelectorAll("dialog:modal").length +
      document.querySelectorAll("[aria-haspopup][aria-expanded=true]").length;
    if (open) {
      window.__fazoBackEscape = 0;
      window.addEventListener("keydown", function seen(e) {
        if (e.key === "Escape") window.__fazoBackEscape = 1;
        window.removeEventListener("keydown", seen, true);
      }, true);
    }
    return open;
  } catch (e) { return 0; }
})()"""

    /** "escape" when the key arrived, "fallback" when the topmost dialog had to be asked to close, "none" otherwise. */
    const val CONFIRM = """(function () {
  try {
    var seen = window.__fazoBackEscape === 1;
    delete window.__fazoBackEscape;
    if (seen) return "escape";
    var open = document.querySelectorAll("dialog:modal"), top = open[open.length - 1];
    if (!top) return "none";
    if (typeof top.requestClose === "function") top.requestClose();
    else if (top.dispatchEvent(new Event("cancel", { cancelable: true }))) top.close();
    return "fallback";
  } catch (e) { return "error"; }
})()"""

    /** `evaluateJavascript` result → number of open layers. */
    fun openLayers(result: String?): Int = result?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
}
