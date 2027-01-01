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

import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.*

@Composable fun Flame(size:Dp,burst:Boolean=false) {
    val flame=rememberInfiniteTransition(label="Lửa")
    val pulse by flame.animateFloat(.94f,1.04f,
        infiniteRepeatable(tween(530),RepeatMode.Reverse),label="Nhịp")
    val sway by flame.animateFloat(-1f,1f,
        infiniteRepeatable(tween(340),RepeatMode.Reverse),label="Đầu lửa")
    val pop=remember { Animatable(1f) }
    LaunchedEffect(burst) {
        if(burst) {
            pop.animateTo(1.32f,tween(220))
            pop.animateTo(1f,spring())
        }
    }
    Canvas(Modifier.size(size).graphicsLayer {
        transformOrigin=TransformOrigin(.5f,.9f)
        scaleX=pop.value
        scaleY=pulse*pop.value
    }) {
        scale(this.size.width/100, pivot=Offset.Zero) {
            drawPath(Path().apply {
                val tip=49f+8f*sway
                moveTo(tip,4f)
                cubicTo(tip+6f,28f,4f,29f,6f,69f)
                cubicTo(7f,109f,102f,115f,82f,36f)
                cubicTo(75f,48f,65f,52f,67f,38f)
                cubicTo(73f,19f,tip+11f,6f,tip,4f)
            },Brush.verticalGradient(listOf(Color(0xffff6214),Color(0xffff9722)),endY=95f))
            drawPath(Path().apply {
                moveTo(51f-5f*sway,38f)
                cubicTo(48f,50f,15f,59f,20f,82f)
                cubicTo(25f,105f,82f,103f,72f,61f)
                quadraticTo(58f,74f,57f,55f)
                lineTo(51f-5f*sway,38f)
            },Color(0xffffd541))
            for(x in listOf(32f,58f)) {
                drawArc(Color(0xff91400e),190f,160f,false,Offset(x-4,69f),Size(8f,9f),style=Stroke(3f,cap=StrokeCap.Round))
                drawOval(Color(0xffff9953),Offset(x-6,78f),Size(10f,5f))
            }
            drawArc(Color(0xff984414),15f,150f,false,Offset(39f,74f),Size(13f,10f),style=Stroke(3f,cap=StrokeCap.Round))
            for(i in 0..2) drawLine(Color(0xffff7419),Offset(80f+i*6,18f+i*5),Offset(84f+i*7,9f+i*9),4f,StrokeCap.Round)
        }
    }
}

@Composable fun Landscape(modifier:Modifier) {
    val sky=MaterialTheme.colorScheme.background
    val night=sky.luminance()<.5f
    Canvas(modifier) {
        scale(size.width/360,size.height/170,Offset.Zero) {
            drawCircle(if(night) Color(0xffd4dfb5) else Color(0xffffce7b),42f,Offset(174f,139f))
            if(night) drawCircle(sky,36f,Offset(188f,124f))
            fun hill(c:Long,y:Float,a:Float,b:Float,end:Float) {
                drawPath(Path().apply {
                    moveTo(0f,y); cubicTo(143f,a,192f,b,360f,end)
                    lineTo(360f,170f); lineTo(0f,170f); close()
                },if(night) androidx.compose.ui.graphics.lerp(Color(c),sky,.6f) else Color(c))
            }
            hill(0xffd4e7ac,126f,165f,110f,74f)
            hill(0xffb7d78b,98f,104f,175f,109f)
            hill(0xff8fc16b,134f,121f,175f,132f)
            for(i in 0..6) drawCircle(if(night) Color(0xff314e3a) else Color(0xff73ab58),15f,Offset(i*11f,121f+i*4+(i%2)*9))
            translate(248f,50f) {
                fun line(c:Long,x:Int,y:Int,u:Int,v:Int,w:Float=7f)=drawLine(Color(c),Offset(x.toFloat(),y.toFloat()),Offset(u.toFloat(),v.toFloat()),w,StrokeCap.Round)
                val dark=0xff124d32
                val skin=0xffffb47a
                drawOval(Color(0x33809a48),Offset(2f,100f),Size(84f,6f))
                line(skin,42,58,26,82,10f); line(skin,26,82,6,75)
                line(dark,4,73,1,83)
                line(skin,45,58,65,72,11f); line(skin,65,72,76,98,8f)
                line(dark,74,100,85,98)
                line(dark,40,55,33,69,16f); line(dark,43,57,56,65,16f)
                line(skin,54,29,64,45); line(skin,64,45,76,34)
                line(0xfff6f8de,51,29,41,46,22f)
                line(skin,43,26,29,35); line(skin,29,35,34,49)
                drawCircle(Color(skin),9f,Offset(56f,14f))
                drawCircle(Color(dark),8f,Offset(53f,8f))
                line(dark,47,11,68,9,5f)
            }
        }
    }
}

