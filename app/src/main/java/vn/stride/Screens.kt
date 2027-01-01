package vn.stride

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.*

import androidx.compose.runtime.saveable.rememberSaveable
import java.util.Locale
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

val vi=Locale.forLanguageTag("vi-VN")
fun km(m:Double)="%.2f".format(vi,m/1000)
fun duration(ms:Long):String {
    val s=ms/1000
    return (if(s>=3600) "${s/3600}:" else "")+"%02d:%02d".format(Locale.US,s/60%60,s%60)
}
fun speed(m:Double,ms:Long)="%.1f".format(vi,if(ms==0L) 0.0 else m*3600/ms)

@Composable fun Heading(title:String) {
    Text(title,Modifier.padding(horizontal=20.dp,vertical=14.dp),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.ExtraBold,fontSize=30.sp)
}

@Composable fun Action(label:String,icon:ImageVector,click:()->Unit) {
    Button(click,Modifier.fillMaxWidth().heightIn(min=58.dp),shape=RoundedCornerShape(18.dp)) {
        Icon(icon,null)
        Spacer(Modifier.width(10.dp))
        Text(label,fontSize=21.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable fun Stats(m:Double,ms:Long,large:Boolean=false,showPace:Boolean=false) {
    var pace by rememberSaveable(showPace) { mutableStateOf(showPace) }
    val rate=if(!pace) speed(m,ms) else if(m<1) "—" else duration((ms/m).roundToLong()*1000)
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf(Icons.Rounded.LocationOn,Icons.Rounded.Timer,Icons.Rounded.Speed).forEachIndexed { i,icon ->
            val value=listOf(km(m),duration(ms),rate)[i]
            Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                .background(if(large) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                .then(if(i==2) Modifier.clickable { pace=!pace } else Modifier)
                .padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Icon(icon,listOf("Quãng đường","Thời gian","Đổi vận tốc và pace")[i],tint=MaterialTheme.colorScheme.primary)
                Text(value,fontWeight=FontWeight.ExtraBold,fontSize=(if(value.length>6) 17 else if(large) 25 else 20).sp,maxLines=1)
                Text(listOf("km","Thời gian",if(pace) "phút/km ⇄" else "km/h ⇄")[i],fontSize=13.sp)
            }
        }
    }
}

@Composable fun Meter(value:Long,max:Long) {
    LinearProgressIndicator(progress={value.toFloat()/max},modifier=Modifier.fillMaxWidth().padding(top=8.dp).height(9.dp).clip(CircleShape),
        color=MaterialTheme.colorScheme.primary,trackColor=MaterialTheme.colorScheme.outlineVariant)
}

@Composable fun Rank(p:Progress, click:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick=click).padding(16.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Emblem(p.badges.indexOf(p.current),72.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text("Cấp ${p.level}",fontWeight=FontWeight.ExtraBold,fontSize=21.sp)
            Text(p.current.name,fontSize=18.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
            Meter(p.earned,p.need)
            Text("${p.earned}/${p.need} XP",Modifier.padding(top=4.dp),fontSize=14.sp)
        }
    }
}

@Composable fun Home(name:String,runs:List<Run>,today:LocalDate,p:Progress,count:Int,tab:(Int)->Unit,start:()->Unit,open:(Run)->Unit) {
    val last=runs.firstOrNull()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(end=18.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Heading("My runner") }
            ThemeToggle()
        }
        Text("Chào $name!",Modifier.padding(start=20.dp,end=20.dp,bottom=6.dp),fontSize=19.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.SemiBold)
        Box(Modifier.fillMaxWidth().height(180.dp)) {
            Landscape(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(130.dp))
            Column(Modifier.align(Alignment.TopCenter).clickable { tab(1) },horizontalAlignment=Alignment.CenterHorizontally) {
                if(count>0) {
                    Flame(76.dp)
                    Chain(count)
                } else {
                    Spacer(Modifier.height(20.dp))
                    Text("Sẵn sàng chạy?",fontWeight=FontWeight.ExtraBold,fontSize=26.sp,color=MaterialTheme.colorScheme.primary)
                    Text("Vận động 3 phút để bắt đầu chuỗi",fontSize=15.sp)
                }
            }
        }
        Column(Modifier.offset(y=(-16).dp).background(MaterialTheme.colorScheme.background,RoundedCornerShape(28.dp)).padding(18.dp)) {
            val longest=remember(runs) { longestStreak(runs.days()) }
            Row(Modifier.fillMaxWidth().padding(bottom=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                StreakTile("Chuỗi hiện tại",count,Icons.Rounded.LocalFireDepartment,Modifier.weight(1f))
                StreakTile("Chuỗi dài nhất",longest,Icons.Rounded.EmojiEvents,Modifier.weight(1f))
            }
            Action("Bắt đầu chạy",Icons.Rounded.PlayArrow,start)
            Spacer(Modifier.height(16.dp))
            Rank(p) { tab(2) }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().clickable(enabled=last!=null) { last?.let(open) },horizontalArrangement=Arrangement.SpaceBetween) {
                Text("Lần chạy gần nhất",fontWeight=FontWeight.Bold,fontSize=19.sp)
                if(last!=null) Icon(Icons.Rounded.ChevronRight,"Xem buổi chạy")
            }
            if(last==null) Text("Chưa có buổi chạy nào",Modifier.padding(vertical=24.dp))
            else Stats(last.meters,last.ms)
            Spacer(Modifier.height(8.dp))
            TrainingCards(remember(runs,today) { records(runs,today) },open,runs,today)
        }
    }
}

