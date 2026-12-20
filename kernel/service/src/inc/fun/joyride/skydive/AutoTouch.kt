package inc.`fun`.joyride.skydive

import kotlin.math.hypot

/** One independent polyline per contact. Points are in physical screen pixels. */
internal data class Track(val start: Long, val duration: Long, val path: List<Tip>) {
    val end get() = start + duration
    private val lengths = path.zipWithNext { from, to -> hypot(to.x - from.x, to.y - from.y) }
    private val total = lengths.sum()

    // Android traverses each path at constant speed by arc length.
    fun position(ms: Long): Tip? {
        if (ms !in start..end) return null
        if (total == 0f) return path.first()
        var distance = total * ((ms - start).toFloat() / duration)
        for ((i, length) in lengths.withIndex()) {
            if (length == 0f) continue
            if (distance <= length) {
                val t = distance / length
                val a = path[i]
                val b = path[i + 1]
                return Tip(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            }
            distance -= length
        }
        return path.last()
    }
}

internal data class AutoTouch(val tracks: List<Track>) {
    val duration = tracks.maxOf { it.end }
    val peak = tracks.maxOf { t -> tracks.count { t.start >= it.start && t.start < it.end } }

    companion object {
        // Coordinates use thousandths of the entire captured frame, never the app's subwindow.
        // Validate every point before dispatching any part of a plan.
        fun parse(raw: String, code: String, frame: TouchArea, allowed: TouchArea): AutoTouch? {
            if (code.length != 8 || raw.length > 1024 || !raw.startsWith("JR2-$code ")) return null
            val rows = raw.substringAfter(' ').trim().split(';')
            if (rows.size !in 2..5 || frame.right <= frame.left || frame.bottom <= frame.top) return null
            val tracks = rows.map { row ->
                val fields = row.trim().split(Regex("\\s+"))
                if (fields.size !in 4..18 || fields.size % 2 != 0) return null
                val numbers = fields.map { f ->
                    if (f.length !in 1..4 || f.any { it !in '0'..'9' }) return null
                    f.toInt()
                }
                val start = numbers[0].toLong()
                val duration = numbers[1].toLong()
                if (duration < 45 || start + duration > 3000) return null
                val points = numbers.drop(2).chunked(2).map { (x, y) ->
                    if (x > 1000 || y > 1000) return null
                    val p = Tip(frame.left + (frame.right - frame.left) * (x / 1000f),
                        frame.top + (frame.bottom - frame.top) * (y / 1000f))
                    if (!allowed.contains(p)) return null
                    p
                }
                Track(start, duration, points)
            }
            // Only one continuous multi-touch gesture. No queued independent actions after a gap.
            var until = 0L
            for (track in tracks.sortedBy { it.start }) {
                if (until == 0L && track.start != 0L || until != 0L && track.start >= until) return null
                until = maxOf(until, track.end)
            }
            return AutoTouch(tracks)
        }
    }
}
