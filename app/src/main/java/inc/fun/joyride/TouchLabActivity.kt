package inc.`fun`.joyride

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.*
import android.view.ViewGroup.LayoutParams.*
import android.widget.*
import inc.`fun`.joyride.art.dp
import inc.`fun`.joyride.skydive.*
import kotlin.math.*

/** No login, microphone, network or capture. Dispatch is confined to the visible test pad. */
class TouchLabActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var pad: FrameLayout
    private lateinit var trace: TouchTrace
    private lateinit var marks: FingerMarks
    private lateinit var access: TextView
    private var running = false
    private var settled = false
    private val ready = Runnable { settled = true }
    private var independent = false
    internal companion object {
        const val EXAMPLE = "JR2-a501ce90 0 1600 135 450;100 1200 340 820 340 160;" +
            "200 1150 530 180 740 180;300 900 480 750 590 510 710 780;400 550 890 320 850 700"
    }
    private var observed = 0
    private var count = 2
    private var initialDistance = 1f
    private var initialAngle = 0f
    private var change = ""

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val page = LinearLayout(this).apply {
            setPadding(dp(16), dp(12), dp(16), dp(18))
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xff10111a.toInt())
            setOnApplyWindowInsetsListener { v, insets ->
                val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(dp(18) + safe.left, dp(12) + safe.top, dp(18) + safe.right, dp(18) + safe.bottom)
                insets
            }
        }
        fun textView(words: String, sp: Float) = TextView(this).apply {
            text = words
            textSize = sp
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(6), dp(4), dp(6))
        }
        fun button(label: String, action: () -> Unit) = textView(label, 15f).apply {
            minimumHeight = dp(48)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(0xff273452.toInt())
            }
            setOnClickListener { action() }
            filterTouchesWhenObscured = true
        }
        page.addView(textView("Uji MultiTouch", 25f))
        page.addView(textView("Uji lokal tanpa akun. Lima titik mulai dan berhenti pada waktu berbeda. Garis di bawah berasal dari sentuhan yang diterima Android.", 15f))
        marks = FingerMarks(this)
        trace = TouchTrace(this)
        pad = FrameLayout(this).apply {
            contentDescription = "Bidang pengujian sentuhan"
            background = GradientDrawable().apply {
                setColor(0xff15334b.toInt())
                cornerRadius = dp(22).toFloat()
            }
            addView(textView("＋", 34f), MATCH_PARENT, MATCH_PARENT)
            addView(trace, MATCH_PARENT, MATCH_PARENT)
            addView(marks, MATCH_PARENT, MATCH_PARENT)
            setOnTouchListener { view, event ->
                if (event.pointerCount >= 2 || running) view.parent.requestDisallowInterceptTouchEvent(true)
                measureTouches(event)
                true
            }
        }
        page.addView(pad, LinearLayout.LayoutParams(MATCH_PARENT, minOf(dp(260), (resources.displayMetrics.heightPixels * .34f).toInt().coerceAtLeast(dp(148)))).apply { topMargin = dp(10) })
        status = textView("Menunggu sentuhan", 16f).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            minimumHeight = dp(56)
        }
        page.addView(status)
        page.addView(button("Uji 5 jari independen") { runTest(null) }.apply {
            (background as GradientDrawable).setColor(0xff215fbd.toInt())
        }, MATCH_PARENT, WRAP_CONTENT)
        access = button("Buka pengaturan aksesibilitas") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        page.addView(access, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
        page.addView(textView("Uji zoom dan rotasi", 15f).apply { setPadding(0, dp(18), 0, dp(6)) })
        val selector = LinearLayout(this)
        val choices = listOf(2, 5).map { n -> button("$n jari") {} }
        fun select(n: Int) {
            if (running) return
            count = n
            choices.forEachIndexed { i, choice ->
                val active = n == if (i == 0) 2 else 5
                choice.isSelected = active
                (choice.background as GradientDrawable).setColor(if (active) 0xff215fbd.toInt() else 0xff273452.toInt())
            }
            trace.clear()
            marks.show(null)
            status.text = "Siap menguji $n jari"
        }
        choices.forEachIndexed { i, choice ->
            choice.setOnClickListener { select(if (i == 0) 2 else 5) }
            selector.addView(choice, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            })
        }
        select(2)
        status.text = "Siap menguji 5 jari independen"
        page.addView(selector)
        val modes = FingerMode.entries.filter { it != FingerMode.MIRROR }
        for (row in modes.chunked(2)) {
            val buttons = LinearLayout(this)
            row.forEach { mode ->
                buttons.addView(button(mode.label) { runTest(mode) },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            }
            page.addView(buttons, MATCH_PARENT, WRAP_CONTENT)
        }
        page.addView(button("Kembali ke Joyride") { finish() }.apply { background = null })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(page) })
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!::pad.isInitialized) return
        pad.removeCallbacks(ready)
        settled = false
        // Do not inject while Android is still translating the activity into view.
        if (hasFocus) pad.postDelayed(ready, 750)
    }

    override fun onResume() {
        super.onResume()
        access.visibility = if (SkydiveWindows.instance == null) View.VISIBLE else View.GONE
    }

    private fun measureTouches(event: MotionEvent) {
        trace.record(event)
        if (running && independent) {
            status.text = "Puncak · ${trace.peak} jari aktif"
            return
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                marks.show(null)
                change = ""
                status.text = "1 sentuhan"
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_MOVE -> if (event.pointerCount in 2..5) {
                val a = Tip(event.getX(0), event.getY(0))
                val b = Tip(event.getX(1), event.getY(1))
                val distance = hypot(b.x - a.x, b.y - a.y)
                val angle = atan2(b.y - a.y, b.x - a.x)
                if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
                    initialDistance = max(1f, distance)
                    initialAngle = angle
                } else {
                    val ids = (0 until event.pointerCount).map { event.getPointerId(it) }.toSet()
                    observed = max(observed, ids.size)
                }
                marks.show(Fingers(List(event.pointerCount) { Tip(event.getX(it), event.getY(it)) }))
                val degrees = Math.toDegrees((angle - initialAngle).toDouble()).roundToInt()
                change = getString(R.string.touch_result, event.pointerCount, distance / initialDistance, (degrees + 540) % 360 - 180)
                status.text = change
            }
            MotionEvent.ACTION_CANCEL -> {
                observed = 0
                marks.show(null)
                status.text = "Dibatalkan"
            }
            MotionEvent.ACTION_UP -> if (change.isEmpty()) status.text = "Terdeteksi satu sentuhan"
        }
    }

    private fun runTest(mode: FingerMode?) {
        if (running || !hasWindowFocus() || SkydiveForeground.active != null) return
        if (!settled) {
            status.text = "Tunggu hingga layar siap, lalu coba lagi."
            return
        }
        val service = SkydiveWindows.instance
        if (service == null) {
            status.text = "Aktifkan Joyride MultiTouch Controls"
            access.visibility = View.VISIBLE
            return
        }
        access.visibility = View.GONE
        val bounds = Rect()
        if (display?.displayId != 0 || !pad.getGlobalVisibleRect(bounds) ||
            bounds.height() != pad.height || bounds.width() != pad.width) {
            status.text = "Gulir hingga seluruh bidang biru terlihat."
            return
        }
        val xy = IntArray(2)
        pad.getLocationOnScreen(xy)
        val x = xy[0].toFloat()
        val y = xy[1].toFloat()
        val gap = dp(20)
        val area = TouchArea(x + gap, y + gap, x + pad.width - gap, y + pad.height - gap)
        independent = mode == null
        val n = if (independent) 5 else count
        if (n > GestureDescription.getMaxStrokeCount()) {
            status.text = "Perangkat tidak mendukung $n lintasan"
            return
        }
        val demo = if (mode == null) AutoTouch.parse(EXAMPLE, "a501ce90", area, area) else null
        val gesture = if (mode != null) {
            val samples = area.preset(Tip(x + pad.width / 2f, y + pad.height / 2f), mode,
                resources.displayMetrics.density, count) ?: return
            multiDescription(samples)
        } else autoDescription(demo ?: return)
        trace.clear()
        marks.show(null)
        observed = 0
        running = true
        status.text = "Menguji…"
        fun finishTest(ok: Boolean) {
            running = false
            if (demo != null) {
                status.text = if (ok && trace.matches(demo, xy)) "Berhasil · 5 lintasan independen"
                    else "Puncak ${trace.peak} jari · lintasan belum cocok"
                return
            }
            status.text = if (ok && observed == count) "Berhasil · $change" else "Terbaca $observed dari $count jari"
        }
        val accepted = runCatching {
            service.dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription) {
                    pad.postDelayed({ finishTest(true) }, 100)
                }
                override fun onCancelled(gestureDescription: GestureDescription) = finishTest(false)
            }, null)
        }.getOrDefault(false)
        if (!accepted) finishTest(false)
    }
}