@Composable fun Profile(p:Progress,account:String,logout:()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("Danh hiệu chạy bộ")
        Column(Modifier.padding(horizontal=16.dp)) {
            Rank(p) {}
            Text("Tổng ${p.total} XP",Modifier.padding(vertical=12.dp),fontWeight=FontWeight.Bold,fontSize=19.sp)
            Text("Mở ${p.next.name} ở cấp ${p.next.level}",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            val goal=threshold(p.next.level)
            Meter(p.total-threshold(p.current.level),goal-threshold(p.current.level))
            Spacer(Modifier.height(10.dp))
            BadgeGrid(p)
            Text(if(account=="guest")"Khách" else account,Modifier.padding(top=14.dp))
            TextButton(logout){Text("Đăng xuất")}
        }
    }
}

@Composable fun CalendarScreen(today:LocalDate,runs:List<Run>,count:Int,open:(Run)->Unit) {
    var selected by rememberSaveable { mutableStateOf(today.toString()) }
    val date=LocalDate.parse(selected)
    val first=date.withDayOfMonth(1)
    val offset=first.dayOfWeek.value-1
    val byDay=remember(runs) { runs.groupBy { it.day } }
    val list=byDay[selected].orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("Lịch chạy")
        Column(Modifier.padding(horizontal=15.dp)) {
            if(count>0) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                Flame(75.dp)
                Spacer(Modifier.width(10.dp))
                Chain(count)
            }
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(16.dp)),Arrangement.SpaceBetween,Alignment.CenterVertically) {
                IconButton({ selected=date.minusMonths(1).toString() }) { Icon(Icons.Rounded.ChevronLeft,"Tháng trước") }
                Text("Tháng ${date.monthValue}, ${date.year}",fontWeight=FontWeight.Bold,fontSize=20.sp,color=MaterialTheme.colorScheme.primary)
                IconButton({ selected=date.plusMonths(1).toString() }) { Icon(Icons.Rounded.ChevronRight,"Tháng sau") }
            }
            Row { listOf("T2","T3","T4","T5","T6","T7","CN").forEach {
                Box(Modifier.weight(1f).height(38.dp),contentAlignment=Alignment.Center) { Text(it,fontSize=14.sp) }
            } }
            repeat((offset+date.lengthOfMonth()+6)/7) { week ->
                Row {
                    repeat(7) { col ->
                        val day=first.plusDays((week*7+col-offset).toLong())
                        val items=byDay[day.toString()].orEmpty()
                        val current=date==day
                        Box(Modifier.weight(1f).height(46.dp).padding(2.dp),contentAlignment=Alignment.Center) {
                            if(day.month==date.month) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                                .background(if(current) MaterialTheme.colorScheme.primary else if(items.isNotEmpty()) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.background)
                                .clickable { selected=day.toString() },contentAlignment=Alignment.Center) {
                                Text(day.dayOfMonth.toString(),color=if(current) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                    fontWeight=if(day==today) FontWeight.ExtraBold else FontWeight.Medium)
                                if(items.isNotEmpty()) Icon(Icons.Rounded.Star,"Có buổi chạy",Modifier.align(Alignment.TopEnd).size(15.dp),Color(0xffffad00))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(18.dp)).padding(14.dp)) {
                if(list.isEmpty()) Text("Chưa có buổi chạy")
                if(list.size>1) Text("Tổng ${km(list.sumOf { it.meters })} km\n${duration(list.sumOf { it.ms })}",fontWeight=FontWeight.Bold)
                list.forEach { r ->
                    Column(Modifier.fillMaxWidth().clickable { open(r) }.padding(vertical=8.dp)){
                        Row { Text("Quãng đường  ",fontWeight=FontWeight.Bold); Text("${km(r.meters)} km") }
                        Row { Text("Thời gian  ",fontWeight=FontWeight.Bold); Text(duration(r.ms)) }
                        Text("+${r.xp} XP",color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.ExtraBold,fontSize=22.sp)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable private fun StreakTile(label:String,count:Int,icon:ImageVector,modifier:Modifier) {
    Column(modifier.background(MaterialTheme.colorScheme.surface,RoundedCornerShape(20.dp)).padding(14.dp)) {
        Icon(icon,null,tint=MaterialTheme.colorScheme.tertiary,modifier=Modifier.size(22.dp))
        Text("$count ngày",fontSize=24.sp,fontWeight=FontWeight.ExtraBold,color=MaterialTheme.colorScheme.primary)
        Text(label,fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
