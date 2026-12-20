package inc.`fun`.joyride.skydive

import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path

internal const val PRESET_MS = 440L

internal fun multiDescription(samples: List<Fingers>): GestureDescription {
    val builder = GestureDescription.Builder()
    val count = samples.first().points.size
    require(count <= GestureDescription.getMaxStrokeCount() && samples.all { it.points.size == count })
    for (index in 0 until count) {
        val path = Path()
        samples.forEachIndexed { i, pair ->
            val p = pair.points[index]
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        builder.addStroke(StrokeDescription(path, 0, PRESET_MS))
    }
    return builder.build()
}

internal fun autoDescription(plan: AutoTouch): GestureDescription {
    require(plan.tracks.size in 2..minOf(5, GestureDescription.getMaxStrokeCount()))
    require(plan.duration <= GestureDescription.getMaxGestureDuration())
    val builder = GestureDescription.Builder()
    plan.tracks.forEach { track ->
        val path = Path()
        track.path.forEachIndexed { index, tip ->
            if (index == 0) path.moveTo(tip.x, tip.y) else path.lineTo(tip.x, tip.y)
        }
        builder.addStroke(StrokeDescription(path, track.start, track.duration))
    }
    return builder.build()
}
