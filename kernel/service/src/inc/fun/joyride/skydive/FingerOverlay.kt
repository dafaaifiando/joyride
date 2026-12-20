package inc.`fun`.joyride.skydive

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View

/** Display-only. Time comes from the same uptime clock even when system animations are off. */
internal class FingerMarks(context: Context) : View(context) {
    private val colors = intArrayOf(0xff1556bc.toInt(), 0xffbc194c.toInt(), 0xff037057.toInt(),
        0xff743dba.toInt(), 0xff994300.toInt())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = resources.displayMetrics.density
    private var tips: List<Tip> = emptyList()
    private var plan: AutoTouch? = null
    private var start = 0L

    fun show(value: Fingers?) {
        plan = null
        tips = value?.points.orEmpty()
        invalidate()
    }

    fun play(value: AutoTouch) {
        tips = emptyList()
        plan = value
        start = SystemClock.uptimeMillis()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        show(null)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val active = plan
        if (active == null) {
            tips.forEachIndexed { i, p -> mark(canvas, i, p) }
            return
        }
        val ms = SystemClock.uptimeMillis() - start
        if (ms > active.duration) {
            plan = null
            return
        }
        active.tracks.forEachIndexed { i, track ->
            val point = track.position(ms) ?: return@forEachIndexed
            paint.color = colors[i]
            paint.alpha = 155
            paint.strokeWidth = 2.5f * d
            for (j in 1 until track.path.size) {
                val a = track.path[j-1]
                val b = track.path[j]
                canvas.drawLine(a.x, a.y, b.x, b.y, paint)
            }
            mark(canvas, i, point)
        }
        postInvalidateOnAnimation()
    }

    private fun mark(canvas: Canvas, i: Int, p: Tip) {
        paint.textSize = 13 * d
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        canvas.drawCircle(p.x, p.y, 17 * d, paint)
        paint.color = colors[i]
        canvas.drawCircle(p.x, p.y, 15 * d, paint)
        paint.color = Color.WHITE
        canvas.drawText(('A' + i).toString(), p.x, p.y + 4.5f * d, paint)
    }
}
