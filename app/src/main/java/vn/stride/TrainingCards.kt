package vn.stride

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.LocalTime

private val weekdays=listOf("T2","T3","T4","T5","T6","T7","CN")
private val orange=Color(0xffd36308)

@Composable fun TrainingCards(best:Records) {
    val context=LocalContext.current
    var plan by remember { mutableStateOf(context.plan()) }
    var editing by remember { mutableStateOf(false) }
    var month by rememberSaveable { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    val manager=context.getSystemService(NotificationManager::class.java)
    DisposableEffect(plan) {
        val lifecycle=(context as MainActivity).lifecycle
        val observer=androidx.lifecycle.LifecycleEventObserver { _, event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                blocked=plan.enabled && (!manager.areNotificationsEnabled() ||
                    context.reminderChannel().importance==NotificationManager.IMPORTANCE_NONE)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        blocked=!it
    }
    val card=Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xfffff8eb))
    Row(card.clickable { editing=true }.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(Icons.Rounded.NotificationsNone,null,Modifier.size(32.dp),tint=orange)
        Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
            Text("Nhắc chạy",fontSize=18.sp,fontWeight=FontWeight.Bold)
            Text(if(!plan.enabled) "Đang tắt" else
                "${plan.time} · "+plan.days.sorted().joinToString(", ") { weekdays[it-1] })
        }
        Icon(Icons.Rounded.Edit,"Sửa lịch nhắc",tint=Green)
    }
    if(blocked) TextButton({ context.notificationSettings() }) {
        Text("Thông báo bị chặn · Mở cài đặt")
    }
    Spacer(Modifier.height(12.dp))
    Column(card.padding(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Thành tích",Modifier.weight(1f),fontSize=19.sp,color=Green,fontWeight=FontWeight.Bold)
            listOf("Tuần","Tháng").forEachIndexed { i,label ->
                FilterChip(month==(i==1),{ month=i==1 },{ Text(label) },
                    colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Green,selectedLabelColor=Color.White))
            }
        }
        Row(Modifier.padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf(if(month) best.month else best.week,best.personal).forEachIndexed { i,run ->
                Column(Modifier.weight(1f)) {
                    Icon(if(i==0) Icons.Rounded.EmojiEvents else Icons.Rounded.Star,null,tint=orange)
                    Text(if(i==1) "Kỷ lục cá nhân" else if(month) "Tốt nhất tháng" else "Tốt nhất tuần",fontSize=14.sp)
                    Text(run?.let { km(it.meters)+" km" } ?: "Chưa có",color=Green,
                        fontWeight=FontWeight.Bold,fontSize=21.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    if(editing) PlanDialog(plan,{ editing=false }) {
        plan=it
        context.savePlan(it)
        editing=false
        if(it.enabled && Build.VERSION.SDK_INT>=33 && !manager.areNotificationsEnabled())
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Composable private fun PlanDialog(initial:RunPlan,close:()->Unit,save:(RunPlan)->Unit) {
    val context=LocalContext.current
    var draft by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest=close,title={ Text("Nhắc chạy") },
        confirmButton={ TextButton({ save(draft) },enabled=!draft.enabled || draft.days.isNotEmpty()) { Text("Lưu") } },
        dismissButton={ TextButton(close) { Text("Hủy") } },
        text={
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Bật nhắc chạy",Modifier.weight(1f))
                    Switch(draft.enabled,{ draft=draft.copy(enabled=it) })
                }
                OutlinedButton({
                    TimePickerDialog(context,{ _,h,m -> draft=draft.copy(time=LocalTime.of(h,m)) },
                        draft.time.hour,draft.time.minute,true).show()
                }) { Text("Chọn giờ  ${draft.time}",fontSize=20.sp) }
                weekdays.chunked(4).forEachIndexed { row,labels ->
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        labels.forEachIndexed { index,label ->
                            val day=row*4+index+1
                            val selected=day in draft.days
                            FilterChip(selected,{
                                draft=draft.copy(days=if(selected) draft.days-day else draft.days+day)
                            },{ Text(label) },Modifier.weight(1f))
                        }
                    }
                }
                if(draft.enabled && draft.days.isEmpty()) Text("Chọn ít nhất một ngày",color=orange)
                Text("Android có thể gửi trễ khi tiết kiệm pin. Âm thanh và rung theo cài đặt máy.")
                TextButton({ context.notificationSettings() }) { Text("Cài đặt âm thanh và rung") }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Checkbox(draft.hideRoute,{ draft=draft.copy(hideRoute=it) })
                    Text("Ẩn đường chạy trên tiện ích")
                }
            }
        })
}
