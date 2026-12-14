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
    Text(title,Modifier.padding(horizontal=20.dp,vertical=14.dp),color=Green,fontWeight=FontWeight.ExtraBold,fontSize=30.sp)
}

@Composable fun Action(label:String,icon:ImageVector,click:()->Unit) {
    Button(click,Modifier.fillMaxWidth().heightIn(min=58.dp),shape=RoundedCornerShape(18.dp)) {
        Icon(icon,null)
        Spacer(Modifier.width(10.dp))
        Text(label,fontSize=21.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable fun Stats(m:Double,ms:Long,large:Boolean=false) {
    var pace by rememberSaveable { mutableStateOf(false) }
    val rate=if(!pace) speed(m,ms) else if(m<1) "—" else duration((ms/m).roundToLong()*1000)
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf(Icons.Rounded.LocationOn,Icons.Rounded.Timer,Icons.Rounded.Speed).forEachIndexed { i,icon ->
            val value=listOf(km(m),duration(ms),rate)[i]
            Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                .background(if(large) Color(0xfff9f0dd) else Cream)
                .then(if(i==2) Modifier.clickable { pace=!pace } else Modifier)
                .padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Icon(icon,listOf("Quãng đường","Thời gian","Đổi vận tốc và pace")[i],tint=Green)
                Text(value,fontWeight=FontWeight.ExtraBold,fontSize=(if(value.length>6) 17 else if(large) 25 else 20).sp,maxLines=1)
                Text(listOf("km","Thời gian",if(pace) "phút/km ⇄" else "km/h ⇄")[i],fontSize=13.sp)
            }
        }
    }
}

@Composable fun Meter(value:Long,max:Long) {
    LinearProgressIndicator(progress={value.toFloat()/max},modifier=Modifier.fillMaxWidth().padding(top=8.dp).height(9.dp).clip(CircleShape),
        color=Green,trackColor=Color(0xffd6d9c1))
}

@Composable fun Rank(p:Progress, click:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Leaf).clickable(onClick=click).padding(16.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(58.dp).border(3.dp,Color.White,CircleShape).background(Green,CircleShape),contentAlignment=Alignment.Center) {
            Icon(if(p.level==1) Icons.Rounded.Spa else Icons.Rounded.DirectionsRun,null,Modifier.size(34.dp),Color.White)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text("Cấp ${p.level} · ${p.current.name}",fontWeight=FontWeight.ExtraBold,fontSize=21.sp)
            Text("${p.earned} / ${p.need} XP lên cấp ${p.level+1}",fontSize=14.sp)
            Meter(p.earned,p.need)
        }
    }
}

@Composable fun Home(last:Run?,p:Progress,count:Int,tab:(Int)->Unit,start:()->Unit,open:(Run)->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("Chạy bộ")
        Box(Modifier.fillMaxWidth().height(245.dp)) {
            Landscape(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(174.dp))
            Column(Modifier.align(Alignment.TopCenter).clickable { tab(1) },horizontalAlignment=Alignment.CenterHorizontally) {
                if(count>0) {
                    Flame(110.dp)
                    Chain(count)
                } else {
                    Spacer(Modifier.height(20.dp))
                    Text("Sẵn sàng chạy?",fontWeight=FontWeight.ExtraBold,fontSize=26.sp,color=Green)
                    Text("Chạy đủ 10 phút để bắt đầu chuỗi",fontSize=15.sp)
                }
            }
        }
        Column(Modifier.offset(y=(-16).dp).background(Cream,RoundedCornerShape(28.dp)).padding(18.dp)) {
            Row(Modifier.fillMaxWidth().clickable(enabled=last!=null) { last?.let(open) },horizontalArrangement=Arrangement.SpaceBetween) {
                Text("Lần chạy gần nhất",fontWeight=FontWeight.Bold,fontSize=19.sp)
                if(last!=null) Icon(Icons.Rounded.ChevronRight,"Xem buổi chạy")
            }
            if(last==null) Text("Chưa có buổi chạy nào",Modifier.padding(vertical=24.dp))
            else Stats(last.meters,last.ms)
            Action("Bắt đầu chạy",Icons.Rounded.PlayArrow,start)
            Spacer(Modifier.height(18.dp))
            Rank(p) { tab(2) }
        }
    }
}

