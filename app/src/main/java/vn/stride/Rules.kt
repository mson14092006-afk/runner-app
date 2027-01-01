package vn.stride

import java.time.LocalDate
import kotlin.math.*

data class Title(val level: Int, val name: String)
private val titles = listOf(1,5,20,35,50,70,90,110,135,160,190,220,250,300,350,400,450).zip(
    "Newbie Intern Trainee Fresher Junior Associate Mid-level Senior Lead Elite Slayer Phantom Overlord Mythic Legend Ascendant Immortal".split(" "), ::Title)

fun threshold(level: Int): Long {
    val n = level - 1L
    val rising = min(n, 90L)
    return rising * 50 + 5 * rising * (rising - 1) / 2 + (n - rising) * 500
}

private fun roman(number: Int) = buildString {
    var n = number
    for ((unit, symbol) in listOf(1000 to "M",900 to "CM",500 to "D",400 to "CD",
        100 to "C",90 to "XC",50 to "L",40 to "XL",10 to "X",9 to "IX",5 to "V",4 to "IV",1 to "I")) {
        repeat(n / unit) { append(symbol) }
        n %= unit
    }
}

class Progress(val total: Long) {
    val level = generateSequence(1) { it + 1 }.takeWhile { threshold(it) <= total }.last()
    val earned = total - threshold(level)
    val need = threshold(level + 1) - threshold(level)
    val badges = titles + (500..max(500,level + 50) step 50).map {
        Title(it, "Eternal " + roman(1 + (it - 500) / 50))
    }
    val current = badges.last { it.level <= level }
    val next = badges.first { it.level > level }
}

const val QUALIFY = 180000L
fun reward(ms: Long, meters: Double, first: Boolean) =
    if (ms < QUALIFY) 0 else (ms / 60000).toInt() * 2 + (meters / 100).toInt() + if (first) 20 else 0

fun streak(days: Set<LocalDate>, today: LocalDate): Int {
    var day = if (today in days) today else today.minusDays(1)
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
}

/** Every qualifying date counts once, even when several runs were saved that day. */
fun longestStreak(days: Set<LocalDate>): Int {
    var longest = 0
    var current = 0
    var previous: LocalDate? = null
    for (day in days.sorted()) {
        current = if (previous?.plusDays(1) == day) current + 1 else 1
        longest = max(longest, current)
        previous = day
    }
    return longest
}

data class Fix(val lat: Double, val lon: Double, val time: Long, val error: Float) {
    fun distance(other: Fix): Double {
        val y = Math.toRadians(lat - other.lat)
        val x = Math.toRadians(lon - other.lon)
        val h = sin(y/2).pow(2) + cos(Math.toRadians(lat)) * cos(Math.toRadians(other.lat)) * sin(x/2).pow(2)
        return 12742000 * asin(sqrt(h.coerceIn(0.0,1.0)))
    }
}

class Session(start: Long) {
    private var since = start
    private var activeMs = 0L
    private var anchor: Fix? = null
    private var lastSignal = -1L
    private var sprintMs = 0L
    private var fastMs = 0L
    private var newSegment = true
    var checkSteps = false
    private var lastStep = -1L
    fun step(time:Long) {
        if (!paused && time >= since) lastStep = time
    }
    val abnormal get() = fastMs >= 15000
    var paused = false
        private set
    var meters = 0.0
        private set
    val segments = mutableListOf<MutableList<Fix>>()
    val elapsed get() = activeMs
    fun pause() {
        paused = true
        resetMotion()
    }
    fun resume(now: Long) {
        if (!paused) return
        since = now
        paused = false
        lastStep = -1
        lastSignal = -1
    }
    private fun resetMotion() {
        anchor = null
        newSegment = true
        sprintMs = 0
        fastMs = 0
    }
    fun weak(now: Long) = lastSignal < 0 || now - lastSignal > 10000
    fun accept(p: Fix, now: Long): Boolean {
        if (paused || p.time < since || now - p.time !in 0..10000 || p.time <= lastSignal) return false
        if (p.error !in 0.1f..20f) {
            lastSignal = -1
            resetMotion()
            return false
        }
        if (weak(p.time)) resetMotion()
        lastSignal = p.time
        val old = anchor
        if (old == null) {
            anchor = p
            return false
        }
        val dt = p.time - old.time
        val distance = p.distance(old)
        // Accumulate short GPS samples, but never carry stationary time indefinitely.
        val noise = max(3.0, (old.error + p.error) * 0.5)
        if (distance < noise && dt < 10000) return false
        anchor = p
        val speed = distance * 3600 / dt
        fastMs = if (speed > 25) fastMs + dt else 0
        sprintMs = if (speed > 20) sprintMs + dt else 0
        val missingSteps = checkSteps && (lastStep < 0 || p.time - lastStep > 10000)
        if (speed !in 2.0..25.0 || missingSteps || sprintMs > 30000 || distance < noise) {
            newSegment = true
            return false
        }
        if (newSegment) segments.add(mutableListOf(old))
        newSegment = false
        segments.last().add(p)
        activeMs += dt
        meters += distance
        return true
    }
}
