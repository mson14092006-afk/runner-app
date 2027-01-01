package vn.stride

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.time.LocalTime

class AlarmActivity:ComponentActivity() {
    private var preview by mutableStateOf(false)

    override fun onNewIntent(intent:Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        preview=intent.getBooleanExtra("preview",false)
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        preview=intent.getBooleanExtra("preview",false)
        if(Build.VERSION.SDK_INT>=27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        enableEdgeToEdge()
        setContent {
            BackHandler { acknowledge() }
            var clock by remember { mutableStateOf(LocalTime.now()) }
            LaunchedEffect(preview) {
                val manager=getSystemService(NotificationManager::class.java)
                while(true) {
                    delay(1000)
                    if(!preview && manager.activeNotifications.none { it.id==ALARM_ID }) {
                        finish()
                        break
                    }
                    clock=LocalTime.now()
                }
            }
            RunnerTheme {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()
                    .verticalScroll(rememberScrollState()).padding(vertical=28.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                    Text(if(preview) "Xem thử báo thức" else "My runner",color=MaterialTheme.colorScheme.primary,fontSize=20.sp)
                    Text(clock.withSecond(0).withNano(0).toString(),color=MaterialTheme.colorScheme.primary,
                        fontSize=64.sp,fontWeight=FontWeight.ExtraBold)
                    Landscape(Modifier.fillMaxWidth().aspectRatio(360f/170))
                    Text("Đến giờ chạy bộ!",Modifier.padding(vertical=24.dp),color=MaterialTheme.colorScheme.primary,
                        fontSize=30.sp,fontWeight=FontWeight.Bold)
                    Box(Modifier.padding(horizontal=24.dp)) {
                        Action("Tôi đã biết",Icons.Rounded.Check,::acknowledge)
                    }
                }
            }
        }
    }

    private fun acknowledge() {
        if(!preview) dismissAlarm()
        finish()
    }
}
