package vn.stride

import java.time.*
import org.junit.Test
import org.junit.Assert.*

class RunPlanTest {
    private val today=LocalDate.of(2027,1,1)
    private fun run(day:String,m:Double)=Run(day,0,day,1000,m)

    @Test fun emptyAndOutsidePeriod() {
        assertEquals(Records(null,null,null),records(emptyList(),today))
        val old=run("2026-12-27",7000.0)
        assertEquals(Records(null,null,old),records(listOf(old),today))
    }

    @Test fun weekCrossesYearAndMonthUsesSingleLongestRun() {
        val monday=run("2026-12-28",6200.0)
        val friday=run("2027-01-01",4000.0)
        val sunday=run("2027-01-03",5300.0)
        val record=run("2026-12-27",10000.0)
        val history=listOf(friday,sunday,monday,record,run("2027-01-03",2900.0))
        assertEquals(Records(monday,sunday,record),records(history,today.plusDays(2)))
        assertEquals(Records(null,sunday,record),records(history,today.plusDays(3)))
        assertEquals(Records(null,null,record),records(history,today.plusMonths(1)))
    }

    @Test fun nextLocalOccurrenceAndLabels() {
        val now=ZonedDateTime.parse("2026-12-20T23:59:00+07:00[Asia/Ho_Chi_Minh]")
        assertNull(RunPlan().next(now))
        val schedule=RunPlan(enabled=true,days=setOf(1))
        val monday=schedule.next(now)!!
        assertEquals("06:30 mai",nextLabel(now,monday))
        assertEquals("06:30 hôm nay",nextLabel(monday.minusMinutes(1),monday))
        assertEquals(monday.plusWeeks(1),schedule.next(monday))
        val shifted=schedule.next(now.withZoneSameInstant(ZoneId.of("Pacific/Auckland")))!!
        assertEquals(LocalTime.of(6,30),shifted.toLocalTime())
        assertEquals(DayOfWeek.MONDAY,shifted.dayOfWeek)
    }
}
