package inc.`fun`.joyride.skydive

import org.junit.Assert.*
import org.junit.Test

class AutoTouchTest {
    private val frame = TouchArea(0f, 0f, 1000f, 2000f)
    private val app = TouchArea(30f, 70f, 970f, 1800f)
    private val token = "abcddcba"
    private fun parse(s: String) = AutoTouch.parse("JR2-$token $s", token, frame, app)

    @Test fun independentPathsAndStartTimes() {
        val p = parse("0 2000 100 500;150 500 300 400 300 200;230 900 500 500 650 500;" +
            "400 200 700 710;320 1250 850 500 800 450 860 200")!!
        assertEquals(5, p.peak)
        assertEquals(2000L, p.duration)
        assertEquals(Tip(100f, 1000f), p.tracks[0].position(1600))
        assertNull(p.tracks[1].position(120))
        assertEquals(Tip(300f, 600f), p.tracks[1].position(400))
        assertNull(p.tracks[1].position(660))
        assertEquals(Tip(575f, 1000f), p.tracks[2].position(680))
        assertEquals(3, p.tracks[4].path.size)
        assertEquals(200L, p.tracks[3].duration)
    }

    @Test fun timelineIsContinuousButNotNecessarilySimultaneous() {
        val p = parse("400 550 200 300;0 900 310 320;910 90 755 250")!!
        assertEquals(2, p.peak)
        assertEquals(1000L, p.duration)
        assertEquals(400L, p.tracks.first().start)
    }

    @Test fun noPartialExecutionForBadTimeGeometryOrFormat() {
        listOf("0 100 20 600", "0 100 500 500 400", "0 100 1111 400", "0 100 500 950",
            "0 44 100 100", "1 3000 200 200", "0 -5 100 100", "0 55 NaN 65",
            "0 55 200 200 0 0 500 600", "1200 60 500 500", "", "0 100 300 400;color")
            .forEach { assertNull(it, parse("0 1000 510 600;$it")) }
        assertNull(parse("0 400 500 500"))
        assertNull(parse(List(6) { "0 100 500 500" }.joinToString(";")))
        assertNull(parse("50 500 120 120;50 500 200 200"))
        assertNull(AutoTouch.parse("JR2-12345678 0 80 120 120;0 80 200 200", token, frame, app))
    }

    @Test fun equalTimeStepsDoNotChangeSpeedAtWaypoints() {
        val t = Track(0, 1000, listOf(Tip(10f, 10f), Tip(10f, 10f), Tip(40f, 10f), Tip(40f, 80f)))
        assertEquals(Tip(40f, 30f), t.position(500))
        assertEquals(Tip(40f, 80f), t.position(1000))
    }
}
