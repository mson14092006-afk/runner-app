package vn.stride

import android.app.*
import android.content.*
import android.provider.Settings
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import java.time.ZonedDateTime

private const val CHANNEL="running_alarm"
private const val DISMISS="vn.stride.DISMISS"
private const val FIRE="vn.stride.REMIND"
internal const val ALARM_ID=301
private const val FLAGS=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

fun Context.dismissAlarm() = getSystemService(NotificationManager::class.java).cancel(ALARM_ID)

fun Context.alarmAccess(fullScreen:Boolean) {
    val action=if(fullScreen && Build.VERSION.SDK_INT>=34) Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT
        else Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
    try {
        startActivity(Intent(action,Uri.parse("package:$packageName")))
    } catch(_:ActivityNotFoundException) {
        Toast.makeText(this,"Máy không hỗ trợ mở trực tiếp mục này",Toast.LENGTH_LONG).show()
    }
}

fun Context.reminderChannel():NotificationChannel {
    val manager=getSystemService(NotificationManager::class.java)
    manager.getNotificationChannel(CHANNEL)?.let { return it }
    val old=manager.getNotificationChannel("run_reminders")
    val importance=if(old!=null && old.importance<NotificationManager.IMPORTANCE_DEFAULT)
        old.importance else NotificationManager.IMPORTANCE_HIGH
    manager.createNotificationChannel(NotificationChannel(CHANNEL,"Báo thức chạy bộ",importance).apply {
        enableVibration(old?.shouldVibrate() ?: true)
        val sound=if(old!=null && old.sound==null) null else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        setSound(sound,AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
    })
    return manager.getNotificationChannel(CHANNEL)
}

private fun Context.ring() {
    val manager=getSystemService(NotificationManager::class.java)
    val channel=reminderChannel()
    if(!manager.areNotificationsEnabled() || channel.importance==NotificationManager.IMPORTANCE_NONE) return
    val screen=PendingIntent.getActivity(this,ALARM_ID,Intent(this,AlarmActivity::class.java),FLAGS)
    val dismiss=PendingIntent.getBroadcast(this,ALARM_ID,
        Intent(this,Reminder::class.java).setAction(DISMISS),FLAGS)
    val builder=Notification.Builder(this,channel.id).setSmallIcon(R.drawable.runner)
        .setCategory(Notification.CATEGORY_ALARM)
        .setContentTitle("Đến giờ chạy bộ!").setContentText("Chạm để xem báo thức")
        .setContentIntent(screen).setOngoing(true).setTimeoutAfter(5*60_000L)
        .addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,
            R.drawable.runner),"Tôi đã biết",dismiss).build())
    if(Build.VERSION.SDK_INT<34 || manager.canUseFullScreenIntent()) builder.setFullScreenIntent(screen,true)
    val notification=builder.build()
    notification.flags=notification.flags or Notification.FLAG_INSISTENT
    try {
        manager.notify(ALARM_ID,notification)
    } catch(_:SecurityException) {
        // Quyền gửi thông báo có thể thay đổi trong lúc báo thức đến hạn.
    }
}

fun Context.notificationSettings() {
    val allowed=getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    startActivity(Intent(if(allowed) Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
        else Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE,packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID,reminderChannel().id))
}

// Android cancels exact alarms when access is revoked. Avoid replacing a
// delayed inexact alarm each time the user opens the app.
fun Context.restoreAfterAlarmPermissionChange() {
    if(Build.VERSION.SDK_INT<31 || !plan().enabled) return
    val previous=getSharedPreferences("training",Context.MODE_PRIVATE).getBoolean("scheduledExact",false)
    if(previous!=getSystemService(AlarmManager::class.java).canScheduleExactAlarms())
        refreshPlan(clear=false)
}

fun Context.refreshPlan(clear:Boolean=true) {
    val manager=getSystemService(AlarmManager::class.java)
    if(clear) dismissAlarm()
    val now=ZonedDateTime.now()
    val next=plan().next(now)?.toInstant()?.toEpochMilli() ?: 0L
    val pending=PendingIntent.getBroadcast(this,ALARM_ID,
        Intent(this,Reminder::class.java).setAction(FIRE).putExtra("due",next),FLAGS)
    manager.cancel(pending)
    if(next!=0L) {
        reminderChannel()
        var exact=Build.VERSION.SDK_INT<31 || manager.canScheduleExactAlarms()
        try {
            if(exact) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending)
            else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending)
        } catch(_:SecurityException) {
            exact=false
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending)
        }
        getSharedPreferences("training",Context.MODE_PRIVATE).edit().putBoolean("scheduledExact",exact).apply()
    }
    updateWidgets()
}

class Reminder:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) = with(context) {
        if(intent.action==DISMISS) {
            dismissAlarm()
            return@with
        }
        if(intent.action==FIRE) {
            val now=ZonedDateTime.now()
            val due=intent.getLongExtra("due",0)
            val schedule=plan()
            val today=now.toLocalDate().atTime(schedule.time).atZone(now.zone)
            if(schedule.enabled && now.dayOfWeek.value in schedule.days &&
                today.toInstant().toEpochMilli()==due && !today.isAfter(now)) ring()
        }
        refreshPlan(clear=false)
    }
}
