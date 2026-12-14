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

val Green=Color(0xff10572e)
val Cream=Color(0xfffff9ed)
val Leaf=Color(0xffebefd5)
val Ink=Color(0xff17271c)
val Orange=Color(0xffd94b0c)

@Composable fun Flame(size:Dp,burst:Boolean=false) {
    val pulse by rememberInfiniteTransition(label="Lửa").animateFloat(.965f,1.035f,
        infiniteRepeatable(tween(950),RepeatMode.Reverse),label="Nhịp")
    val pop=remember { Animatable(1f) }
    LaunchedEffect(burst) {
        if(burst) {
            pop.animateTo(1.32f,tween(220))
            pop.animateTo(1f,spring())
        }
    }
    Canvas(Modifier.size(size).graphicsLayer { scaleX=pop.value; scaleY=pulse*pop.value }) {
        scale(this.size.width/100, pivot=Offset.Zero) {
            drawPath(Path().apply {
                moveTo(49f,4f)
                cubicTo(55f,28f,4f,29f,6f,69f)
                cubicTo(7f,109f,102f,115f,82f,36f)
                cubicTo(75f,48f,65f,52f,67f,38f)
                cubicTo(73f,19f,60f,6f,49f,4f)
            },Brush.verticalGradient(listOf(Color(0xffff6214),Color(0xffff9722)),endY=95f))
            drawPath(Path().apply {
                moveTo(51f,38f)
                cubicTo(48f,50f,15f,59f,20f,82f)
                cubicTo(25f,105f,82f,103f,72f,61f)
                quadraticBezierTo(58f,74f,57f,55f)
                lineTo(51f,38f)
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
    Canvas(modifier) {
        scale(size.width/360,size.height/170,Offset.Zero) {
            drawCircle(Color(0xffffce7b),42f,Offset(174f,139f))
            fun hill(c:Long,y:Float,a:Float,b:Float,end:Float) {
                drawPath(Path().apply {
                    moveTo(0f,y); cubicTo(143f,a,192f,b,360f,end)
                    lineTo(360f,170f); lineTo(0f,170f); close()
                },Color(c))
            }
            hill(0xffd4e7ac,126f,165f,110f,74f)
            hill(0xffb7d78b,98f,104f,175f,109f)
            hill(0xff8fc16b,134f,121f,175f,132f)
            for(i in 0..6) drawCircle(Color(0xff73ab58),15f,Offset(i*11f,121f+i*4+(i%2)*9))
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
        .background(Cream,CircleShape).padding(horizontal=16.dp,vertical=5.dp),
        color=Orange,fontSize=18.sp,fontWeight=FontWeight.Bold)
}
