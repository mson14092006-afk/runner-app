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
import java.time.LocalDate

private val weekdays=listOf("T2","T3","T4","T5","T6","T7","CN")


@Composable fun TrainingCards(best:Records,open:(Run)->Unit,history:List<Run>?=null,today:LocalDate=LocalDate.now()) {
    val context=LocalContext.current
    var plan by remember { mutableStateOf(context.plan()) }
    var manualPin by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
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
    val card=Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface)
    Row(card.clickable { editing=true }.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(Icons.Rounded.NotificationsNone,null,Modifier.size(32.dp),tint=MaterialTheme.colorScheme.tertiary)
        Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
            Text("Nhắc chạy",fontSize=18.sp,fontWeight=FontWeight.Bold)
            if(!plan.enabled) Text("Đang tắt") else {
                Text(plan.time.toString(),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,fontSize=20.sp)
                Text(plan.days.sorted().joinToString(", ") { weekdays[it-1] })
            }
        }
        Icon(Icons.Rounded.Edit,"Sửa lịch nhắc",tint=MaterialTheme.colorScheme.primary)
    }
    if(blocked) TextButton({ context.notificationSettings() }) {
        Text("Mở cài đặt để bật thông báo")
    }
    Spacer(Modifier.height(12.dp))
    Column(card.padding(14.dp)) {
        Text("Thành tích",fontSize=19.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
        Text("Quãng đường và buổi chạy tốt nhất",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            PeriodTile("Tuần",best.week,history?.filter {
                it.day>=today.minusDays(today.dayOfWeek.value-1L).toString() &&
                    it.day<today.minusDays(today.dayOfWeek.value-1L).plusWeeks(1).toString()
            },Modifier.weight(1f),open)
            PeriodTile("Tháng",best.month,history?.filter {
                it.day>=today.withDayOfMonth(1).toString() && it.day<today.withDayOfMonth(1).plusMonths(1).toString()
            },Modifier.weight(1f),open)
        }
        HorizontalDivider(Modifier.padding(top=12.dp),color=MaterialTheme.colorScheme.outlineVariant)
        RecordRow("Kỷ lục cá nhân",best.personal,true,open)
    }
    TextButton({ manualPin=!context.pinRunWidget() },Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Widgets,null)
        Spacer(Modifier.width(8.dp))
        Text("Thêm tiện ích vào màn hình chính")
    }
    if(manualPin) Text("Nhấn giữ vùng trống trên màn hình chính, chọn Tiện ích, tìm My runner rồi kéo vào chỗ trống.",Modifier.padding(bottom=12.dp))
    if(editing) PlanDialog(plan,{ editing=false }) {
        plan=it
        context.savePlan(it)
        editing=false
        if(it.enabled && Build.VERSION.SDK_INT>=33 && !manager.areNotificationsEnabled())
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Composable private fun RecordRow(label:String,run:Run?,personal:Boolean,open:(Run)->Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled=run!=null) { run?.let(open) }
        .padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(if(personal) Icons.Rounded.Star else Icons.Rounded.EmojiEvents,null,tint=MaterialTheme.colorScheme.tertiary)
        Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
            Text(label,fontSize=15.sp)
            Text(run?.let { km(it.meters)+" km" } ?: "Chưa có",color=MaterialTheme.colorScheme.primary,
                fontWeight=FontWeight.Bold,fontSize=21.sp)
        }
        if(run!=null) Icon(Icons.Rounded.ChevronRight,"Xem đường chạy",tint=MaterialTheme.colorScheme.primary)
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
                if(draft.enabled && draft.days.isEmpty()) Text("Chọn ít nhất một ngày",color=MaterialTheme.colorScheme.tertiary)
                Text("Khi khóa máy, báo thức có thể hiện toàn màn hình. Khi đang dùng máy, Android có thể hiện thông báo nổi.")
                if(Build.VERSION.SDK_INT>=34) TextButton({ context.alarmAccess(true) }) {
                    Text("Quyền báo thức toàn màn hình")
                }
                if(Build.VERSION.SDK_INT>=31) TextButton({ context.alarmAccess(false) }) {
                    Text("Quyền báo thức đúng giờ")
                }
                TextButton({ context.startActivity(android.content.Intent(context,AlarmActivity::class.java)
                    .putExtra("preview",true)) }) { Text("Xem thử màn hình báo thức") }
                TextButton({ context.notificationSettings() }) { Text("Cài đặt âm thanh và rung") }
            }
        })
}

@Composable private fun PeriodTile(label:String,best:Run?,runs:List<Run>?,modifier:Modifier,open:(Run)->Unit) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp)) {
        Text(label,fontSize=16.sp,fontWeight=FontWeight.Bold)
        if(runs!=null) {
            Text("${km(runs.sumOf { it.meters })} km",fontSize=22.sp,fontWeight=FontWeight.ExtraBold,color=MaterialTheme.colorScheme.primary)
            Text("${runs.size} buổi · ${runs.map { it.day }.distinct().size} ngày",fontSize=12.sp)
            Text(duration(runs.sumOf { it.ms }),fontSize=13.sp)
        }
        Column(Modifier.fillMaxWidth().clickable(enabled=best!=null) { best?.let(open) }.padding(top=10.dp)) {
            Text(if(label=="Tuần") "Tốt nhất tuần" else "Tốt nhất tháng",fontSize=12.sp)
            Text(best?.let { "${km(it.meters)} km ›" } ?: "Chưa có",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
        }
    }
}
