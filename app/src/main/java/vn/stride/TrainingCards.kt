package vn.stride

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import java.time.format.DateTimeFormatter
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
    AchievementCard(best,history,today,open)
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


/** A single period stays in focus; switching never changes the all-time record. */
@Composable fun AchievementCard(best:Records,history:List<Run>?,today:LocalDate,open:(Run)->Unit) {
    var month by rememberSaveable { mutableStateOf(false) }
    val monday=today.minusDays(today.dayOfWeek.value-1L)
    val first=today.withDayOfMonth(1)
    val shape=RoundedCornerShape(26.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)
        .border(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.6f),shape).padding(18.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.tertiaryContainer,RoundedCornerShape(14.dp)),
                contentAlignment=Alignment.Center) {
                Icon(Icons.Rounded.EmojiEvents,null,tint=MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Column(Modifier.weight(1f).padding(start=12.dp)) {
                Text("Thành tích",fontSize=21.sp,fontWeight=FontWeight.ExtraBold)
                Text("Mỗi bước chạy, một dấu mốc",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).selectableGroup().padding(4.dp),
            horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            listOf("Tuần","Tháng").forEachIndexed { i,label ->
                val selected=month==(i==1)
                val fill by animateColorAsState(if(selected) MaterialTheme.colorScheme.primary else Color.Transparent,label="Nền kỳ")
                val ink by animateColorAsState(if(selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,label="Chữ kỳ")
                Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(fill)
                    .selectable(selected=selected,role=Role.Tab,onClick={ month=i==1 })
                    .padding(vertical=12.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                    Icon(if(i==0) Icons.Rounded.DateRange else Icons.Rounded.CalendarMonth,null,Modifier.size(18.dp),tint=ink)
                    Spacer(Modifier.width(7.dp))
                    Text(label,color=ink,fontWeight=FontWeight.Bold,fontSize=15.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Crossfade(targetState=month,label="Chuyển thành tích") { monthly ->
            val start=if(monthly) first else monday
            val until=if(monthly) first.plusMonths(1) else monday.plusWeeks(1)
            val periodRuns=history?.filter { it.day>=start.toString() && it.day<until.toString() }
            val period=if(monthly) "tháng" else "tuần"
            val range=if(monthly) "Tháng ${today.monthValue}, ${today.year}" else
                "${start.format(DateTimeFormatter.ofPattern("dd/MM"))} – ${until.minusDays(1).format(DateTimeFormatter.ofPattern("dd/MM"))}"
            Column {
                Text(range,Modifier.padding(bottom=10.dp),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                BestRunCard("Tốt nhất $period",if(monthly) best.month else best.week,open)
                if(periodRuns!=null) {
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        PeriodStat("Tổng km",km(periodRuns.sumOf { it.meters }),Modifier.weight(1f))
                        PeriodStat("Buổi chạy",periodRuns.size.toString(),Modifier.weight(1f))
                        PeriodStat("Ngày chạy",periodRuns.map { it.day }.distinct().size.toString(),Modifier.weight(1f))
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top=18.dp,bottom=4.dp),color=MaterialTheme.colorScheme.outlineVariant)
        RecordRow("Kỷ lục cá nhân",best.personal,true,open)
    }
}

@Composable private fun BestRunCard(label:String,run:Run?,open:(Run)->Unit) {
    val colors=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
        .background(Brush.linearGradient(listOf(colors.primaryContainer,colors.surfaceVariant)))
        .clickable(enabled=run!=null) { run?.let(open) }.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),color=colors.onPrimaryContainer,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
            if(run!=null) Icon(Icons.Rounded.NorthEast,"Xem buổi chạy tốt nhất",Modifier.size(19.dp),tint=colors.onPrimaryContainer)
        }
        Row(Modifier.padding(top=8.dp),verticalAlignment=Alignment.Bottom) {
            Text(run?.let { km(it.meters) } ?: "—",color=colors.onPrimaryContainer,fontSize=42.sp,
                fontWeight=FontWeight.Black,letterSpacing=(-1).sp)
            Text(" km",Modifier.padding(bottom=7.dp),color=colors.onPrimaryContainer,fontSize=18.sp)
        }
        if(run==null) Text("Lưu buổi chạy đầu tiên để ghi dấu mốc",fontSize=12.sp,color=colors.onPrimaryContainer)
        else Row(Modifier.padding(top=8.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Rounded.Timer,null,Modifier.size(15.dp),tint=colors.onPrimaryContainer)
            Text(" ${duration(run.ms)}",fontSize=13.sp,color=colors.onPrimaryContainer)
            Spacer(Modifier.width(14.dp))
            Icon(Icons.Rounded.Speed,null,Modifier.size(15.dp),tint=colors.onPrimaryContainer)
            Text(" ${speed(run.meters,run.ms)} km/h",fontSize=13.sp,color=colors.onPrimaryContainer)
        }
    }
}

@Composable private fun PeriodStat(label:String,value:String,modifier:Modifier) {
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally) {
        Text(value,fontSize=20.sp,fontWeight=FontWeight.ExtraBold,color=MaterialTheme.colorScheme.primary)
        Text(label,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
