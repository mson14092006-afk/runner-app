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

import android.Manifest.permission.*
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.BoundingBox
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.*
import java.io.File

class MainActivity:ComponentActivity() {
    private var widgetHome by mutableStateOf(false)

    private fun handleWidget(intent:Intent) {
        if(intent.action==WIDGET_HOME && owner()!=null && Tracker.live.value==null)
            widgetHome=true
    }

    public override fun onNewIntent(intent:Intent) {
        super.onNewIntent(intent)
        handleWidget(intent)
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        restoreAfterAlarmPermissionChange()
        if(savedInstanceState==null) handleWidget(intent)
        enableEdgeToEdge()
        Configuration.getInstance().apply {
            userAgentValue="vn.stride/1.0 (Android running tracker)"
            osmdroidBasePath=File(cacheDir,"osm")
            osmdroidTileCache=File(osmdroidBasePath,"tiles")
        }

        setContent {
            RunnerTheme {
                Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background,contentColor=MaterialTheme.colorScheme.onBackground) {
                    Box(Modifier.safeDrawingPadding()) {
                        var user by remember { mutableStateOf(owner()) }
                        val account=user
                        if(account==null) Access(this@MainActivity) { user=it; refreshPlan() }
                        else key(account) {
                            App(remember { Store.open(this@MainActivity) },account) {
                                accounts().edit().remove("active").apply()
                                user=null
                                refreshPlan()
                            }
                        }
                    }
                }
            }
        }
    }

    fun command(action:String) {
        val intent=Intent(this,Tracker::class.java).setAction(action)
        if(action=="start") startForegroundService(intent) else startService(intent)
    }

    @Composable fun App(dao:Runs,account:String,logout:()->Unit) {
        val runs by remember { dao.history() }.collectAsState(emptyList())
        val live by Tracker.live.collectAsState()
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var detail by rememberSaveable { mutableStateOf<String?>(null) }
        LaunchedEffect(widgetHome) {
            if(widgetHome) {
                if(live==null) {
                    detail=null
                    tab=0
                }
                widgetHome=false
            }
        }
        var today by remember { mutableStateOf(LocalDate.now()) }
        LaunchedEffect(Unit) {
            while(true) {
                today=LocalDate.now()
                delay(15000)
            }
        }
        val count=remember(runs,today) { streak(runs.days(),today) }
        val p=remember(runs) { Progress(runs.sumOf { it.xp.toLong() }) }
        val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if(checkSelfPermission(ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this,"Hãy cho phép vị trí chính xác để ghi GPS",Toast.LENGTH_LONG).show()
            } else if(!getSystemService(LocationManager::class.java).isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                Toast.makeText(this,"Hãy bật GPS rồi bấm bắt đầu lại",Toast.LENGTH_LONG).show()
                startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            } else {
                if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                    Toast.makeText(this,"Bật quyền thông báo để xem trạng thái khi chạy nền",Toast.LENGTH_LONG).show()
                command("start")
            }
        }
        val current=live
        val viewed=runs.find { it.id==detail }
        if(current!=null) {
            val result=current.result
            val close={ Tracker.live.value=null; tab=0 }
            BackHandler { if(result!=null) close() else moveTaskToBack(true) }
            var promoting=false
            if(result!=null && runs.any { it.id==result.id }) {
                val before=remember(p.total,result.id) { Progress(p.total-result.xp) }
                var seen by rememberSaveable(result.id) { mutableStateOf(false) }
                if(!seen && before.level<p.level) { promoting=true; Promotion(before,p) { seen=true } }
            }
            val first=runs.none { it.day==current.reviewDay && it.ms>=QUALIFY }
            if(!promoting) Workout(current,count,true,close,::command,first)
        } else if(viewed!=null) {
            BackHandler { detail=null }
            var path by remember(viewed.id) { mutableStateOf(emptyList<List<Fix>>()) }
            LaunchedEffect(viewed.id) {
                val saved=dao.path(viewed.id)
                if(!saved.isNullOrBlank()) path=saved.split("|").map { part ->
                    part.split(";").map { point ->
                        val (lat,lon)=point.split(",")
                        Fix(lat.toDouble(),lon.toDouble(),0,0f)
                    }
                }
            }
            Workout(Live(viewed.ms,viewed.meters,path=path,result=viewed),count,false,{ detail=null },{})
        } else {
            BackHandler(tab!=0) { tab=0 }
            Column {
                Box(Modifier.weight(1f)) {
                    when(tab) {
                        0 -> Home(character(account),runs,today,p,count,{ tab=it },{
                            permission.launch(buildList {
                                add(ACCESS_COARSE_LOCATION)
                                add(ACCESS_FINE_LOCATION)
                                if(Build.VERSION.SDK_INT>=29 && getSystemService(android.hardware.SensorManager::class.java)
                                    .getDefaultSensor(android.hardware.Sensor.TYPE_STEP_DETECTOR)!=null) add(ACTIVITY_RECOGNITION)
                                if(Build.VERSION.SDK_INT>=33) add(POST_NOTIFICATIONS)
                            }.toTypedArray())
                        },{ detail=it.id })
                        1 -> CalendarScreen(today,runs,count) { detail=it.id }
                        else -> Profile(p,account,logout)
                    }
                }
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth()) {
                    listOf("Hôm nay","Lịch","Hồ sơ").forEachIndexed { index,label ->
                        val tint=if(index==tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Column(Modifier.weight(1f).clickable { tab=index }.padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            Icon(listOf(Icons.Rounded.Home,Icons.Rounded.CalendarMonth,Icons.Rounded.Person)[index],null,tint=tint)
                            Text(label,color=tint,fontWeight=if(index==tab) FontWeight.Bold else FontWeight.Normal,fontSize=14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable fun Workout(data:Live,count:Int,fresh:Boolean,close:()->Unit,command:(String)->Unit,first:Boolean=false) {
    val result=data.result
    val reviewing=data.reviewDay!=null && result==null
    var confirm by rememberSaveable { mutableStateOf(false) }
    if(reviewing && !data.saving) {
        BackHandler { confirm=true }
        if(confirm) AlertDialog(
            onDismissRequest={ confirm=false },
            title={ Text("Bạn có chắc muốn hủy?") },
            text={ Text("Buổi tập sẽ không được lưu") },
            confirmButton={ TextButton({ confirm=false; command("discard") }) { Text("Có",color=MaterialTheme.colorScheme.tertiary) } },
            dismissButton={ TextButton({ confirm=false }) { Text("Không") } }
        )
    }
    val title=when {
        reviewing -> "Tổng kết buổi tập"
        result!=null -> if(fresh) "Hoàn thành!" else "Chi tiết buổi chạy"
        data.paused -> "Đã tạm dừng"
        else -> "Đang chạy"
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
            Text(title,fontWeight=FontWeight.ExtraBold,fontSize=22.sp,color=MaterialTheme.colorScheme.primary)
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant),contentAlignment=Alignment.Center) {
            if(data.path.isNotEmpty()) RouteMap(data.path,result!=null || reviewing)
            else Text(if(result==null && !reviewing) "Chờ di chuyển" else "Không có điểm GPS",color=MaterialTheme.colorScheme.primary)
            if(result==null && data.weak && !data.paused) Text("Đang tìm tín hiệu GPS",Modifier.align(Alignment.TopCenter)
                .padding(12.dp).background(MaterialTheme.colorScheme.background,CircleShape).padding(10.dp),color=MaterialTheme.colorScheme.tertiary,fontWeight=FontWeight.Bold)
        }
        Column(Modifier.padding(horizontal=16.dp).padding(bottom=12.dp)) {
            if(data.abnormal && !data.paused) Text("Phát hiện tốc độ bất thường",color=MaterialTheme.colorScheme.tertiary,fontWeight=FontWeight.Bold)
            Stats(data.meters,data.ms,true,reviewing || result!=null)
            if(result!=null) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
                    Text("+${result.xp} XP",fontWeight=FontWeight.ExtraBold,fontSize=23.sp,color=MaterialTheme.colorScheme.primary)
                    if(fresh && count>0) {
                        Flame(50.dp,result.grew)
                        Chain(count)
                    }
                }
                if(result.xp==0) Text("Buổi tập không tính XP",fontSize=14.sp)
                Spacer(Modifier.height(10.dp))
                Action(if(fresh) "Về trang chủ" else "Quay lại",Icons.Rounded.Check,close)
            } else if(data.saving) Text("Đang lưu…") else if(reviewing) {
                Text("+${reward(data.ms,data.meters,first)} XP",Modifier.align(Alignment.CenterHorizontally),
                    fontWeight=FontWeight.ExtraBold,fontSize=23.sp,color=MaterialTheme.colorScheme.primary)
                if(data.ms<QUALIFY) Text("Cần 3 phút vận động để nhận XP và tính chuỗi",fontSize=14.sp)
                data.error?.let { Text(it,color=MaterialTheme.colorScheme.tertiary) }
                Row(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    OutlinedButton({ confirm=true },Modifier.weight(1f).height(56.dp),shape=RoundedCornerShape(18.dp)) {
                        Text("Hủy",fontSize=19.sp)
                    }
                    Button({ command("save") },Modifier.weight(1f).height(56.dp),shape=RoundedCornerShape(18.dp)) {
                        Text("Lưu",fontSize=19.sp,fontWeight=FontWeight.Bold)
                    }
                }
            } else {
                data.error?.let { Text(it,color=MaterialTheme.colorScheme.tertiary) }
                if(data.paused) Action("Tiếp tục",Icons.Rounded.PlayArrow) { command("resume") }
                else Action("Tạm dừng",Icons.Rounded.Pause) { command("pause") }
                TextButton({ command("finish") },Modifier.fillMaxWidth()) {
                    Text("Kết thúc",color=Color(0xffad3614),fontWeight=FontWeight.Bold,fontSize=18.sp)
                }
            }
        }
    }
}

@Composable fun RouteMap(path:List<List<Fix>>,finished:Boolean) {
    val context=androidx.compose.ui.platform.LocalContext.current
    val routeColor=MaterialTheme.colorScheme.primary
    val map=remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(17.0)
        }
    }
    DisposableEffect(map) {
        map.onResume()
        onDispose { map.onPause(); map.onDetach() }
    }
    LaunchedEffect(path,finished,routeColor) {
        map.overlays.clear()
        val points=path.map { part -> part.map { GeoPoint(it.lat,it.lon) } }
        points.forEach { part ->
            map.overlays.add(Polyline(map).apply {
                setPoints(part)
                outlinePaint.color=routeColor.toArgb()
                outlinePaint.strokeWidth=5.dp.value*context.resources.displayMetrics.density
            })
        }
        val all=points.flatten()
        for(point in listOf(all.first(),all.last()).distinct()) {
            map.overlays.add(Marker(map).apply {
                position=point
                setAnchor(.5f,.5f)
                icon=android.graphics.drawable.GradientDrawable().apply {
                    shape=android.graphics.drawable.GradientDrawable.OVAL
                    setColor(routeColor.toArgb())
                    setStroke(5,android.graphics.Color.WHITE)
                    setSize(38,38)
                }
                setInfoWindow(null)
            })
        }
        if(finished && all.size>1) map.post {
            map.zoomToBoundingBox(BoundingBox.fromGeoPoints(all),false,60,18.0,0L)
        } else map.controller.setCenter(all.last())
        map.invalidate()
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(factory={map},modifier=Modifier.fillMaxSize())
        Text("© OpenStreetMap contributors",Modifier.align(Alignment.BottomStart).background(MaterialTheme.colorScheme.background.copy(alpha=.9f))
            .clickable { context.startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.openstreetmap.org/copyright"))) }
            .padding(horizontal=4.dp),fontSize=11.sp)
        SmallFloatingActionButton(onClick={
            val last=path.last().last()
            map.controller.animateTo(GeoPoint(last.lat,last.lon),17.0,300L)
        },modifier=Modifier.align(Alignment.BottomEnd).padding(12.dp),containerColor=MaterialTheme.colorScheme.background) {
            Icon(Icons.Rounded.MyLocation,"Về vị trí cuối",tint=MaterialTheme.colorScheme.primary)
        }
    }
}
