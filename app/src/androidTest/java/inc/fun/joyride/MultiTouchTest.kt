package inc.`fun`.joyride.skydive

import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import inc.`fun`.joyride.TouchLabActivity
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test

class MultiTouchTest {
    private fun View.labels(): List<TextView> = when (this) {
        is TextView -> listOf(this)
        is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).labels() }
        else -> emptyList()
    }

    @Test fun eachPresetHasOneStrokePerFingerWithTheSameStartAndDuration() {
        for (n in listOf(2, 5)) for (mode in FingerMode.entries.filter { it != FingerMode.MIRROR }) {
            val plan = TouchArea(0f, 0f, 800f, 1200f).preset(Tip(400f, 600f), mode, 2f, n)!!
            val gesture = multiDescription(plan)
            assertEquals(n, gesture.strokeCount)
            repeat(n) {
                assertEquals(0L, gesture.getStroke(it).startTime)
                assertEquals(PRESET_MS, gesture.getStroke(it).duration)
                assertFalse(gesture.getStroke(it).willContinue())
            }
        }
    }

    /** Opt in by enabling this build's accessibility service on a dedicated test device. */
    @Test fun testPadObservesTheRequestedPointerCount() {
        ActivityScenario.launch(TouchLabActivity::class.java).use { scenario ->
            // Instrumentation restarts the app process. Allow the test harness to rebind the service.
            assumeTrue(InstrumentationRegistry.getArguments().getString("touchLab") == "true")
            val deadline = SystemClock.elapsedRealtime() + 30000
            var ready = false
            do {
                Thread.sleep(200)
                scenario.onActivity { ready = it.hasWindowFocus() && SkydiveWindows.instance != null }
            } while (!ready && SystemClock.elapsedRealtime() < deadline)
            assertTrue("Enable MultiTouch Controls on the test device", ready)
            assertNull(SkydiveForeground.active)
            fun click(label: String) {
                scenario.onActivity { activity ->
                    val v = activity.window.decorView.labels().first { it.text.toString() == label }
                    assertTrue(v.performClick())
                }
            }
            Thread.sleep(1200) // Let the activity transition settle before measuring screen coordinates.
            click("Uji 5 jari independen")
            val end = SystemClock.elapsedRealtime() + 15000
            var observed = ""
            do {
                Thread.sleep(150)
                scenario.onActivity { activity ->
                    observed = activity.window.decorView.labels().joinToString(" / ") { it.text }
                }
            } while ("Berhasil · 5 lintasan independen" !in observed && SystemClock.elapsedRealtime() < end)
            android.util.Log.i("TouchTest", observed)
            assertTrue(observed, "Berhasil · 5 lintasan independen" in observed)
            for (n in listOf(2, 5)) {
                click("$n jari")
                for (mode in FingerMode.entries.filter { it != FingerMode.MIRROR }) {
                    click(mode.label)
                    val until = SystemClock.elapsedRealtime() + 10000
                    var result = ""
                    do {
                        Thread.sleep(100)
                        scenario.onActivity { activity ->
                            result = activity.window.decorView.labels()
                                .joinToString(" / ") { it.text }
                        }
                    } while (!result.contains("Berhasil · $n jari") && SystemClock.elapsedRealtime() < until)
                    android.util.Log.i("TouchTest", "${mode.label} / $result")
                    assertTrue("${mode.label} / $result", result.contains("Berhasil · $n jari"))
                }
            }
        }
    }
}
