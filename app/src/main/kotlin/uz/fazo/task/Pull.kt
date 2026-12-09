package uz.fazo.task

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.webkit.WebView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * The page's WebView, with one addition: it notices when the *page itself* is pulled down past its top edge.
 *
 * Chromium reports an overscroll to the view only after the touch has scrolled everything it could: an inner list
 * (chat, task list) first scrolls to its own top and, with `overscroll-behavior: contain`, never hands the gesture on.
 * So "pull to refresh" starts only when the whole page is at the top and the very first movement of a downward drag
 * already overscrolls — never while a list is being scrolled.
 */
class FazoWebView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : WebView(context, attrs) {

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downY = 0f
    private var lastY = 0f
    private var topAtDown = false

    /** The current downward drag began with the page at its top and overscrolled right away. */
    var pullReady = false
        private set

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.y
                lastY = event.y
                topAtDown = scrollY == 0
                pullReady = false
            }
            MotionEvent.ACTION_MOVE -> lastY = event.y
            MotionEvent.ACTION_POINTER_DOWN -> pullReady = false
        }
        return super.onTouchEvent(event)
    }

    override fun onOverScrolled(scrollX: Int, scrollY: Int, clampedX: Boolean, clampedY: Boolean) {
        super.onOverScrolled(scrollX, scrollY, clampedX, clampedY)
        val pulled = lastY - downY
        if (clampedY && scrollY == 0 && topAtDown && pulled > 0 && pulled <= slop * PULL_WINDOW) pullReady = true
    }

    private companion object {
        /** How far (in touch slops) the finger may travel before the page's own overscroll must have begun. */
        const val PULL_WINDOW = 6
    }
}

/** SwipeRefreshLayout that asks [FazoWebView.pullReady] instead of "can the WebView scroll up". */
class PullToRefresh @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : SwipeRefreshLayout(context, attrs) {

    var web: FazoWebView? = null
    private var deciding = false

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        // At ACTION_DOWN the layout only remembers where the finger started; it must not be refused then,
        // otherwise it would ignore the rest of the gesture.
        deciding = ev.actionMasked != MotionEvent.ACTION_DOWN
        return super.onInterceptTouchEvent(ev)
    }

    override fun canChildScrollUp(): Boolean {
        val w = web ?: return super.canChildScrollUp()
        if (w.scrollY > 0) return true
        return deciding && !w.pullReady
    }
}
