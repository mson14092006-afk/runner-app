package vn.stride

import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.location.*
import android.hardware.*
import android.os.*
import android.os.SystemClock.elapsedRealtime
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import java.util.UUID

data class Live(val ms:Long=0, val meters:Double=0.0, val paused:Boolean=false,
                val weak:Boolean=true, val path:List<List<Fix>> = emptyList(),
                val reviewDay:String?=null, val abnormal:Boolean=false,
                val saving:Boolean=false, val error:String?=null, val result:Run?=null)

class Tracker:Service(),LocationListener,SensorEventListener {
    companion object {
        val live = MutableStateFlow<Live?>(null)
    }
    private val scope = CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }
    private val sensors by lazy { getSystemService(SensorManager::class.java) }
    override fun onSensorChanged(event:SensorEvent) { session.step(event.timestamp/1000000) }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int) {}
    private fun stopTracking() {
        session.pause()
        gps.removeUpdates(this)
        sensors.unregisterListener(this)
    }
    private val session = Session(elapsedRealtime())
    private val run = Run(UUID.randomUUID().toString(),System.currentTimeMillis(),LocalDate.now().toString(),0,0.0)
    private var started=false
    private var state=Live()
    override fun onBind(intent:Intent?)=null

    private fun publish() {
        val now=elapsedRealtime()
        state=state.copy(ms=session.elapsed,abnormal=session.abnormal,meters=session.meters,paused=session.paused,weak=session.weak(now))
        live.value=state
    }

    private fun celebrate(result:Run,total:Long) {
        if(!notifications.areNotificationsEnabled())return
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
        val before=Progress(total-result.xp)
        val after=Progress(total)
        val name=character(owner() ?: "guest")
        val title=if(after.level>before.level) "Chúc mừng $name lên cấp ${after.level}!" else "Chúc mừng $name nhận +${result.xp} XP!"
        val info="Cấp ${after.level}\n${after.current.name}\nTổng $total XP"
        notifications.createNotificationChannel(NotificationChannel("rewards","XP và lên cấp",NotificationManager.IMPORTANCE_DEFAULT))
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val message=Notification.Builder(this,"rewards")
            .setSmallIcon(R.drawable.ic_reward)
            .setContentTitle(title).setContentText(info)
            .setStyle(Notification.BigTextStyle().bigText(info))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(open).setAutoCancel(true).setOnlyAlertOnce(true).build()
        notifications.notify(result.id,2,message)
    }

    private fun notification():Notification {
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this,"running")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(when { state.reviewDay!=null -> "Chờ lưu buổi tập"; session.paused -> "Đã tạm dừng"; else -> "Đang ghi buổi chạy" })
            .setContentText("Chạm để xem lộ trình và điều khiển")
            .setContentIntent(open).setOngoing(true).build()
    }

    private fun listen() {
        val detector=sensors.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        session.checkSteps=detector!=null && (Build.VERSION.SDK_INT<29 ||
            checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED) &&
            sensors.registerListener(this,detector,SensorManager.SENSOR_DELAY_NORMAL)
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED &&
            LocationManager.GPS_PROVIDER in gps.allProviders) {
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this)
        }
    }

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(state.saving || state.result!=null || (state.reviewDay!=null && intent?.action !in listOf("save","discard"))) return START_NOT_STICKY
        if(!started) {
            if(intent?.action!="start") {
                stopSelf()
                return START_NOT_STICKY
            }
            notifications.createNotificationChannel(NotificationChannel("running","Buổi chạy",NotificationManager.IMPORTANCE_LOW))
            startForeground(1,notification())
            started=true
            listen()
            scope.launch {
                while(isActive) {
                    publish()
                    delay(500)
                }
            }
        }
        when(intent?.action) {
            "pause" -> {
                stopTracking()
            }
            "resume" -> {
                session.resume(elapsedRealtime())
                listen()
            }
            "finish" -> {
                stopTracking()
                state=state.copy(reviewDay=run.day)
            }
            "discard" -> {
                if(state.reviewDay==null) return START_NOT_STICKY
                scope.cancel()
                live.value=null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            "save" -> {
                if(state.reviewDay==null) return START_NOT_STICKY
                state=state.copy(saving=true,error=null)
                publish()
                val snapshot=state
                scope.launch {
                    try {
                        val (result,total)=withContext(Dispatchers.IO) {
                            val path=snapshot.path.joinToString("|") { segment ->
                                segment.joinToString(";") { "${it.lat},${it.lon}" }
                            }
                            val dao=Store.open(applicationContext)
                            val total=dao.totalXp()
                            val saved=dao.finish(run.copy(ms=snapshot.ms,meters=snapshot.meters),path)
                            saved to total+saved.xp
                        }
                        state=state.copy(result=result)
                        live.value=state
                        updateWidgets()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        if(result.xp>0) try {
                            celebrate(result,total)
                        } catch(e:SecurityException) {
                            android.util.Log.w("Tracker","Không có quyền gửi thông báo")
                        }
                        stopSelf()
                    } catch(e:Exception) {
                        state=state.copy(saving=false,error="Chưa lưu được, hãy thử lại")
                        publish()
                    }
                }
            }
        }
        publish()
        notifications.notify(1,notification())
        return START_NOT_STICKY
    }
    override fun onLocationChanged(location:Location) {
        if(session.paused) return
        val p=Fix(location.latitude,location.longitude,location.elapsedRealtimeNanos/1000000,location.accuracy)
        if(session.accept(p,elapsedRealtime())) {
            state=state.copy(path=session.segments.map { it.toList() })
        }
        publish()
    }
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?) {}
    override fun onProviderEnabled(provider:String) {}
    override fun onProviderDisabled(provider:String) {}
    override fun onDestroy() {
        scope.cancel()
        sensors.unregisterListener(this)
        gps.removeUpdates(this)
        if(state.result==null) live.value=null
        super.onDestroy()
    }
}
