package inc.`fun`.joyride.skydive

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.view.WindowManager.LayoutParams.*
import android.view.animation.LinearInterpolator
import android.widget.*
import inc.`fun`.joyride.art.dp

internal class FingerMarks(context: Context) : View(context) {
    private val colors = intArrayOf(0xff1556bc.toInt(), 0xffbc194c.toInt(), 0xff037057.toInt(),
        0xff743dba.toInt(), 0xff994300.toInt())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = resources.displayMetrics.density
    private var tips: Fingers? = null
    private var player: ValueAnimator? = null
    private val clear = Runnable { show(null) }

    fun show(value: Fingers?) {
        removeCallbacks(clear)
        player?.cancel()
        player = null
        tips = value
        invalidate()
    }

    fun play(samples: List<Fingers>) {
        show(samples.first())
        player = ValueAnimator.ofInt(0, samples.lastIndex).apply {
            duration = PRESET_MS
            interpolator = LinearInterpolator()
            addUpdateListener { tips = samples[it.animatedValue as Int]; invalidate() }
            start()
        }
        postDelayed(clear, PRESET_MS + 170)
    }

    override fun onDetachedFromWindow() {
        show(null)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val pair = tips ?: return
        paint.color = 0xbaffffff.toInt()
        paint.strokeWidth = 2 * d
        for (i in pair.points.indices) {
            val p = pair.points[i]
            val q = pair.points[(i + 1) % pair.points.size]
            canvas.drawLine(p.x, p.y, q.x, q.y, paint)
        }
        paint.textSize = 13 * d
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        for ((i, point) in pair.points.withIndex()) {
            paint.color = Color.WHITE
            canvas.drawCircle(point.x, point.y, 17 * d, paint)
            paint.color = colors[i]
            canvas.drawCircle(point.x, point.y, 15 * d, paint)
            paint.color = Color.WHITE
            canvas.drawText(('A' + i).toString(), point.x, point.y + 4.5f * d, paint)
        }
    }
}

/** Only this small window is interactive. The full-screen cursor layer is always pass-through. */
internal class FingerPanel(private val ax: SkydiveWindows, private val marks: FingerMarks) {
    private val wm = ax.getSystemService(WindowManager::class.java)!!
    private val box = LinearLayout(ax).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = ax.dp(19).toFloat()
            setColor(0xf51c2031.toInt())
            setStroke(ax.dp(1), 0x607faaff)
        }
        isClickable = true
    }
    private val params = WindowManager.LayoutParams(WRAP_CONTENT, WRAP_CONTENT,
        TYPE_ACCESSIBILITY_OVERLAY, FLAG_NOT_FOCUSABLE or FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.END or Gravity.TOP
        x = ax.dp(6)
        y = ax.dp(48)
        title = "Joyride MultiTouch"
    }
    val selection = FingerSelection()
    var count = 2
        private set
    var expanded = false
        private set
    private val expire = Runnable { reset() }
    private var connected = false
    private var available = false
    private var hidden = false

    fun connect() { connected = true; refresh() }
    fun target(value: Boolean) {
        available = value
        reset()
        refresh()
    }
    private fun refresh() {
        if (connected && available && !hidden) {
            if (box.parent == null) wm.addView(box, params)
        } else if (box.parent != null) wm.removeViewImmediate(box)
    }
    private fun button(label: String, active: Boolean = false, action: () -> Unit) =
        TextView(ax).apply {
            text = label
            textSize = 14f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(if (active) 0xff8ec7ff.toInt() else Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(ax.dp(13), ax.dp(5), ax.dp(13), ax.dp(5))
            minimumHeight = ax.dp(48)
            setOnClickListener { action() }
        }
    private fun render() {
        box.removeCallbacks(expire)
        box.removeAllViews()
        val mode = selection.mode
        if (expanded) {
            val menu = LinearLayout(ax).apply { orientation = LinearLayout.VERTICAL }
            menu.addView(button(if (count == 2) "Pakai 5 jari" else "Pakai 2 jari", true) {
                count = if (count == 2) 5 else 2
                render()
            })
            FingerMode.entries.forEach { item ->
                val label = if (count == 5 && item == FingerMode.MIRROR) "Seret radial" else item.label
                menu.addView(button(label) {
                    selection.select(item)
                    expanded = false
                    render()
                })
            }
            menu.addView(button("Sembunyikan") { hidden = true; reset(); refresh() })
            box.addView(ScrollView(ax).apply { addView(menu) },
                LinearLayout.LayoutParams(WRAP_CONTENT, minOf(ax.dp(386), (wm.maximumWindowMetrics.bounds.height() - ax.dp(184)).coerceAtLeast(ax.dp(48)))))
            box.addView(button("Tutup", true) { reset() })
        } else {
            val label = when {
                selection.pivot != null -> "Seret  ×"
                mode == FingerMode.MIRROR -> "Klik pusat  ×"
                mode != null -> mode.label + "  ×"
                else -> "$count jari"
            }
            box.addView(button(if (mode == null) label else "$count · $label", mode != null) {
                if (mode != null) reset() else { expanded = true; render() }
            }.apply {
                setOnLongClickListener {
                    params.gravity = if (params.gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK == Gravity.END)
                        Gravity.START or Gravity.TOP else Gravity.END or Gravity.TOP
                    if (box.parent != null) wm.updateViewLayout(box, params)
                    true
                }
            })
        }
        if (expanded || mode != null) box.postDelayed(expire, 30_000)
    }
    fun reset() {
        selection.select(null)
        expanded = false
        marks.show(null)
        render()
    }
    fun pivot(p: Tip) { if (selection.centerAt(p)) render() }
    fun consume() { selection.take(); render() }
    fun bounds(): Rect {
        if (!box.isShown) return Rect()
        val xy = IntArray(2)
        box.getLocationOnScreen(xy)
        return Rect(xy[0], xy[1], xy[0] + box.width, xy[1] + box.height)
    }
    fun close() {
        connected = false
        target(false)
    }
}
