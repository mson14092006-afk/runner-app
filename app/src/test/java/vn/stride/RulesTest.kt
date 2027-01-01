package vn.stride

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class RulesTest {
    @Test fun levels() {
        assertEquals(165L, threshold(4))
        assertEquals(230L, threshold(5))
        assertEquals(500L,Progress(threshold(91)).need)
        assertEquals(500L,Progress(threshold(500)).need)
        for((level,name) in mapOf(5 to "Intern",20 to "Trainee",400 to "Ascendant",
            450 to "Immortal",500 to "Eternal I",550 to "Eternal II",950 to "Eternal X")) {
            val p=Progress(threshold(level)+5)
            assertEquals(name,p.current.name)
            assertEquals(level,p.level)
            assertEquals(5L,p.earned)
            assertEquals(level-1,Progress(threshold(level)-1).level)
            assertEquals(p.next,p.badges.first { it.level>level })
            assertEquals(name,p.badges.filter { it.level<=level }.last().name)
        }
    }
    @Test fun daysAndRewards() {
        val today=LocalDate.of(2026,1,1)
        assertEquals(0,reward(179999,3200.0,true))
        assertEquals(28,reward(180000,200.0,true))
        assertEquals(52,reward(600000,3299.99,false))
        val days=setOf(today.minusDays(1),today.minusDays(2),today.minusDays(4))
        assertEquals(2,streak(days,today))
        assertEquals(3,streak(days+today+today,today))
        assertEquals(0,streak(days,today.plusDays(1)))
    }
    @Test fun longestChainSurvivesABrokenCurrentChain() {
        val today=LocalDate.of(2027,1,1)
        assertEquals(0,longestStreak(emptySet()))
        assertEquals(1,longestStreak(setOf(today)))
        val history=setOf(today.minusDays(8),today.minusDays(10),today.minusDays(9),
            today.minusDays(7),today.minusDays(1),today)
        assertEquals(4,longestStreak(history))
        assertEquals(2,streak(history,today))
        assertEquals(4,longestStreak(history+today))
        assertEquals(4,longestStreak(history)) // Still four after the current streak expires.
        assertEquals(0,streak(history,today.plusDays(2)))
        assertEquals(3,longestStreak(setOf(LocalDate.of(2024,2,28),
            LocalDate.of(2024,2,29),LocalDate.of(2024,3,1))))
    }

    @Test fun pauseAndFilter() {
        val s=Session(0)
        fun point(t:Long,x:Double,error:Float=4f)=s.accept(Fix(0.0,x,t,error),t)
        assertFalse(point(10,0.0))
        assertFalse(point(1000,0.00001))
        assertTrue(point(2010,0.00005))
        s.pause()
        assertFalse(point(4000,0.01))
        assertEquals(2000L,s.elapsed)
        s.resume(50000)
        assertFalse(s.accept(Fix(0.0,0.02,49999,3f),50001))
        assertFalse(point(50001,0.01))
        assertTrue(point(52001,0.01005))
        assertEquals(2,s.segments.size)
        assertEquals(4000L,s.elapsed)
        assertFalse(point(53000,0.0101,45f))
        assertTrue(s.weak(53000))
        assertFalse(point(56000,0.013))
        assertEquals(11.12,s.meters,0.1)
        assertTrue(s.weak(68000))
    }
    @Test fun speedAndSteps() {
        val s=Session(0)
        var time=0L
        var meters=0.0
        fun advance(m:Double):Boolean {
            meters+=m
            time+=5000
            return s.accept(Fix(0.0,meters/111195,time,3f),time)
        }
        advance(0.0)
        repeat(2) { assertFalse(advance(2.0)) }
        repeat(6) { assertTrue(advance(30.0)) }
        assertFalse(advance(30.0))
        repeat(3) { assertFalse(advance(50.0)) }
        assertTrue(s.abnormal)
        assertTrue(advance(6.0))
        assertFalse(s.abnormal)
        s.checkSteps=true
        assertFalse(advance(6.0))
        s.step(time)
        assertTrue(advance(6.0))
        assertEquals(40000L,s.elapsed)
        assertEquals(192.0,s.meters,0.1)
        assertEquals(3,s.segments.size)
    }
}
