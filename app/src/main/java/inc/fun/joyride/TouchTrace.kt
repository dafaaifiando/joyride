package inc.`fun`.joyride

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import inc.`fun`.joyride.skydive.AutoTouch
import inc.`fun`.joyride.skydive.Tip
import kotlin.math.hypot

/** A trace of received Android events, independent of the planned animation. */
internal class TouchTrace(context: Context) : View(context) {
    private val colors = intArrayOf(0xff65b4ff.toInt(), 0xffff83ad.toInt(), 0xff49d8aa.toInt(),
        0xffca9fff.toInt(), 0xffffbe61.toInt())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 4f * resources.displayMetrics.density
    }
    private class Contact(val first: Tip, val down: Long) {
        var last = first
        var up = -1L
        val path = Path().apply { moveTo(first.x, first.y) }
    }
    private val contacts = linkedMapOf<Int, Contact>()
    var peak = 0
        private set

    fun clear() {
        contacts.clear()
        peak = 0
        invalidate()
    }

    fun record(e: MotionEvent) {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) clear()
        if (e.actionMasked == MotionEvent.ACTION_CANCEL) return clear()
        val ids = mutableSetOf<Int>()
        repeat(e.pointerCount) { i ->
            val id = e.getPointerId(i)
            ids.add(id)
            val tip = Tip(e.getX(i), e.getY(i))
            val contact = contacts.getOrPut(id) { Contact(tip, e.eventTime) }
            contact.last = tip
            contact.path.lineTo(tip.x, tip.y)
            if (e.actionIndex == i && (e.actionMasked == MotionEvent.ACTION_POINTER_UP ||
                    e.actionMasked == MotionEvent.ACTION_UP)) contact.up = e.eventTime
        }
        peak = maxOf(peak, ids.size)
        invalidate()
    }

    fun matches(plan: AutoTouch, origin: IntArray): Boolean {
        if (peak != plan.peak || contacts.size != plan.tracks.size) return false
        val remaining = contacts.values.toMutableList()
        val start = remaining.minOf { it.down }
        fun near(actual: Tip, expected: Tip) =
            hypot(actual.x + origin[0] - expected.x, actual.y + origin[1] - expected.y) <= 8f
        return plan.tracks.all { track ->
            val index = remaining.indexOfFirst {
                near(it.first, track.path.first()) && near(it.last, track.path.last()) &&
                    kotlin.math.abs(it.down - start - track.start) <= 100 &&
                    kotlin.math.abs(it.up - start - track.end) <= 100
            }
            if (index >= 0) remaining.removeAt(index)
            index >= 0
        }
    }

    override fun onDraw(canvas: Canvas) {
        contacts.values.take(5).forEachIndexed { i, contact ->
            paint.color = colors[i]
            paint.style = Paint.Style.STROKE
            canvas.drawPath(contact.path, paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(contact.first.x, contact.first.y, paint.strokeWidth * 1.5f, paint)
            canvas.drawCircle(contact.last.x, contact.last.y, paint.strokeWidth * 2.4f, paint)
        }
    }
}
