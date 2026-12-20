package inc.`fun`.joyride.skydive

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class FingerPlanTest {
    private val area = TouchArea(16f, 100f, 1064f, 2300f)
    @Test fun bothContactsShareCenterAndReachRequestedTransform() {
        for (center in listOf(Tip(540f, 1200f), Tip(540f, 231f), Tip(160f, 1500f))) {
            for (mode in FingerMode.entries.filter { it != FingerMode.MIRROR }) {
                val samples = area.preset(center, mode, 2f)!!
                for (pair in samples) {
                    assertTrue(pair.points.all(area::contains))
                    assertEquals(center.x * 2, pair.a.x + pair.b.x, .001f)
                    assertEquals(center.y * 2, pair.a.y + pair.b.y, .001f)
                }
                fun distance(p: Tip) = hypot(p.x - center.x, p.y - center.y)
                fun angle(p: Tip) = atan2(p.y - center.y, p.x - center.x).toDouble()
                assertEquals(mode.scale, distance(samples.last().a) / distance(samples.first().a), .001f)
                assertEquals(mode.degrees.toDouble(),
                    Math.toDegrees(angle(samples.last().a) - angle(samples.first().a)), .001)
            }
        }
    }
    @Test fun rejectUnsafeOrDegenerateGestures() {
        for (p in listOf(Tip(15f, 550f), Tip(20f, 109f), Tip(Float.NaN, 1500f))) {
            for (mode in FingerMode.entries) assertNull(area.preset(p, mode, 3f))
        }
    }
    @Test fun mirroredStrokeAndOneShotState() {
        val state = FingerSelection()
        val pivot = Tip(240f, 700f)
        assertFalse(state.centerAt(pivot))
        state.select(FingerMode.MIRROR)
        assertTrue(state.centerAt(pivot))
        assertFalse(state.centerAt(Tip(120f, 235f)))
        assertEquals(Tip(365f, 770f), Fingers.radial(state.pivot!!, Tip(115f, 630f)).b)
        assertEquals(FingerMode.MIRROR, state.take())
        assertNull(state.pivot)
        assertNull(state.take())
        state.select(FingerMode.COMBINED)
        assertEquals(FingerMode.COMBINED, state.take())
        assertNull(state.mode)
    }

    @Test fun fiveStableContactsCoverPinchRotationAndRadialDrag() {
        val center = Tip(540f, 1200f)
        for (mode in FingerMode.entries.filter { it != FingerMode.MIRROR }) {
            val samples = area.preset(center, mode, 3f, 5)!!
            for (sample in samples) {
                assertEquals(5, sample.points.distinct().size)
                assertTrue(sample.points.all(area::contains))
                assertEquals(540.0, sample.points.map { it.x }.average(), .001)
                assertEquals(1200.0, sample.points.map { it.y }.average(), .001)
            }
            for (i in 0..4) {
                val a = samples.first().points[i]
                val b = samples.last().points[i]
                val angle = Math.toRadians(mode.degrees.toDouble())
                val x = (a.x - center.x) * mode.scale
                val y = (a.y - center.y) * mode.scale
                assertEquals(x * cos(angle) - y * sin(angle), (b.x - center.x).toDouble(), .001)
                assertEquals(x * sin(angle) + y * cos(angle), (b.y - center.y).toDouble(), .001)
            }
        }
        assertEquals(5, Fingers.radial(center, Tip(640f, 1200f), 5).points.size)
        assertNull(area.preset(Tip(18f, 500f), FingerMode.ZOOM_IN, 3f, 5))
        assertNull(area.preset(center, FingerMode.ZOOM_IN, 3f, 6))
    }
}
