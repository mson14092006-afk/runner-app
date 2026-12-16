package vn.stride

import androidx.room.Room
import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[30])
class StoreTest {
    @Test fun shortRunDoesNotUseDailyBonus() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(),Store::class.java).build()
        try {
            val dao=db.runs()
            val short=Run("short",1,"2026-12-14",179999,200.0)
            assertEquals(0,dao.finish(short,"").xp)
            assertTrue(dao.history().first().days().isEmpty())
            assertEquals(28,dao.finish(short.copy(id="ok",ms=180000),"").xp)
            assertEquals(8,dao.finish(short.copy(id="again",ms=180000),"").xp)
        } finally {
            db.close()
        }
    }
    @Test fun persistAndRetry() = runBlocking {
        val ctx:Context=RuntimeEnvironment.getApplication()
        fun db()=Room.databaseBuilder(ctx,Store::class.java,"check.db").build()
        val run=Run("one",1,"2026-12-14",600000L,2150.0)
        db().let {
            val dao=it.runs()
            assertTrue(dao.history().first().isEmpty())
            val attempts=List(3) { async(Dispatchers.IO) { dao.finish(run,"1,2|3,4") } }.awaitAll()
            assertTrue(attempts.all { r -> r.xp==61 && r.grew && r.record })
            val next=dao.finish(run.copy(id="two",meters=2010.0),"")
            assertFalse(next.grew || next.record)
            assertEquals(40,next.xp)
            it.close()
        }
        db().let {
            val runs=it.runs().history().first()
            assertEquals(2,runs.size)
            assertEquals(101,runs.sumOf { r -> r.xp })
            assertEquals(1,runs.days().size)
            assertEquals("1,2|3,4",it.runs().path("one"))
            it.close()
        }
    }
}
