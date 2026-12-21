package vn.stride

import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.view.View
import android.widget.RemoteViews
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking
import kotlin.math.*

internal const val WIDGET_RUN="vn.stride.WIDGET_RUN"

internal fun Context.widgetIntent(runId:String?) =
    Intent(this,MainActivity::class.java).setAction(WIDGET_RUN)
        .putExtra(WIDGET_RUN,runId).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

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
        val next=plan.next(now)
        if(next!=null) alarm.set(AlarmManager.RTC,
            now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli(),midnight)
        val result=goAsync()
        worker.execute {
            try {
                val dao=if(account!=null) Store.open(app) else null
                val run=runBlocking { dao?.latest() }
                val bitmap=if(run!=null && !plan.hideRoute) {
                    runBlocking { dao?.path(run.id) }?.let(::thumbnail)
                } else null
                val summary=when {
                    account==null -> "Mở My runner để đăng nhập"
                    run==null -> "Lưu buổi chạy đầu tiên"
                    else -> "${km(run.meters)} km    ${duration(run.ms)}"
                }
                val views=ids.associateWith { id ->
                    val options=manager.getAppWidgetOptions(id)
                    val compact=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,250)<220 ||
                        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,180)<155
                    widgetViews(app,summary,bitmap,compact,next?.let { nextLabel(now,it) },run?.id)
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

internal fun widgetViews(app:Context,summary:String,bitmap:Bitmap?,compact:Boolean,next:String?,runId:String?=null) =
    RemoteViews(app.packageName,R.layout.run_widget).apply {
        setOnClickPendingIntent(R.id.card,PendingIntent.getActivity(app,0,app.widgetIntent(runId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        setTextViewText(R.id.summary,summary)
        setViewVisibility(R.id.title,if(compact) View.GONE else View.VISIBLE)
        setTextViewTextSize(R.id.summary,android.util.TypedValue.COMPLEX_UNIT_SP,if(compact) 15f else 20f)
        setViewVisibility(R.id.route,if(bitmap==null) View.GONE else View.VISIBLE)
        if(bitmap==null) setImageViewResource(R.id.route,0)
        else setImageViewBitmap(R.id.route,bitmap)
        setViewVisibility(R.id.footer,if(next==null) View.GONE else View.VISIBLE)
        setTextViewText(R.id.next_time,next.orEmpty())
    }

internal fun thumbnail(path:String):Bitmap? {
    val segments=path.split('|').map { section ->
        section.split(';').mapNotNull { point ->
            val lat=point.substringBefore(',').toDoubleOrNull() ?: return@mapNotNull null
            val lon=point.substringAfter(',',"").toDoubleOrNull() ?: return@mapNotNull null
            if(lat in -90.0..90.0 && lon in -180.0..180.0) lat to lon else null
        }
    }
    val points=segments.flatten()
    if(points.isEmpty()) return null
    val lat=(points.minOf { it.first }+points.maxOf { it.first })/2
    val lon=(points.minOf { it.second }+points.maxOf { it.second })/2
    val ratio=cos(Math.toRadians(lat))
    val scale=min(286/max(1e-9,points.maxOf { it.second-lon }*ratio),
        94/max(1e-9,points.maxOf { it.first-lat }))
    fun x(p:Pair<Double,Double>)=(310+(p.second-lon)*scale*ratio).toFloat()
    fun y(p:Pair<Double,Double>)=(118-(p.first-lat)*scale).toFloat()
    val bitmap=Bitmap.createBitmap(620,236,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bitmap)
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color=0xfff7e9d4.toInt()
    }
    canvas.drawRoundRect(0f,0f,620f,236f,25f,25f,paint)
    paint.color=0xff105b39.toInt()
    paint.strokeWidth=8f
    paint.strokeJoin=Paint.Join.ROUND
    paint.strokeCap=Paint.Cap.ROUND
    paint.style=Paint.Style.STROKE
    segments.filter { it.isNotEmpty() }.forEach { part ->
        val line=Path()
        line.moveTo(x(part.first()),y(part.first()))
        for(i in 1..part.lastIndex) line.lineTo(x(part[i]),y(part[i]))
        canvas.drawPath(line,paint)
    }
    paint.style=Paint.Style.FILL
    fun marker(point:Pair<Double,Double>,tint:Int) {
        paint.color=Color.WHITE
        canvas.drawCircle(x(point),y(point),18f,paint)
        paint.color=tint
        canvas.drawCircle(x(point),y(point),12f,paint)
    }
    marker(points.first(),0xff20854a.toInt())
    marker(points.last(),0xffed790d.toInt())
    return bitmap
}
