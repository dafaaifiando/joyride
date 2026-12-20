package inc.`fun`.joyride.skydive

import android.content.Intent
import android.os.SystemClock
import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import inc.`fun`.joyride.TouchLabActivity
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Simulated peer packets, actual QuickJS bridge, accessibility service and second Android app. */
class AutoBridgeTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private fun awaitMain(check: () -> Boolean) {
        var ok = false
        val limit = SystemClock.elapsedRealtime() + 30000
        while (!ok && SystemClock.elapsedRealtime() < limit) {
            Thread.sleep(200)
            inst.runOnMainSync { ok = check() }
        }
        assertTrue("Expected Android window or accessibility service did not become ready", ok)
    }

    @Test fun voiceCommandReachesAnotherApplication() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("touchLab") == "true")
        val testPackage = inst.context.packageName
        ActivityScenario.launch(TouchLabActivity::class.java).use { scenario ->
            awaitMain { SkydiveWindows.instance != null }
            val ax = SkydiveWindows.instance!!
            scenario.onActivity {
                it.startActivity(Intent().setClassName(testPackage, "inc.fun.joyride.skydive.TestTouchReceiver"))
            }
            awaitMain { ax.target()?.app == testPackage &&
                ax.rootInActiveWindow?.findAccessibilityNodeInfosByText("Test pad ready")?.isNotEmpty() == true }
            lateinit var overlays: SkydiveOverlays
            lateinit var gestures: SkydiveGesture
            lateinit var target: SkydiveWindows.Target
            inst.runOnMainSync {
                target = ax.target()!!
                val screen = ax.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics.bounds
                overlays = SkydiveOverlays(ax, 2000)
                gestures = SkydiveGesture(ax, screen, overlays, 10000)
                overlays.targetChanged(true)
                overlays.connected(false)
            }
            val outbound = LinkedBlockingQueue<String>()
            val activated = CountDownLatch(1)
            val calls = SkydiveCalls(inst.targetContext, { outbound.offer(it) }, { activated.countDown() },
                { outbound.offer("ERROR $it") }) { method, p, ack ->
                if (method == "skydive_multi" && p.optInt("input_window") == 27 &&
                    target.app == testPackage && ax.target() == target) {
                    gestures.auto(p.getString("text"), "a501ce90", target, ack)
                } else ack(false)
            }
            fun next(): JSONObject = JSONObject(requireNotNull(outbound.poll(18, TimeUnit.SECONDS)))
            try {
                calls.post("start", JSONObject().put("id","test").put("task","").put("touchCode","a501ce90"))
                calls.post("event", """{"type":"session.created","session":{"id":"test"}}""")
                val guide = next()
                assertEquals("input.text.append", guide.getString("type"))
                assertTrue("JR2-a501ce90" in guide.getString("text"))
                calls.post("event", JSONObject().put("type","input.accepted").put("delivery","inference_transport")
                    .put("client_event_id",guide.getString("event_id")).toString())
                assertTrue(activated.await(12, TimeUnit.SECONDS))
                calls.post("frame", JSONObject().put("frame_id",100).put("input_video_capture_ntp_ms",100)
                    .put("width",360).put("height",760).put("input_window",27))
                calls.post("event", """{"type":"computer.commands","batch_seq":0,"updates":[{"op":"ready","command_id":"demo1","input_video_capture_ntp_ms":100,"command":{"type":"computer.text","text":"${TouchLabActivity.EXAMPLE}"}}]}""")
                val report = next()
                assertEquals("succeeded", report.getJSONArray("results").getJSONObject(0).getString("status"))
                awaitMain { ax.rootInActiveWindow?.findAccessibilityNodeInfosByText("Received 5 contacts, peak 5")?.isNotEmpty() == true }
            } finally {
                calls.close()
                inst.runOnMainSync {
                    overlays.close()
                    if (ax.target()?.app == testPackage) ax.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
                }
            }
        }
    }
}
