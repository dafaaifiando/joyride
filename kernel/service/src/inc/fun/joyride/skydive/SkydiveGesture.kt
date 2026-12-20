package inc.`fun`.joyride.skydive

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.view.WindowInsets
import android.view.accessibility.AccessibilityWindowInfo
import android.os.SystemClock
import kotlin.math.hypot
import org.json.JSONObject

/** A continued stroke keeps one Android pointer down across separate commands. Main thread only. */
internal class SkydiveGesture(private val ax: SkydiveWindows, private val screen: Rect,
    private val overlay: SkydiveOverlays, private val holdLimitMs: Long) {
    private val main = Handler(Looper.getMainLooper())
    private var held: Touch? = null
    private var lastId = 0L
    private val density = ax.resources.displayMetrics.density
    private var running = false
    private var revision = 0L

    private inner class Touch(val id: Long, var x: Float, var y: Float) {
        var stroke = StrokeDescription(at(x, y), 0, 16, true)
        var pending = false
        var cancelled = false
        val expiry = Runnable { if (held === this) cancel() }

        fun send(done: (Boolean) -> Unit) {
            pending = true
            dispatch(stroke) { ok ->
                pending = false
                if (!ok) clear()
                if (cancelled && ok) release {}
                done(ok && !cancelled)
            }
        }

        fun clear() {
            main.removeCallbacks(expiry)
            if (held === this) held = null
        }

        fun release(done: (Boolean) -> Unit) {
            clear()
            // Only continue the original pointer. Never retry a failed release as a new tap.
            dispatch(stroke.continueStroke(at(x, y), 0, 1, false), done)
        }
    }

    fun cancel(id: Long? = null) {
        // A cancel may arrive before its down, or after a later gesture has begun.
        if (id != null) {
            if (id < lastId) return
            lastId = id
        }
        if (id == null) {
            revision++
            overlay.marks.show(null)
        }
        val touch = held ?: return
        if (touch.cancelled) return
        touch.cancelled = true
        main.removeCallbacks(touch.expiry)
        if (!touch.pending) touch.release {}
    }

    private fun at(x: Float, y: Float) = Path().apply { moveTo(x, y) }

    private fun area(): TouchArea? {
        val target = ax.target() ?: return null
        val window = ax.windows.firstOrNull { it.id == target.id && it.isFocused &&
            it.type == AccessibilityWindowInfo.TYPE_APPLICATION } ?: return null
        val bounds = Rect().also { window.getBoundsInScreen(it) }
        val bars = ax.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics
            .windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        if (!bounds.intersect(bars.left, bars.top, screen.right - bars.right, screen.bottom - bars.bottom)) return null
        // Avoid the input method even when the application draws under it.
        for (ime in ax.windows.filter { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }) {
            val rect = Rect().also { ime.getBoundsInScreen(it) }
            if (Rect.intersects(rect, bounds)) bounds.bottom = minOf(bounds.bottom, rect.top)
        }
        val margin = 10 * density
        return TouchArea(bounds.left + margin, bounds.top + margin, bounds.right - margin, bounds.bottom - margin)
    }

    fun auto(raw: String, code: String, expected: SkydiveWindows.Target, done: (Boolean) -> Unit) {
        if (held != null || running || ax.target() != expected || expected.editor != null ||
            expected.keyboard != null || expected.input != null) return done(false)
        val allowed = area() ?: return done(false)
        val frame = TouchArea(0f, 0f, screen.width() - 1f, screen.height() - 1f)
        val plan = AutoTouch.parse(raw, code, frame, allowed)
        if (plan == null || plan.tracks.size > GestureDescription.getMaxStrokeCount()) {
            overlay.announce("Gerakan ditolak. Periksa titik dan batas aplikasi.")
            return done(false)
        }
        val gesture = autoDescription(plan)
        if (ax.target() != expected) return done(false)
        val current = revision
        overlay.dismissGreeting()
        overlay.marks.play(plan)
        running = true
        dispatch(gesture) { ok ->
            running = false
            overlay.marks.show(null)
            done(ok && revision == current)
        }
    }

    fun apply(method: String, p: JSONObject, width: Int, height: Int, done: (Boolean) -> Unit) {
        if (running) return done(false)
        val sx = screen.width().toFloat() / width
        val sy = screen.height().toFloat() / height
        val x = p.optInt("x", p.optInt("from_x", -1)) * sx
        val y = p.optInt("y", p.optInt("from_y", -1)) * sy
        if (x < 0 || y < 0 || !screen.contains(x.toInt(), y.toInt())) return done(false)
        val phase = p.optString("phase")
        val id = p.optLong("gesture_id", -1)
        val touch = held
        if (touch != null && (touch.pending || touch.cancelled || method != "drag" ||
                id != touch.id || id <= 0 || (phase != "move" && phase != "up"))) return done(false)
        if (phase == "down" && id <= lastId) return done(false)
        overlay.point(x, y, method == "click" || phase == "down" || (method == "drag" && phase.isEmpty()))
        when (method) {
            "skydive_cursor" -> done(true)
            "click" -> dispatch(StrokeDescription(at(x, y), 0,
                if (p.optString("mouse_button") == "right") 600 else 45), done)
            "drag" -> when (phase) {
                "down" -> {
                    lastId = id
                    val next = Touch(id, x, y)
                    held = next
                    main.postDelayed(next.expiry, holdLimitMs)
                    next.send(done)
                }
                "move" -> {
                    if (touch == null) return done(false)
                    // Android rejects an empty continuation. Keep the existing pointer instead.
                    if (x == touch.x && y == touch.y) return done(true)
                    val path = at(touch.x, touch.y).apply { lineTo(x, y) }
                    touch.stroke = touch.stroke.continueStroke(path, 0, 32, true)
                    touch.x = x
                    touch.y = y
                    touch.send(done)
                }
                "up" -> if (touch != null && touch.x == x && touch.y == y) touch.release(done) else done(false)
                "" -> {
                    val endX = p.getInt("to_x") * sx
                    val endY = p.getInt("to_y") * sy
                    val path = at(x, y).apply { lineTo(endX, endY) }
                    overlay.point(endX, endY, false, 200)
                    dispatch(StrokeDescription(path, 0, 200), done)
                }
                else -> done(false)
            }
            else -> done(false)
        }
    }

    private fun dispatch(stroke: StrokeDescription, done: (Boolean) -> Unit) {
        dispatch(GestureDescription.Builder().addStroke(stroke).build(), done)
    }

    private fun dispatch(gesture: GestureDescription, done: (Boolean) -> Unit) {
        val callback = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(description: GestureDescription) = done(true)
            override fun onCancelled(description: GestureDescription) = done(false)
        }
        val accepted = try { ax.dispatchGesture(gesture, callback, main) }
        catch (e: RuntimeException) {
            Log.w("Joyride", "Touch dispatch failed", e)
            false
        }
        if (!accepted) done(false)
    }
}
