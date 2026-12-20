package inc.`fun`.joyride.skydive

import kotlin.math.*

internal enum class FingerMode(val label: String, val scale: Float, val degrees: Int) {
    ZOOM_IN("Perbesar 2×", 2f, 0), ZOOM_OUT("Perkecil ½×", .5f, 0),
    LEFT("Putar −45°", 1f, -45), RIGHT("Putar +45°", 1f, 45),
    COMBINED("2× dan +45°", 2f, 45), MIRROR("Seret cermin", 1f, 0)
}

internal data class Tip(val x: Float, val y: Float)
internal data class Fingers(val points: List<Tip>) {
    val a get() = points[0]
    val b get() = points[1]
    companion object {
        /** Contact A follows the cursor. The others rotate its offset around the chosen pivot. */
        fun radial(center: Tip, source: Tip, count: Int = 2): Fingers {
            require(count == 2 || count == 5)
            val dx = source.x - center.x
            val dy = source.y - center.y
            return Fingers(List(count) { i ->
                val angle = i * 2.0 * PI / count
                Tip(center.x + (dx * cos(angle) - dy * sin(angle)).toFloat(),
                    center.y + (dx * sin(angle) + dy * cos(angle)).toFloat())
            })
        }
    }
}

/** Keep all contacts in the focused application, with a margin at the edges. */
internal data class TouchArea(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(p: Tip) = p.x in left..right && p.y in top..bottom

    fun preset(center: Tip, mode: FingerMode, density: Float, count: Int = 2): List<Fingers>? {
        if (count !in listOf(2, 5) || mode == FingerMode.MIRROR || !contains(center)) return null
        val dx = min(center.x - left, right - center.x)
        val dy = min(center.y - top, bottom - center.y)
        val vertical = count == 2 && dy > dx
        val maxRadius = min(112 * density, if (count == 5) min(dx, dy) else if (vertical) dy else dx)
        val rotation = Math.toRadians(mode.degrees.toDouble())
        val allowed = if (rotation == 0.0) maxRadius else
            min(maxRadius, (min(dx, dy) / abs(sin(rotation))).toFloat())
        val initial = allowed / max(1f, mode.scale)
        if (initial * min(1f, mode.scale) < 24 * density) return null
        val samples = (0..30).map { i ->
            val t = i / 30.0
            val r = initial * (1 + (mode.scale - 1) * t)
            val angle = rotation * t + if (vertical) PI / 2 else 0.0
            Fingers.radial(center, Tip(center.x + (r * cos(angle)).toFloat(),
                center.y + (r * sin(angle)).toFloat()), count)
        }
        return samples.takeIf { path -> path.all { it.points.all(::contains) } }
    }
}

/** Session-local selection. Only an explicit selection can change a click to a multi-touch gesture. */
internal class FingerSelection {
    var mode: FingerMode? = null
        private set
    var pivot: Tip? = null
        private set

    fun select(next: FingerMode?) {
        mode = next
        pivot = null
    }

    fun centerAt(point: Tip): Boolean {
        if (mode != FingerMode.MIRROR || pivot != null) return false
        pivot = point
        return true
    }

    fun take(): FingerMode? = mode.also { select(null) }
}