@Composable fun Chain(count:Int) {
    Text("Chuỗi $count ngày",Modifier.border(1.dp,Color(0xffff9137),CircleShape)
        .background(MaterialTheme.colorScheme.background,CircleShape).padding(horizontal=16.dp,vertical=5.dp),
        color=MaterialTheme.colorScheme.tertiary,fontSize=18.sp,fontWeight=FontWeight.Bold)
}

private val badges=intArrayOf(R.drawable.badge0,R.drawable.badge1,R.drawable.badge2,R.drawable.badge3,R.drawable.badge4,R.drawable.badge5,R.drawable.badge6,R.drawable.badge7,R.drawable.badge8,R.drawable.badge9,R.drawable.badge10,R.drawable.badge11,R.drawable.badge12,R.drawable.badge13,R.drawable.badge14,R.drawable.badge15,R.drawable.badge16,R.drawable.badge17)
private val gemColors=listOf(0xffb18aff,0xfff184eb,0xffff95c8,0xffffc24b,0xff9c9bff,0xffc9a0ff,0xffffd06c)

@Composable fun Emblem(index:Int,size:Dp,unlocked:Boolean=true) {
    val high=index>=11
    val animate=high && unlocked && android.animation.ValueAnimator.areAnimatorsEnabled()
    var phase=0f
    if(animate) {
        val transition=rememberInfiniteTransition(label="Huy hiệu lấp lánh")
        val value by transition.animateFloat(0f,1f,infiniteRepeatable(tween(4200,easing=LinearEasing)),label="Ánh sao")
        phase=value
    }
    val accent=Color(gemColors[(index-11).coerceIn(0,6)])
    Box(Modifier.size(size),contentAlignment=Alignment.Center) {
        if(high) Canvas(Modifier.fillMaxSize()) {
            val radius=this.size.minDimension*.47f
            drawCircle(Brush.radialGradient(listOf(accent.copy(if(unlocked) .28f else .08f),Color.Transparent)),radius)
            if(unlocked) rotate(phase*360) {
                drawCircle(Brush.sweepGradient(listOf(accent.copy(.1f),accent,Color.White.copy(.8f),accent.copy(.1f))),
                    radius*.94f,style=Stroke(this.size.width*.018f))
            }
        }
        Image(androidx.compose.ui.res.painterResource(badges[index.coerceIn(0,17)]),null,
            Modifier.fillMaxSize().padding(if(high) 5.dp else 0.dp).alpha(if(unlocked) 1f else .48f))
        if(high && unlocked) Canvas(Modifier.fillMaxSize()) {
            val positions=listOf(Offset(.82f,.18f),Offset(.14f,.69f),Offset(.83f,.76f))
            positions.forEachIndexed { i,position ->
                val glow=if(animate) (.5f+.5f*kotlin.math.sin((phase+i*.31f)*2f*kotlin.math.PI.toFloat())) else .6f
                val r=this.size.width*(.025f+.025f*glow)
                val x=this.size.width*position.x
                val y=this.size.height*position.y
                drawCircle(accent.copy(.15f+.2f*glow),r*2f,Offset(x,y))
                drawPath(Path().apply {
                    moveTo(x,y-r);lineTo(x+r*.28f,y-r*.28f);lineTo(x+r,y)
                    lineTo(x+r*.28f,y+r*.28f);lineTo(x,y+r)
                    lineTo(x-r*.28f,y+r*.28f);lineTo(x-r,y);lineTo(x-r*.28f,y-r*.28f);close()
                },Color.White.copy(.45f+.55f*glow))
            }
        }
    }
}
@Composable fun BadgeGrid(p:Progress) {
    p.badges.chunked(3).forEachIndexed { row,items ->
        Row(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            repeat(3){ col ->
                val b=items.getOrNull(col)
                val i=row*3+col
                if(b==null) Spacer(Modifier.weight(1f))
                else Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if(i<11) MaterialTheme.colorScheme.surfaceVariant else androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface,Color(gemColors[(i-11).coerceAtMost(6)]),.15f))
                    .then(if(b==p.current) Modifier.border(2.dp,MaterialTheme.colorScheme.primary,RoundedCornerShape(16.dp)) else Modifier)
                    .padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Emblem(i,60.dp,p.level>=b.level)
                    Text(b.name,fontWeight=FontWeight.Bold,fontSize=14.sp)
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Icon(if(p.level>=b.level) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            if(p.level>=b.level)"Đã mở" else "Khóa",Modifier.size(13.dp))
                        Text(" Cấp ${b.level}",fontSize=12.sp)
                    }
                }
            }
        }
    }
}

