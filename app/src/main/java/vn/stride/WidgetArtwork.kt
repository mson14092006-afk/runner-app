package vn.stride

import android.content.Context
import android.graphics.*
import kotlin.math.*

private val pine=Color.rgb(8,63,43)
private val green=Color.rgb(20,131,73)
private val cream=Color.rgb(255,248,233)
private val orange=Color.rgb(248,115,13)
private val muted=Color.rgb(80,100,77)
private val line=Color.rgb(223,223,200)

// The illustration uses a 960 x 700 grid. Only the mascot is animated by the launcher.
internal fun drawWeekCard(context:Context,data:WeekCard,width:Int,ratio:Float):Bitmap {
    val bitmap=Bitmap.createBitmap(width,(width*ratio).roundToInt(),Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bitmap)
    val scale=width/960f
    canvas.scale(scale,scale)
    val vertical=ratio*960f/700f
    val fit=min(vertical,1f)
    val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val bold=Typeface.create("sans-serif",Typeface.BOLD)
    val medium=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    fun text(value:String,x:Float,y:Float,size:Float,color:Int=pine,
             align:Paint.Align=Paint.Align.LEFT,maxWidth:Float=440f,heavy:Boolean=true) {
        paint.color=color
        paint.typeface=if(heavy) bold else medium
        paint.textAlign=align
        paint.textSize=size*sqrt(fit)
        val length=paint.measureText(value)
        if(length>maxWidth) paint.textSize*=maxWidth/length
        canvas.drawText(value,x,y*vertical,paint)
    }
    fun disk(x:Float,y:Float,r:Float,color:Int) {
        paint.color=color
        canvas.drawCircle(x,y,r*fit,paint)
    }
    paint.color=cream
    canvas.drawRoundRect(0f,0f,960f,700*vertical,56f,56f,paint)
    val landscape=BitmapFactory.decodeResource(context.resources,R.drawable.widget_hills)
    canvas.drawBitmap(landscape,null,RectF(0f,0f,960f,248*vertical),paint)
    canvas.drawRoundRect(0f,231*vertical,960f,345*vertical,30f,30f,paint)
    val start=if(data.count>0) 224f else 48f
    text("My runner",start,82f,35f)
    val chain="Chuỗi ${data.count} ngày"
    text(chain,start,157f,61f,maxWidth=595f-start)
    text("Tuần này",42f,294f,43f)
    val first=data.week.first().monthValue
    val last=data.week.last().monthValue
    text(if(first==last) "Tháng $first" else "Tháng $first – $last",
        914f,292f,31f,align=Paint.Align.RIGHT,heavy=false)

    data.week.forEachIndexed { i,date ->
        val x=96f+128*i
        val y=429f*vertical
        val done=date in data.completed
        val today=date==data.today
        text(if(i==6) "CN" else "T${i+2}",x,356f,29f,align=Paint.Align.CENTER)
        if(today) {
            disk(x,y,57f,orange)
            disk(x,y,52f,cream)
        }
        disk(x,y,48f,when {
            done -> green
            today -> cream
            else -> Color.rgb(235,237,221)
        })
        text(date.dayOfMonth.toString(),x,442f,38f,
            if(done) Color.WHITE else if(today) pine else muted,Paint.Align.CENTER)
        if(done) canvas.star(x+33*fit,y+34*fit,20*fit)
    }

    paint.color=line
    paint.strokeWidth=2f
    canvas.drawLine(38f,515*vertical,922f,515*vertical,paint)
    if(data.nextTime!=null) canvas.drawLine(480f,542*vertical,480f,672*vertical,paint)
    fun timeBlock(x:Float,label:String,value:String,day:String,bell:Boolean) {
        canvas.clockSymbol(x,562*vertical,fit,bell)
        text(label,x+32,572f,31f,maxWidth=365f)
        text(value,x+32,632f,54f,maxWidth=354f)
        text(day,x+32,670f,27f,muted,maxWidth=355f,heavy=false)
    }
    timeBlock(62f,"Lần chạy gần nhất",data.lastDuration,data.lastStart,false)
    if(data.nextTime!=null) {
        timeBlock(522f,"Lần chạy tới",data.nextTime,data.nextDay.orEmpty(),true)
    } else {
        text("Đã chạy trong tuần",554f,572f,31f,maxWidth=360f)
        text("${data.completed.size}/7 ngày",554f,635f,50f)
    }
    return bitmap
}

private fun Canvas.star(x:Float,y:Float,r:Float) {
    val star=Path()
    repeat(10) { i ->
        val radius=if(i%2==0) r else r*.56f
        val dx=x+sin(i*PI/5).toFloat()*radius
        val dy=y-cos(i*PI/5).toFloat()*radius
        if(i==0) star.moveTo(dx,dy) else star.lineTo(dx,dy)
    }
    star.close()
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style=Paint.Style.STROKE
        strokeJoin=Paint.Join.ROUND
        strokeWidth=r*.23f
        color=cream
    }
    drawPath(star,paint)
    paint.style=Paint.Style.FILL
    paint.shader=LinearGradient(x,y-r,x,y+r,Color.rgb(255,232,80),Color.rgb(255,162,0),Shader.TileMode.CLAMP)
    drawPath(star,paint)
}

private fun Canvas.clockSymbol(x:Float,y:Float,scale:Float,bell:Boolean) {
    save()
    translate(x,y)
    scale(scale,scale)
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style=Paint.Style.STROKE
        strokeWidth=3.5f
        strokeCap=Paint.Cap.ROUND
        color=if(bell) orange else green
    }
    if(bell) {
        drawPath(Path().apply {
            moveTo(-16f,10f)
            lineTo(-12f,6f)
            cubicTo(-12f,-19f,12f,-19f,12f,6f)
            lineTo(16f,10f)
            close()
            moveTo(-4f,15f)
            quadTo(0f,20f,4f,15f)
        },paint)
        drawLine(0f,-13f,0f,-16f,paint)
    } else {
        drawCircle(0f,2f,14f,paint)
        drawLine(-4f,-17f,4f,-17f,paint)
        drawLine(0f,2f,5f,-5f,paint)
    }
    restore()
}
