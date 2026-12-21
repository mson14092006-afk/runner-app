package vn.stride

import android.app.*
import android.content.*
import android.provider.Settings
import java.time.ZonedDateTime

private const val CHANNEL="run_reminders"
private const val FIRE="vn.stride.REMIND"
private const val NOTICE=301
private const val FLAGS=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

fun Context.openRunner()=PendingIntent.getActivity(this,NOTICE,
    Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),FLAGS)

fun Context.reminderChannel():NotificationChannel {
    val manager=getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(NotificationChannel(CHANNEL,"Nhắc chạy",
        NotificationManager.IMPORTANCE_DEFAULT).apply { enableVibration(true) })
    return manager.getNotificationChannel(CHANNEL)
}

fun Context.notificationSettings() {
    val allowed=getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    startActivity(Intent(if(allowed) Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
        else Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE,packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID,reminderChannel().id))
}

fun Context.refreshPlan(clear:Boolean=true) {
    val manager=getSystemService(AlarmManager::class.java)
    if(clear) getSystemService(NotificationManager::class.java).cancel(NOTICE)
    val now=ZonedDateTime.now()
    val next=plan().next(now)?.toInstant()?.toEpochMilli() ?: 0L
    val pending=PendingIntent.getBroadcast(this,NOTICE,
        Intent(this,Reminder::class.java).setAction(FIRE).putExtra("due",next),FLAGS)
    manager.cancel(pending)
    if(next!=0L) {
        reminderChannel()
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending)
    }
    updateWidgets()
}

class Reminder:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) = with(context) {
        if(intent.action==FIRE) {
            val now=ZonedDateTime.now()
            val due=intent.getLongExtra("due",0)
            val schedule=plan()
            val today=now.toLocalDate().atTime(schedule.time).atZone(now.zone)
            val manager=getSystemService(NotificationManager::class.java)
            if(schedule.enabled && now.dayOfWeek.value in schedule.days &&
                today.toInstant().toEpochMilli()==due && !today.isAfter(now) &&
                manager.areNotificationsEnabled()) {
                val notice=Notification.Builder(this,reminderChannel().id)
                    .setSmallIcon(R.drawable.runner).setContentTitle("Đến giờ chạy rồi!")
                    .setContentText("Mở My runner khi bạn sẵn sàng.")
                    .setContentIntent(openRunner()).setAutoCancel(true).build()
                try {
                    manager.notify(NOTICE,notice)
                } catch(_:SecurityException) {
                    // Quyền có thể bị thu hồi ngay trước khi gửi.
                }
            }
        }
        refreshPlan(clear=false)
    }
}
