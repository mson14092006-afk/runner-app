package vn.stride

import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[30])
class AccountTest {
    @Test fun separateAccounts() = runBlocking {
        val context=RuntimeEnvironment.getApplication()
        val first="first@example.org"
        val second="second@example.org"
        assertNull(context.authenticate(first,"passOne1",true," Sơn "))
        Store.open(context).finish(Run("a",1,"2026-12-14",600000,4000.0),"")
        val plan=RunPlan(enabled=true,days=setOf(2,6))
        context.savePlan(plan)
        assertNull(context.authenticate(second,"passTwo2",true,"Mi"))
        assertNull(Store.open(context).find("a"))
        assertEquals(RunPlan(),context.plan())
        val today=java.time.LocalDate.parse("2026-12-14")
        assertNull(records(Store.open(context).history().first(),today).personal)
        assertNotNull(context.authenticate(first,"incorrect",false))
        assertEquals(second,context.owner())
        assertEquals("Mi",context.character(second))
        assertNull(context.authenticate(first,"passOne1",false))
        assertEquals("Sơn",context.character(first))
        assertEquals(plan,context.plan())
        val run=Store.open(context).latest()
        assertEquals(Records(run,run,run),records(Store.open(context).history().first(),today))
        assertEquals(80,Store.open(context).find("a")!!.xp)
    }
}
