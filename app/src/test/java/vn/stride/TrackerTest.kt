package vn.stride

import android.app.NotificationManager
import android.content.Intent
import android.location.Location
import android.os.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.time.Duration
import kotlinx.coroutines.flow.first

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[30])
class TrackerTest {
    @Test fun discardDoesNotSave() {
        val app=RuntimeEnvironment.getApplication()
        val controller=Robolectric.buildService(Tracker::class.java).create()
        fun history() = kotlinx.coroutines.runBlocking { Store.open(app).history().first() }
        val before=history()
        try {
            fun send(action:String) = controller.get().onStartCommand(Intent(action),0,1)
            send("start")
            send("finish")
            assertNotNull(Tracker.live.value?.reviewDay)
            assertEquals(before,history())
            send("discard")
            assertNull(Tracker.live.value)
            assertEquals(before,history())
        } finally {
            controller.destroy()
        }
    }
    @Test fun foregroundSession() {
        val app=RuntimeEnvironment.getApplication()
        Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION)
        val controller=Robolectric.buildService(Tracker::class.java).create()
        val service=controller.get()
        fun send(action:String) {
            service.onStartCommand(Intent(action),0,1)
        }
        fun waitMs(ms:Long)=Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        fun fix(lon:Double) {
            service.onLocationChanged(Location("gps").apply {
                latitude=10.0
                longitude=lon
                accuracy=3f
                elapsedRealtimeNanos=SystemClock.elapsedRealtimeNanos()
            })
        }
        send("start")
        assertNotNull(app.getSystemService(NotificationManager::class.java).activeNotifications.firstOrNull())
        fix(106.0)
        waitMs(2000)
        fix(106.00008)
        send("pause")
        val stopped=Tracker.live.value!!
        waitMs(5000)
        fix(106.02)
        assertEquals(stopped,Tracker.live.value)
        send("resume")
        fix(106.03)
        val power=app.getSystemService(PowerManager::class.java)
        Shadows.shadowOf(power).setIsInteractive(false)
        waitMs(3000)
        fix(106.03008)
        assertEquals(2,Tracker.live.value!!.path.size)
        assertEquals(17.5,Tracker.live.value!!.meters,0.2)
        assertEquals(5000.0,Tracker.live.value!!.ms.toDouble(),20.0)
        repeat(36) { i ->
            waitMs(5000)
            fix(106.03008+(i+1)*0.00005)
        }
        send("finish")
        send("finish")
        assertNotNull(Tracker.live.value?.reviewDay)
        assertNull(Tracker.live.value?.result)
        send("save")
        send("save")
        for(i in 1..200) {
            if(Tracker.live.value?.result!=null) break
            Thread.sleep(20)
            waitMs(50)
        }
        assertNotNull(Tracker.live.value?.result)
        val rewards=app.getSystemService(NotificationManager::class.java).activeNotifications.filter { it.id==2 }
        assertEquals(1,rewards.size)
        assertTrue(rewards.single().notification.extras.getString("android.title")!!.contains("+28 XP"))
        controller.destroy()
        Tracker.live.value=null
    }
}
