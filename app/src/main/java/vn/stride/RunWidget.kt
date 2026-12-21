package vn.stride

import android.app.*
import android.appwidget.*
import android.content.*
import kotlinx.coroutines.flow.first
import android.view.View
import android.widget.RemoteViews
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking
import kotlin.math.min

internal const val WIDGET_HOME="vn.stride.WIDGET_HOME"

internal fun Context.widgetIntent() =
    Intent(this,MainActivity::class.java).setAction(WIDGET_HOME).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

fun Context.pinRunWidget():Boolean {
    val manager=AppWidgetManager.getInstance(this)
    return try {
        manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(ComponentName(this,RunWidget::class.java),null,null)
    } catch(_:IllegalStateException) {
        false
    } catch(_:SecurityException) {
        false
    }
}

fun Context.updateWidgets() {
    sendBroadcast(Intent(this,RunWidget::class.java).setAction("vn.stride.UPDATE"))
}

fun nextLabel(now:ZonedDateTime,next:ZonedDateTime):String {
    val day=when(next.toLocalDate()) {
        now.toLocalDate() -> "hôm nay"
        now.toLocalDate().plusDays(1) -> "mai"
        else -> next.format(DateTimeFormatter.ofPattern("dd/MM"))
    }
    return "${next.toLocalTime()} $day"
}

class RunWidget:AppWidgetProvider() {
    companion object {
        private val worker=Executors.newSingleThreadExecutor()
    }

    override fun onReceive(context:Context,intent:Intent) {
        val app=context.applicationContext
        val manager=AppWidgetManager.getInstance(app)
        val ids=manager.getAppWidgetIds(ComponentName(app,RunWidget::class.java))
        val alarm=app.getSystemService(AlarmManager::class.java)
        val midnight=PendingIntent.getBroadcast(app,0,Intent(app,RunWidget::class.java)
            .setAction("vn.stride.MIDNIGHT"),PendingIntent.FLAG_IMMUTABLE)
        alarm.cancel(midnight)
        if(ids.isEmpty()) return
        val now=ZonedDateTime.now()
        val account=app.owner()
        val plan=app.plan()
        alarm.set(AlarmManager.RTC,
            now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli(),midnight)
        val result=goAsync()
        worker.execute {
            try {
                val runs=if(account==null) emptyList() else runBlocking { Store.open(app).history().first() }
                val data=weekCard(runs,now,plan,account!=null)
                val views=ids.associateWith { id ->
                    val options=manager.getAppWidgetOptions(id)
                    val width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,320)
                    val height=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,230)
                    widgetViews(app,data,width.coerceAtLeast(1),height.coerceAtLeast(1))
                }
                if(account==app.owner() && plan==app.plan()) {
                    views.forEach { (id,view) -> manager.updateAppWidget(id,view) }
                }
            } finally {
                result?.finish()
            }
        }
    }
}

internal data class WeekCard(
    val today:LocalDate,
    val week:List<LocalDate>,
    val completed:Set<LocalDate>,
    val count:Int,
    val lastDuration:String,
    val lastStart:String,
    val nextTime:String?,
    val nextDay:String?
) {
    val largeFlame get()=count>3
    val description get()=buildList {
        add("Chuỗi $count ngày")
        add("Tuần này")
        for(day in week) add("${day.dayOfMonth}/${day.monthValue}"+
            (if(day==today) " hôm nay" else "")+(if(day in completed) " đã chạy" else ""))
        add("Lần chạy gần nhất $lastDuration $lastStart")
        if(nextTime!=null) add("Lần chạy tới $nextTime $nextDay")
    }.joinToString(", ")
}

internal fun weekCard(history:List<Run>,now:ZonedDateTime,plan:RunPlan,signedIn:Boolean=true):WeekCard {
    val today=now.toLocalDate()
    val monday=today.minusDays(today.dayOfWeek.value-1L)
    val week=(0L..6L).map { monday.plusDays(it) }
    val runs=if(signedIn) history else emptyList()
    val saved=runs.mapTo(mutableSetOf()) { it.day }
    val last=runs.maxByOrNull { it.started }
    val lastStart=last?.let {
        val day=LocalDate.parse(it.day)
        val date=when(day) {
            today -> "Hôm nay"
            today.minusDays(1) -> "Hôm qua"
            else -> day.format(DateTimeFormatter.ofPattern("dd/MM"))
        }
        val time=Instant.ofEpochMilli(it.started).atZone(now.zone).format(DateTimeFormatter.ofPattern("HH:mm"))
        "$date lúc $time"
    }.orEmpty()
    val next=if(signedIn) plan.next(now) else null
    return WeekCard(today,week,week.filterTo(mutableSetOf()) { it.toString() in saved },
        streak(runs.days(),today),last?.let { duration(it.ms) } ?: if(signedIn) "Chưa có" else "Đăng nhập",
        lastStart,next?.toLocalTime()?.toString(),
        next?.let { nextLabel(now,it).substringAfter(' ').replaceFirstChar(Char::uppercase) })
}

private val frameIds=intArrayOf(
    R.id.fire_0, R.id.fire_1, R.id.fire_2,
    R.id.fire_3, R.id.fire_4, R.id.fire_5,
    R.id.fire_6, R.id.fire_7, R.id.fire_8,
    R.id.fire_9, R.id.fire_10, R.id.fire_11)
private val smallFrames=intArrayOf(
    R.drawable.widget_fire_small_0, R.drawable.widget_fire_small_1, R.drawable.widget_fire_small_2,
    R.drawable.widget_fire_small_3, R.drawable.widget_fire_small_4, R.drawable.widget_fire_small_5,
    R.drawable.widget_fire_small_6, R.drawable.widget_fire_small_7, R.drawable.widget_fire_small_8,
    R.drawable.widget_fire_small_9, R.drawable.widget_fire_small_10, R.drawable.widget_fire_small_11)
private val largeFrames=intArrayOf(
    R.drawable.widget_fire_large_0, R.drawable.widget_fire_large_1, R.drawable.widget_fire_large_2,
    R.drawable.widget_fire_large_3, R.drawable.widget_fire_large_4, R.drawable.widget_fire_large_5,
    R.drawable.widget_fire_large_6, R.drawable.widget_fire_large_7, R.drawable.widget_fire_large_8,
    R.drawable.widget_fire_large_9, R.drawable.widget_fire_large_10, R.drawable.widget_fire_large_11)

internal fun widgetViews(app:Context,data:WeekCard,width:Int,height:Int) =
    RemoteViews(app.packageName,R.layout.run_widget).apply {
        setOnClickPendingIntent(R.id.card,PendingIntent.getActivity(app,0,app.widgetIntent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        setContentDescription(R.id.card,data.description)
        val metrics=app.resources.displayMetrics
        // Keep the static bitmap below the launcher memory limit even on small screens.
        val pixels=min(960,min(metrics.widthPixels,(width*metrics.density).toInt())).coerceAtLeast(240)
        val ratio=(height.toFloat()/width).coerceIn(.48f,1.1f)
        setImageViewBitmap(R.id.week_card,drawWeekCard(app,data,pixels,ratio))
        val frames=if(data.largeFlame) largeFrames else smallFrames
        frameIds.forEachIndexed { i,id -> setImageViewResource(id,frames[i]) }
        setViewVisibility(R.id.flame,if(data.count>0) View.VISIBLE else View.GONE)
    }
