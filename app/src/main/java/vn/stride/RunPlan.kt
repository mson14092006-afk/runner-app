package vn.stride

import android.content.Context
import java.time.*

data class Records(val week:Run?, val month:Run?, val personal:Run?)

fun records(history:List<Run>, today:LocalDate):Records {
    val monday=today.minusDays(today.dayOfWeek.value-1L)
    val first=today.withDayOfMonth(1)
    fun longest(start:LocalDate,end:LocalDate):Run? {
        val from=start.toString()
        val until=end.toString()
        return history.asSequence().filter { it.day>=from && it.day<until }.maxByOrNull { it.meters }
    }
    return Records(longest(monday,monday.plusWeeks(1)),longest(first,first.plusMonths(1)),
        history.maxByOrNull { it.meters })
}

data class RunPlan(
    val enabled:Boolean=false,
    val time:LocalTime=LocalTime.of(6,30),
    val days:Set<Int> = setOf(1,3,5),
    val hideRoute:Boolean=false
) {
    fun next(now:ZonedDateTime):ZonedDateTime? {
        if(!enabled) return null
        return (0L..7L).asSequence().map { now.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek.value in days }
            .map { it.atTime(time).atZone(now.zone) }
            .firstOrNull { it.isAfter(now) }
    }
}

fun Context.plan():RunPlan {
    val account=owner() ?: return RunPlan()
    val prefs=getSharedPreferences("training",Context.MODE_PRIVATE)
    return RunPlan(prefs.getBoolean("on:$account",false),
        LocalTime.ofSecondOfDay(prefs.getLong("time:$account",23400)),
        prefs.getStringSet("days:$account",setOf("1","3","5"))!!.map { it.toInt() }.toSet(),
        prefs.getBoolean("hide:$account",false))
}

fun Context.savePlan(plan:RunPlan) {
    val account=owner() ?: return
    getSharedPreferences("training",Context.MODE_PRIVATE).edit()
        .putBoolean("on:$account",plan.enabled)
        .putLong("time:$account",plan.time.toSecondOfDay().toLong())
        .putStringSet("days:$account",plan.days.map { it.toString() }.toSet())
        .putBoolean("hide:$account",plan.hideRoute).apply()
    refreshPlan()
}
