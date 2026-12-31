package app.kestrel

import android.view.KeyEvent as Key
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.*
import java.time.format.DateTimeFormatter

@Composable fun MainActivity.Today(wide:Boolean){
    Harbour(wide)
    val open=entries.filter{it.task&&!it.done}.sortedBy{it.due.ifEmpty{"9999"}}
    Heading("Tasks"+if(open.isEmpty())"" else "   "+open.size,"Notebook"){go("Notebook")}
    if(open.isEmpty())Result(command("Add your first task","t"),false){edit(Entry(true,""))}
    open.take(4).forEach{TaskRow(it)}
    Spacer(Modifier.height(6.dp))
    DividerLine()
    Heading("Up next","Week ahead"){go("Agenda")}
    if(events.isEmpty())Result(command(calendarStatus, "event"),false){
        if(calendarStatus=="Connect calendar")go("Agenda") else execute(command("","event"))
    }
    events.take(3).forEach{EventLine(it)}
    if(get("guided")!="yes" && open.isEmpty()){
        Spacer(Modifier.height(8.dp))
        DividerLine()
        TextButton(onClick={go("Guide")}){Text("Get to know Kestrel   →")}
    }
}
@Composable fun MainActivity.TaskRow(e:Entry){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
        Checkbox(e.done,{write(entries.map{old->if(old.id==e.id)e.copy(done=it) else old})},Modifier.semantics{contentDescription="Complete "+e.text})
        Text(e.text,Modifier.weight(1f).clickable{edit(e)}.padding(vertical=10.dp),textDecoration=if(e.done)TextDecoration.LineThrough else null,maxLines=2,overflow=TextOverflow.Ellipsis)
        if(e.due.isNotBlank())Caption(runCatching{val date=java.time.LocalDate.parse(e.due); if(date==now.toLocalDate())"Today" else date.format(DateTimeFormatter.ofPattern("d MMM"))}.getOrDefault(e.due))
    }
}
@Composable fun MainActivity.EventLine(e:Item){
    Row(Modifier.fillMaxWidth().clickable{execute(e)}.heightIn(min=49.dp),verticalAlignment=Alignment.CenterVertically){
        Text(e.hint,Modifier.widthIn(min=65.dp),fontFamily=mono,color=accent,fontSize=13.sp)
        Box(Modifier.padding(horizontal=10.dp).size(3.dp,20.dp).background(accent,CircleShape))
        Text(e.name,Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}
@Composable fun MainActivity.Harbour(wide:Boolean){
    val dark=night
    val weather=sky
    val tint=if(dark)Color(0xFFFFF3D0) else Color(0xFF103F40)
    val drift=if(motion && android.animation.ValueAnimator.areAnimatorsEnabled())rememberInfiniteTransition(label="Water").animateFloat(0f,1f,infiniteRepeatable(tween(8400,easing=LinearEasing),RepeatMode.Reverse),label="Sail").value else .5f
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClickLabel="Open hourly forecast"){go("Weather")}){
        Image(painterResource(if(dark)R.drawable.dusk else R.drawable.harbour),null,Modifier.matchParentSize(),contentScale=ContentScale.FillBounds)
        Canvas(Modifier.matchParentSize()){
            val w=size.width;val h=size.height
            val x=w*(.39f+.17f*drift);val y=h*.93f
            drawLine(Color(0xFFFFE6A7),Offset(x-w*.06f,y+2),Offset(x,y+2),2.dp.toPx(),StrokeCap.Round)
            drawPath(Path().apply{moveTo(x,y);lineTo(x+w*.025f,y-h*.09f);lineTo(x+w*.025f,y);close()},Color(0xFFFFF3CF))
            drawLine(Color(0xFF123F39),Offset(x-w*.01f,y),Offset(x+w*.04f,y),3.dp.toPx(),StrokeCap.Round)
            if(weather?.words?.contains("rain",true)==true)repeat(14){
                val a=(.55f+it*.107f% .44f)*w;val b=(it*.34f+drift)% .58f*h
                drawLine(tint.copy(.35f),Offset(a,b),Offset(a-4,b+9),1.dp.toPx())
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(min=if(wide)194.dp else 155.dp).padding(horizontal=18.dp,vertical=14.dp)){
            Text(get("city","Copenhagen").uppercase(),color=tint,letterSpacing=1.5.sp,fontWeight=FontWeight.Bold,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.fillMaxWidth(.56f))
            Text(if(weather!=null)weather.temp.toString()+"°" else now.format(DateTimeFormatter.ofPattern("HH:mm")),fontFamily=serif,color=tint,fontSize=if(wide)49.sp else 37.sp,lineHeight=if(wide)55.sp else 42.sp,letterSpacing=(-2).sp)
            Text(weather?.words?:status.ifEmpty{"Hourly forecast"},color=tint,fontSize=14.sp,maxLines=1,fontWeight=FontWeight.Medium,modifier=Modifier.fillMaxWidth(.55f))
            if(wide && weather!=null && LocalDensity.current.fontScale<=1.2f)Text((if(weather.feels > -999)"Feels "+weather.feels+"°   ·   " else "")+weather.wind+" km/h",fontSize=12.sp,color=tint)
            Spacer(Modifier.height(if(wide)56.dp else 45.dp))
        }
    }
}
@Composable fun MainActivity.Weather(){
    Harbour(LocalConfiguration.current.screenWidthDp>=480)
    Heading("Next eight hours","Refresh"){refresh(true)}
    if(status!="")Caption(status)
    sky?.let{w->
        val high=maxOf(1.0,w.hours.maxOf{it.rain})
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())){
            w.hours.forEach{h->
                Column(Modifier.width(64.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Caption(h.time+":00")
                    Text(h.temp.toString()+"°",fontSize=19.sp)
                    Box(Modifier.height(80.dp),contentAlignment=Alignment.BottomCenter){
                        Box(Modifier.size(16.dp,(2+76*h.rain/high).dp).background(accent,RoundedCornerShape(6.dp)))
                    }
                    Caption(h.rain.toString())
                }
            }
        }
        Caption("Rain in mm    ·    Wind "+w.wind+" km/h")
        if(w.daylight.isNotEmpty())Text(w.daylight)
        Caption(w.source+"  ·  "+java.util.Date(prefs.getLong("skyAt",0)).toString())
    }
    Heading("Forecast settings")
    var city by remember{mutableStateOf(get("city","Copenhagen"))}
    var lat by remember{mutableStateOf(get("lat","55.6761"))}
    var lon by remember{mutableStateOf(get("lon","12.5683"))}
    var yr by remember{mutableStateOf(get("source")=="yr")}
    Row{FilterChip(!yr,{yr=false},{Text("Open-Meteo")});Spacer(Modifier.width(10.dp));FilterChip(yr,{yr=true},{Text("MET Norway")})}
    Field(city,"Place label"){city=it}
    Row{Box(Modifier.weight(1f)){Field(lat,"Latitude"){lat=it}};Spacer(Modifier.width(8.dp));Box(Modifier.weight(1f)){Field(lon,"Longitude"){lon=it}}}
    Caption("Only these coordinates go to the forecast service. No GPS access.")
    Button(onClick={
        if(lat.toDoubleOrNull()?.let{it in -90.0..90.0}!=true||lon.toDoubleOrNull()?.let{it in -180.0..180.0}!=true) notice("Check latitude and longitude")
        else if(syncing)notice("Wait until refresh finishes") else{
            put("city",city.trim().ifEmpty{"Forecast"});put("lat",lat);put("lon",lon);put("source",if(yr)"yr" else "open")
            sky=null;put("forecast","");refresh(true)
        }
    }){Text("Apply location")}
}
@Composable fun MainActivity.PreviewPane(i:Item){
    if(i.kind=="File"){FileView(i);return}
    if(i.kind=="App"){
        Row(verticalAlignment=Alignment.CenterVertically){Glyph(i);Spacer(Modifier.width(12.dp));Label("Android app")}
    }else Label(if(i.kind=="Copy")i.hint else i.kind)
    Spacer(Modifier.height(18.dp))
    SelectionContainerFix(i.name)
    if(i.kind!="Copy" && i.hint!="")Caption(i.hint)
    Spacer(Modifier.height(14.dp))
    Button(onClick={execute(i)}){Text(when(i.kind){"Copy"->"Copy result";"App","Event","Web"->"Open";"Task","Note"->"Edit";else->"Continue"})}
    if(i.kind=="App")TextButton(onClick={pin(i.id)}){Text(if(i.id in favorites)"Unpin" else "Pin to launchpad")}
}
@Composable fun SelectionContainerFix(s:String)=androidx.compose.foundation.text.selection.SelectionContainer{
    Text(s,fontFamily=serif,fontSize=30.sp,lineHeight=38.sp)
}

