package vn.stride

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.ViewFlipper
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[30],qualifiers="w390dp-h840dp-xxhdpi")
class WeekCardTest {
    private val now=ZonedDateTime.parse("2026-12-17T07:02:00+07:00[Asia/Ho_Chi_Minh]")
    private val plan=RunPlan(enabled=true,days=(1..7).toSet())
    private fun run(daysAgo:Long,ms:Long=1680000):Run {
        val start=now.minusDays(daysAgo).withHour(6).withMinute(30)
        return Run("run$daysAgo",start.toInstant().toEpochMilli(),start.toLocalDate().toString(),ms,4200.0)
    }

    @Test fun savedDaysAndQualifyingStreakAreIndependent() {
        val runs=listOf(run(1),run(3),run(2),run(0,60000),run(0,30000))
        val small=weekCard(runs,now,plan)
        assertEquals(4,small.completed.size)
        assertEquals(3,small.count)
        assertFalse(small.largeFlame)
        val large=weekCard(runs.dropLast(2)+run(0),now,plan)
        assertEquals(4,large.count)
        assertTrue(large.largeFlame)
        assertEquals("28:00",large.lastDuration)
        assertEquals("Hôm nay lúc 06:30",large.lastStart)
        assertEquals("06:30",large.nextTime)
        assertEquals("Mai",large.nextDay)
    }

    @Test fun mondayRollsOverWithoutResettingStreakOrLeakingAccount() {
        val monday=now.plusDays(4)
        val history=listOf(run(-3),run(-2),run(-1),run(0))
        val data=weekCard(history,monday,RunPlan())
        assertEquals(monday.toLocalDate(),data.week.first())
        assertTrue(data.completed.isEmpty())
        assertEquals(4,data.count)
        assertNull(data.nextTime)
        val loggedOut=weekCard(history,monday,plan,false)
        assertEquals("Đăng nhập",loggedOut.lastDuration)
        assertEquals(0,loggedOut.count)
        assertNull(loggedOut.nextTime)
    }

    @Test fun launcherRendersAnimationAndClearsPreviousAccountOnReuse() {
        val app=RuntimeEnvironment.getApplication()
        val data=weekCard((0L..3L).map { run(it) },now,plan)
        val root=widgetViews(app,data,340,248).apply(app,FrameLayout(app))
        val flame=root.findViewById<ViewFlipper>(R.id.flame)
        assertEquals(View.VISIBLE,flame.visibility)
        assertTrue(flame.isAutoStart)
        assertEquals(12,flame.childCount)
        assertTrue(root.contentDescription.contains("Chuỗi 4 ngày"))
        fun exact(n:Int)=View.MeasureSpec.makeMeasureSpec(n,View.MeasureSpec.EXACTLY)
        root.measure(exact(960),exact(700))
        root.layout(0,0,960,700)
        assertTrue(flame.width in 215..225 && flame.height in 225..235)
        val bitmap=Bitmap.createBitmap(960,700,Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val file=java.io.File("build/reports/widget-preview.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        val initial=flame.displayedChild
        flame.showNext()
        assertEquals((initial+1)%12,flame.displayedChild)
        widgetViews(app,weekCard(emptyList(),now,RunPlan()),210,140).reapply(app,root)
        assertEquals(View.GONE,flame.visibility)
        assertFalse(root.contentDescription.contains("06:30"))
        assertTrue(root.performClick())
        assertEquals(WIDGET_HOME,Shadows.shadowOf(app).nextStartedActivity.action)
    }
}
