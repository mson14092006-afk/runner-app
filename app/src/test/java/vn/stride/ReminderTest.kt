package vn.stride

import android.app.*
import android.content.Intent
import android.view.View
import android.widget.*
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[30])
class ReminderTest {
    @Test fun restoreFireAndCancel() {
        val app=RuntimeEnvironment.getApplication()
        app.accounts().edit().putString("active","guest").apply()
        val now=ZonedDateTime.now().withSecond(0).withNano(0)
        val plan=RunPlan(true,now.toLocalTime(),setOf(now.dayOfWeek.value))
        app.savePlan(plan)
        val alarms=Shadows.shadowOf(app.getSystemService(AlarmManager::class.java))
        val manager=app.getSystemService(NotificationManager::class.java)
        val receiver=Reminder()
        receiver.onReceive(app,Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(1,alarms.scheduledAlarms.size)
        val fire=Intent("vn.stride.REMIND").putExtra("due",now.toInstant().toEpochMilli())
        receiver.onReceive(app,fire)
        val alarm=manager.activeNotifications.single().notification
        assertNotNull(alarm.contentIntent)
        assertNotNull(alarm.fullScreenIntent)
        assertEquals(Notification.CATEGORY_ALARM,alarm.category)
        assertEquals("Tôi đã biết",alarm.actions.single().title.toString())
        alarm.actions.single().actionIntent.send()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue(manager.activeNotifications.isEmpty())
        assertTrue(app.plan().enabled)
        assertNull(Tracker.live.value)
        assertEquals(1,alarms.scheduledAlarms.size)
        app.savePlan(plan.copy(enabled=false))
        receiver.onReceive(app,fire)
        assertTrue(manager.activeNotifications.isEmpty())
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test fun footerHasSeparateLinesAndClearsOnReuse() {
        val app=RuntimeEnvironment.getApplication()
        val views=widgetViews(app,"5,00 km    30:00",thumbnail("10,106"),false,"06:30 mai")
        val root=views.apply(app,FrameLayout(app))
        val footer=root.findViewById<LinearLayout>(R.id.footer)
        val time=root.findViewById<TextView>(R.id.next_time)
        assertEquals(View.VISIBLE,footer.visibility)
        assertEquals(LinearLayout.VERTICAL,footer.orientation)
        assertEquals("Lần chạy tới",(footer.getChildAt(0) as TextView).text.toString())
        assertSame(time,footer.getChildAt(1))
        assertEquals("06:30 mai",time.text.toString())
        assertTrue(time.textSize>(footer.getChildAt(0) as TextView).textSize)
        widgetViews(app,"Lưu buổi chạy đầu tiên",null,true,null).reapply(app,root)
        assertEquals(View.GONE,footer.visibility)
        assertTrue(time.text.isEmpty())
        assertNull(root.findViewById<ImageView>(R.id.route).drawable)
        assertEquals(View.GONE,root.findViewById<View>(R.id.title).visibility)
    }

    @Test fun routePreviewHandlesEmptySingleAndSplitPaths() {
        assertNull(thumbnail(""))
        assertNotNull(thumbnail("10.1,106.5"))
        assertNotNull(thumbnail("10.1,106.5;10.2,106.6|10.4,106.9;10.5,107.0"))
    }
}