@Composable fun Profile(p:Progress) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("Danh hiệu")
        Column(Modifier.padding(horizontal=16.dp)) {
            Rank(p) {}
            Text("Tích lũy  ·  ${p.total} XP",Modifier.padding(vertical=12.dp),fontWeight=FontWeight.Bold,fontSize=19.sp)
            Text("Mở ${p.next.name} ở cấp ${p.next.level}",fontWeight=FontWeight.Bold,color=Green)
            val goal=threshold(p.next.level)
            Meter(p.total-threshold(p.current.level),goal-threshold(p.current.level))
            Text("Còn ${goal-p.total} XP  ·  Mốc $goal XP",Modifier.padding(vertical=7.dp))
            Spacer(Modifier.height(10.dp))
            val icons=listOf(Icons.Rounded.Spa,Icons.Rounded.Star,Icons.Rounded.DirectionsRun,Icons.Rounded.Bolt,
                Icons.Rounded.TrendingUp,Icons.Rounded.EmojiEvents,Icons.Rounded.MilitaryTech,Icons.Rounded.Diamond,Icons.Rounded.WorkspacePremium)
            p.badges.forEachIndexed { i,b ->
                val active=b==p.current
                val unlocked=p.level>=b.level
                Row(Modifier.fillMaxWidth().then(if(active) Modifier.border(1.dp,Green,RoundedCornerShape(14.dp))
                    .background(Leaf,RoundedCornerShape(14.dp)) else Modifier).padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(icons[i%icons.size],null,Modifier.background(if(unlocked) Leaf else Color(0xffeeeadd),RoundedCornerShape(9.dp)).padding(5.dp),
                        tint=if(unlocked) Green else Color.Gray)
                    Text(b.name,Modifier.weight(1f).padding(start=10.dp),fontWeight=FontWeight.Bold)
                    Text("Cấp ${b.level}",fontSize=14.sp)
                    Spacer(Modifier.width(12.dp))
                    Icon(if(unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,if(unlocked) "Đã mở" else "Khóa",
                        tint=if(unlocked) Green else Color.Gray)
                }
                HorizontalDivider(color=Leaf)
            }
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
            Row(Modifier.fillMaxWidth().background(Leaf,RoundedCornerShape(16.dp)),Arrangement.SpaceBetween,Alignment.CenterVertically) {
                IconButton({ selected=date.minusMonths(1).toString() }) { Icon(Icons.Rounded.ChevronLeft,"Tháng trước") }
                Text("Tháng ${date.monthValue}, ${date.year}",fontWeight=FontWeight.Bold,fontSize=20.sp,color=Green)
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
                                .background(if(current) Green else if(items.isNotEmpty()) Color(0xffcce9af) else Cream)
                                .clickable { selected=day.toString() },contentAlignment=Alignment.Center) {
                                Text(day.dayOfMonth.toString(),color=if(current) Color.White else Ink,
                                    fontWeight=if(day==today) FontWeight.ExtraBold else FontWeight.Medium)
                                if(items.any { it.record }) Icon(Icons.Rounded.Star,"Kỷ lục",Modifier.align(Alignment.TopEnd).size(15.dp),Color(0xffffad00))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().background(Leaf,RoundedCornerShape(18.dp)).padding(14.dp)) {
                Text("Ngày "+date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),fontWeight=FontWeight.Bold,fontSize=18.sp)
                if(list.isEmpty()) Text("Chưa có buổi chạy",Modifier.padding(top=10.dp))
                else Text("Tổng ${km(list.sumOf { it.meters })} km · ${duration(list.sumOf { it.ms })}",fontWeight=FontWeight.Bold)
                list.forEach { r ->
                    Row(Modifier.fillMaxWidth().clickable { open(r) }.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DirectionsRun,null,tint=Green)
                        Column(Modifier.padding(start=10.dp).weight(1f)) {
                            Text("${km(r.meters)} km · ${duration(r.ms)}",fontWeight=FontWeight.Bold,fontSize=18.sp)
                            Text("${speed(r.meters,r.ms)} km/h · +${r.xp} XP")
                            if(r.record) Text("⭐ Xa nhất từ trước đến lúc đó",fontSize=13.sp)
                        }
                        Icon(Icons.Rounded.ChevronRight,"Chi tiết")
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