@Composable fun Promotion(before:Progress,p:Progress,close:()->Unit){
    val t=remember { Animatable(0f) }
    LaunchedEffect(Unit){t.animateTo(4f,tween(4000,easing=LinearEasing))}
    val sec=t.value
    val purple=MaterialTheme.colorScheme.secondary
    val unlock=p.current!=before.current
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background,MaterialTheme.colorScheme.surfaceVariant)))
        .clickable(enabled=false){}.padding(12.dp).border(1.dp,Color(0xffdacdf5),RoundedCornerShape(26.dp))){
        Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
            Text("DANH HIỆU CHẠY BỘ",color=purple,fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Text(if(sec>1.2f)"CẤP ${p.level}" else " ",color=purple,fontWeight=FontWeight.Bold,fontSize=19.sp)
            Box(Modifier.size(244.dp),contentAlignment=Alignment.Center){
                Canvas(Modifier.fillMaxSize()){
                    val sweep=360*(sec/1.05f).coerceAtMost(1f)
                    repeat(3){i->
                        val r=size.width*(.37f+i*.025f)
                        drawCircle(purple.copy(.16f),r,style=Stroke(2f))
                        if(sec<1.2f)drawArc(purple,-90f,sweep,false,center-Offset(r,r),Size(2*r,2*r),style=Stroke(5f))
                    }
                    repeat(32){i->
                        val a=i*2.4f
                        val r=size.width*(.24f+(sec-1.1f).coerceIn(0f,1f)*(.15f+i%6*.03f))
                        if(sec>1.1f)drawCircle(if(i%4==0)Color(0xffffbb32) else purple.copy(((4-sec)/2).coerceIn(0f,1f)),(i%4+1).dp.toPx()/2,center+Offset(kotlin.math.cos(a)*r,kotlin.math.sin(a)*r))
                    }
                }
                if(sec<1.2f) Column(horizontalAlignment=Alignment.CenterHorizontally){
                    Text("CẤP",color=purple)
                    Text((if(sec<.9f)before.level else p.level).toString(),fontWeight=FontWeight.Black,fontSize=76.sp,color=MaterialTheme.colorScheme.primary)
                } else Box(Modifier.scale(((sec-1.2f)*4).coerceIn(.01f,1f))){
                    Emblem(p.badges.indexOf(p.current),178.dp)
                }
            }
            Text(if(sec<1.2f)"Hoàn thành buổi chạy" else if(unlock)"ĐÃ MỞ KHÓA" else "ĐÃ LÊN CẤP",color=purple,fontWeight=FontWeight.Bold)
            Text(if(sec<1.2f)" " else p.current.name,fontSize=38.sp,fontWeight=FontWeight.Black,color=MaterialTheme.colorScheme.primary)
            Text(if(sec<1.2f)" " else if(unlock)"Bạn đã đạt một danh hiệu mới" else "Bạn đã lên cấp ${p.level}")
            Spacer(Modifier.height(30.dp))
            Box(Modifier.height(60.dp).padding(horizontal=24.dp)){
                if(sec>=2.35f) Button(close,Modifier.fillMaxSize(),shape=RoundedCornerShape(16.dp)){Text("Tiếp tục",fontSize=18.sp)}
            }
        }
    }
}
