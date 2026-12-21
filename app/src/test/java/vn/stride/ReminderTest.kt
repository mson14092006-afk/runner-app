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
}
