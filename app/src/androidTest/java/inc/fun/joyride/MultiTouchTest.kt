package inc.`fun`.joyride.skydive

import android.os.SystemClock
import android.view.WindowManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.json.JSONObject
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

    @Test fun cursorOpensFloatingMenuAndWindowChangeClearsTheChoice() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("touchLab") == "true")
        ActivityScenario.launch(TouchLabActivity::class.java).use { scenario ->
            val deadline = SystemClock.elapsedRealtime() + 30000
            var ready = false
            do {
                Thread.sleep(200)
                scenario.onActivity { ready = it.hasWindowFocus() && SkydiveWindows.instance != null }
            } while (!ready && SystemClock.elapsedRealtime() < deadline)
            assertTrue(ready)
            lateinit var overlays: SkydiveOverlays
            lateinit var gestures: SkydiveGesture
            scenario.onActivity {
                val ax = SkydiveWindows.instance!!
                val screen = ax.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics.bounds
                overlays = SkydiveOverlays(ax, 2000)
                gestures = SkydiveGesture(ax, screen, overlays, 10000)
                overlays.targetChanged(true)
                overlays.connected(false)
            }
            try {
                val done = CountDownLatch(1)
                var delivered = false
                Thread.sleep(600)
                scenario.onActivity { activity ->
                    val box = overlays.panel.bounds()
                    assertFalse(box.isEmpty)
                    val screen = activity.windowManager.maximumWindowMetrics.bounds
                    val p = JSONObject().put("x", box.centerX()).put("y", box.centerY()).put("mouse_button", "left")
                    gestures.apply("click", p, screen.width(), screen.height()) {
                        delivered = it
                        done.countDown()
                    }
                }
                assertTrue(done.await(10, TimeUnit.SECONDS))
                assertTrue(delivered)
                Thread.sleep(600)
                scenario.onActivity {
                    assertTrue(overlays.panel.expanded)
                    overlays.panel.selection.select(FingerMode.COMBINED)
                    overlays.targetChanged(false)
                    assertNull(overlays.panel.selection.mode)
                    assertFalse(overlays.panel.expanded)
                }
            } finally {
                scenario.onActivity { overlays.close() }
            }
        }
    }
}
