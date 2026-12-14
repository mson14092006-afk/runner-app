package vn.stride

import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.location.*
import android.os.*
import android.os.SystemClock.elapsedRealtime
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import java.util.UUID

data class Live(val ms:Long=0, val meters:Double=0.0, val paused:Boolean=false,
                val weak:Boolean=true, val path:List<List<Fix>> = emptyList(),
                val saving:Boolean=false, val error:String?=null, val result:Run?=null)

class Tracker:Service(),LocationListener {
    companion object {
        val live = MutableStateFlow<Live?>(null)
    }
    private val scope = CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }
    private val session = Session(elapsedRealtime())
    private val run = Run(UUID.randomUUID().toString(),System.currentTimeMillis(),LocalDate.now().toString(),0,0.0)
    private var started=false
    private var state=Live()
    override fun onBind(intent:Intent?)=null

    private fun publish() {
        val now=elapsedRealtime()
        state=state.copy(ms=session.elapsed(now),meters=session.meters,paused=session.paused,weak=session.weak(now))
        live.value=state
    }

    private fun notification():Notification {
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this,"running")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(if(session.paused) "Đã tạm dừng" else "Đang ghi buổi chạy")
            .setContentText("Chạm để xem lộ trình và điều khiển")
            .setContentIntent(open).setOngoing(true).build()
    }

    private fun listen() {
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED &&
            LocationManager.GPS_PROVIDER in gps.allProviders) {
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this)
        }
    }

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(state.saving) return START_NOT_STICKY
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
                session.pause(elapsedRealtime())
                gps.removeUpdates(this)
            }
            "resume" -> {
                session.resume(elapsedRealtime())
                listen()
            }
            "finish" -> {
                session.pause(elapsedRealtime())
                gps.removeUpdates(this)
                state=state.copy(saving=true,error=null)
                publish()
                val snapshot=state
                scope.launch {
                    try {
                        val result=withContext(Dispatchers.IO) {
                            val path=snapshot.path.joinToString("|") { segment ->
                                segment.joinToString(";") { "${it.lat},${it.lon}" }
                            }
                            Store.open(applicationContext).finish(run.copy(ms=snapshot.ms,meters=snapshot.meters),path)
                        }
                        state=state.copy(result=result)
                        live.value=state
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } catch(e:Exception) {
                        state=state.copy(saving=false,error="Chưa lưu được. Hãy thử kết thúc lại.")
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
        gps.removeUpdates(this)
        if(state.result==null) live.value=null
        super.onDestroy()
    }
}
