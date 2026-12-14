package vn.stride

import java.time.LocalDate
import kotlin.math.*

data class Title(val level: Int, val name: String)
private val milestones = sortedMapOf(1 to 0, 2 to 50, 3 to 120, 6 to 500, 8 to 850,
    10 to 1300, 13 to 2200, 16 to 3400, 20 to 5500, 24 to 8000, 28 to 11500,
    33 to 16500, 38 to 23000, 44 to 32000, 50 to 45000)
private val titles = (milestones.keys + listOf(60,75)).zip(
    "Newbie Intern Trainee Fresher Junior Associate Mid-level Senior Lead Elite Slayer Phantom Overlord Mythic Legend Ascendant Immortal".split(" "), ::Title)

fun threshold(level: Int): Long {
    if (level >= 50) {
        val n = level - 50L
        return 45000 + n * 2200 + 25 * n * (n - 1)
    }
    val a = milestones.keys.last { it <= level }
    val b = milestones.keys.first { it > level }
    val base = milestones.getValue(a).toLong()
    return base + (milestones.getValue(b) - base) * (level - a) / (b - a)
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
    val badges = titles + (100..max(100,level + 25) step 25).map {
        Title(it, "Eternal " + roman(1 + (it - 100) / 25))
    }
    val current = badges.last { it.level <= level }
    val next = badges.first { it.level > level }
}

const val QUALIFY = 600000L
fun reward(ms: Long, meters: Double, first: Boolean) =
    if (ms < QUALIFY) 0 else (meters / 100).toInt() + if (first) 20 else 0

fun streak(days: Set<LocalDate>, today: LocalDate): Int {
    var day = if (today in days) today else today.minusDays(1)
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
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
    private var previous = 0L
    private var anchor: Fix? = null
    private var lastSignal = -1L
    var paused = false
        private set
    var meters = 0.0
        private set
    val segments = mutableListOf<MutableList<Fix>>()
    fun elapsed(now: Long) = previous + if (paused) 0L else now - since
    fun pause(now: Long) {
        previous = elapsed(now)
        paused = true
    }
    fun resume(now: Long) {
        if (!paused) return
        since = now
        paused = false
        anchor = null
        lastSignal = -1
    }
    fun weak(now: Long) = lastSignal < 0 || now - lastSignal > 10000
    fun accept(p: Fix, now: Long): Boolean {
        if (paused || p.time < since || now - p.time !in 0..10000 || p.time <= lastSignal) return false
        if (p.error !in 0.1f..20f) {
            lastSignal = -1
            return false
        }
        val old = anchor
        if (old == null || weak(p.time)) {
            segments.add(mutableListOf())
        } else {
            val d = p.distance(old)
            if (p.time <= old.time || d > (p.time - old.time) * 0.012) return false
            if (d < max(3.0, (old.error + p.error) * 0.5)) {
                lastSignal = p.time
                return false
            }
            meters += d
        }
        lastSignal = p.time
        anchor = p
        segments.last().add(p)
        return true
    }
}
