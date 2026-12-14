package vn.stride

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class RulesTest {
    @Test fun levels() {
        assertEquals(246L, threshold(4))
        assertEquals(373L, threshold(5))
        assertEquals(49, Progress(44999).level)
        assertEquals(47200L, threshold(51))
        assertEquals(49450L, threshold(52))
        assertEquals("Legend",Progress(49450).current.name)
        assertEquals(0L,Progress(49450).earned)
        assertEquals(2300L,Progress(49450).need)
        for((level,name) in mapOf(60 to "Ascendant",75 to "Immortal",100 to "Eternal I",
            125 to "Eternal II",150 to "Eternal III",175 to "Eternal IV",325 to "Eternal X")) {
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
        assertEquals(0,reward(599999,3200.0,true))
        assertEquals(52,reward(600000,3299.99,true))
        assertEquals(32,reward(600000,3299.99,false))
        val days=setOf(today.minusDays(1),today.minusDays(2),today.minusDays(4))
        assertEquals(2,streak(days,today))
        assertEquals(3,streak(days+today+today,today))
        assertEquals(0,streak(days,today.plusDays(1)))
    }
    @Test fun pauseAndFilter() {
        val s=Session(0)
        fun point(t:Long,x:Double,error:Float=4f)=s.accept(Fix(0.0,x,t,error),t)
        assertTrue(point(10,0.0))
        assertFalse(point(1000,0.00001))
        assertFalse(point(1500,0.2))
        assertTrue(point(2000,0.00005))
        s.pause(3000)
        assertFalse(point(4000,0.01))
        assertEquals(3000L,s.elapsed(50000))
        s.resume(50000)
        assertFalse(s.accept(Fix(0.0,0.02,49999,3f),50001))
        assertTrue(point(50001,0.01))
        assertTrue(point(52000,0.01005))
        assertEquals(2,s.segments.size)
        assertEquals(5000L,s.elapsed(52000))
        assertFalse(point(53000,0.0101,45f))
        assertTrue(s.weak(53000))
        assertTrue(point(56000,0.013))
        assertEquals(11.12,s.meters,0.1)
        assertTrue(s.weak(68000))
    }
}
