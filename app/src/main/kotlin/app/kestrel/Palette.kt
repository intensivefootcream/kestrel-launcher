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

val colors @Composable get()=MaterialTheme.colorScheme
val ink @Composable get()=colors.onSurface
val subtle @Composable get()=colors.onSurfaceVariant
val accent @Composable get()=colors.primary
val night @Composable get()=colors.surface.luminance()<.4
val serif=FontFamily.Serif
val mono=FontFamily.Monospace
val shape=RoundedCornerShape(16.dp)
val Symbol=Icons.Outlined
@Composable fun Label(s:String,mod:Modifier=Modifier)=Text(s.uppercase(),mod,color=subtle,fontWeight=FontWeight.Bold,fontSize=11.sp,letterSpacing=1.6.sp)
@Composable fun Caption(s:String,mod:Modifier=Modifier)=Text(s,mod,color=subtle,fontSize=13.sp,lineHeight=19.sp)
@Composable fun KeyCap(s:String){
    Text(s,Modifier.border(1.dp,colors.outlineVariant,RoundedCornerShape(6.dp)).padding(horizontal=7.dp,vertical=3.dp),
        fontFamily=mono,color=subtle,fontSize=12.sp,lineHeight=15.sp)
}
@Composable fun Tool(icon:ImageVector,name:String,click:()->Unit){
    IconButton(onClick=click,modifier=Modifier.size(48.dp)){Icon(icon,name,tint=ink,modifier=Modifier.size(22.dp))}
}
@Composable fun DividerLine()=HorizontalDivider(color=colors.outlineVariant)
@Composable fun MainActivity.Palette(){
    val dark=mode=="Dark"||mode=="AMOLED"||(mode=="System" && isSystemInDarkTheme())
    val base=if(mode=="AMOLED")Color.Black else if(dark)Color(0xFF101B1C) else Color(0xFFF9F9F4)
    val scheme=if(dark) darkColorScheme(primary=Color(0xFFBDEFA2),onPrimary=Color(0xFF103C31),surface=base,background=base,
        onSurface=Color(0xFFF2F6EA),onSurfaceVariant=Color(0xFFA8BEB7),surfaceVariant=Color(0xFF1F302F),
        primaryContainer=Color(0xFF234A3D),onPrimaryContainer=Color(0xFFDEFFCD),outlineVariant=Color(0xFF354844),outline=Color(0xFF79988B))
    else lightColorScheme(primary=Color(0xFF146044),onPrimary=Color.White,surface=base,background=base,onSurface=Color(0xFF152F2A),
        onSurfaceVariant=Color(0xFF536960),surfaceVariant=Color(0xFFEDF0E9),primaryContainer=Color(0xFFDCF1DD),
        onPrimaryContainer=Color(0xFF123E30),outlineVariant=Color(0xFFD3DDD3),outline=Color(0xFF749085))
    SideEffect{
        androidx.core.view.WindowCompat.getInsetsController(window,window.decorView).apply{
            isAppearanceLightStatusBars=!dark;isAppearanceLightNavigationBars=!dark
        }
    }
    MaterialTheme(colorScheme=scheme){
        BackHandler{back()}
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0x88060E10)).windowInsetsPadding(WindowInsets.safeDrawing)){
            val large=maxWidth>=840.dp && maxHeight>=490.dp
            val wide=maxWidth>=840.dp && LocalDensity.current.fontScale<1.6f
            if(large)Box(Modifier.matchParentSize().clickable(onClickLabel="Dismiss"){finish()})
            val radius=if(large)28.dp else 0.dp
            Surface(color=base,contentColor=ink,shape=RoundedCornerShape(radius),modifier=Modifier.align(Alignment.Center)
                .fillMaxWidth(if(large).90f else 1f).fillMaxHeight(if(large).89f else 1f)
                .onPreviewKeyEvent{e->
                    val k=e.nativeKeyEvent
                    if(k.action!=Key.ACTION_DOWN)false else when{
                        k.keyCode==Key.KEYCODE_ESCAPE->{back();true}
                        k.keyCode==Key.KEYCODE_F1->{go("Guide");true}
                        k.isCtrlPressed && k.keyCode==Key.KEYCODE_COMMA->{go("Settings");true}
                        k.isCtrlPressed && k.keyCode==Key.KEYCODE_K->{home();true}
                        k.isCtrlPressed && k.isShiftPressed && k.keyCode==Key.KEYCODE_S->{execute(command("","shot"));true}
                        k.isCtrlPressed && k.keyCode==Key.KEYCODE_ENTER && page=="Studio"->{back();true}
                        k.isCtrlPressed && k.keyCode==Key.KEYCODE_ENTER && page in listOf("Ask","Translate")->{send();true}
                        k.isAltPressed && k.keyCode in Key.KEYCODE_1..Key.KEYCODE_6 && page==""->{execute(quick[k.keyCode-Key.KEYCODE_1]);true}
                        else->false
                    }
                }){
                Column{
                    val compact=this@BoxWithConstraints.maxHeight<450.dp
                    if(!compact||page!="") Row(Modifier.fillMaxWidth().padding(start=if(wide)26.dp else 14.dp,end=8.dp).heightIn(min=if(compact)48.dp else 64.dp),verticalAlignment=Alignment.CenterVertically){
                        if(page=="") {
                            Image(painterResource(R.drawable.mark),null,Modifier.size(32.dp))
                            Spacer(Modifier.width(10.dp))
                        } else Tool(Symbol.ArrowBack,"Back · Esc"){back()}
                        Text(page.ifEmpty{"Kestrel"},Modifier.weight(1f),fontFamily=serif,fontSize=23.sp,letterSpacing=(-.6).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        if(wide && page=="" && LocalDensity.current.fontScale<1.3f)Caption(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM    ·    HH:mm")),Modifier.padding(end=16.dp))
                        if(page!="Guide")Tool(Symbol.Info,"Guide · F1"){go("Guide")}
                        if(page!="Settings")Tool(Symbol.Settings,"Settings · Ctrl comma"){go("Settings")}
                        Tool(Symbol.Close,"Close Kestrel"){finish()}
                    }
                    if(page=="")Home(wide,compact) else key(page){Detail(wide)}
                }
            }
        }
    }
}
@Composable fun MainActivity.Home(wide:Boolean,compact:Boolean){
    val focus=remember{FocusRequester()}
    val keyboard=LocalSoftwareKeyboardController.current
    val list=rememberLazyListState()
    val data=remember(query,apps,favorites,files,entries,events,xml,webLinks,fileStatus){results()}
    val active=data.getOrNull(selection)
    val empty=query.isBlank()
    var navigating by remember(query){mutableStateOf(false)}
    val pad=if(wide)26.dp else 14.dp
    LaunchedEffect(nav){focus.requestFocus()}
    LaunchedEffect(selection,query,navigating,wide,compact){
        if(data.isNotEmpty()){
            val info=list.layoutInfo.visibleItemsInfo
            if(selection==0||info.none{it.index==selection && it.offset+it.size<=list.layoutInfo.viewportEndOffset})list.scrollToItem(selection.coerceIn(data.indices))
        }
    }
    Column(Modifier.fillMaxSize()){
        Row(Modifier.padding(horizontal=pad,vertical=if(compact)5.dp else 0.dp).fillMaxWidth().clip(shape)
            .background(if(night)colors.surfaceVariant else Color.White).border(1.3.dp,accent.copy(alpha=.65f),shape)
            .heightIn(min=if(compact)52.dp else 64.dp).padding(start=17.dp,end=6.dp),verticalAlignment=Alignment.CenterVertically){
            Icon(Symbol.Search,null,tint=accent,modifier=Modifier.size(25.dp))
            BasicTextField(query,{search(it.take(24000))},Modifier.weight(1f).padding(horizontal=12.dp).focusRequester(focus)
                .semantics{contentDescription="Search Kestrel"}.onPreviewKeyEvent{
                    val k=it.nativeKeyEvent
                    if(k.action!=Key.ACTION_DOWN || data.isEmpty())false else when(k.keyCode){
                        Key.KEYCODE_DPAD_DOWN,Key.KEYCODE_DPAD_UP->{
                            navigating=true;selection=(selection+(if(k.keyCode==Key.KEYCODE_DPAD_DOWN)1 else -1)+data.size)%data.size;true}
                        Key.KEYCODE_DPAD_RIGHT->if(empty && wide){go("Notebook");true}else false
                        Key.KEYCODE_ENTER,Key.KEYCODE_NUMPAD_ENTER->{active?.let{execute(it)};true}
                        Key.KEYCODE_P->if(k.isCtrlPressed && active?.kind=="App"){pin(active.id);true}else false
                        else->false
                    }
                },singleLine=true,textStyle=TextStyle(color=ink,fontSize=if(wide)21.sp else 17.sp),cursorBrush=SolidColor(accent),
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search,autoCorrectEnabled=false,showKeyboardOnFocus=false),
                keyboardActions=KeyboardActions(onSearch={active?.let{execute(it)}}),
                decorationBox={inner->Box(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{focus.requestFocus();keyboard?.show()},contentAlignment=Alignment.CenterStart){
                    if(query.isEmpty())Text(if(wide)"Search apps and files, calculate or type a command…" else "Search or type a command…",color=subtle,fontSize=if(wide)19.sp else 16.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    inner()
                }})
            if(!empty) Tool(Symbol.Clear,"Clear search"){search("");focus.requestFocus()}
            else Tool(Symbol.Menu,"All commands"){go("Commands")}
        }
        if(!wide && !compact && empty && !minimal && !navigating){
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start=pad,top=6.dp,bottom=2.dp)){
                quick.forEach{item->TextButton(onClick={execute(item)}){Glyph(item,19);Spacer(Modifier.width(6.dp));Text(when(item.id){"t"->"Task";"n"->"Note";"shot"->"Capture";"Files"->"Files";else->item.name})}}
            }
        }
        Row(Modifier.weight(1f).padding(top=if(compact)0.dp else 12.dp,bottom=6.dp)){
            Column(Modifier.weight(if(wide && !minimal).53f else 1f).padding(horizontal=pad)){
                if(!wide && empty && !minimal && !compact && !navigating){
                    LazyColumn(Modifier.fillMaxSize()){
                        item{Today(false)}
                        item{Heading("Applications","All commands"){go("Commands")}}
                        items(data.filter{it.kind=="App"}){row->Result(row,false){execute(row)}}
                    }
                }else{
                    if(!compact)Heading(if(empty)"Launchpad" else "Results",if(empty)"All commands" else ""){go("Commands")}
                    LazyColumn(Modifier.fillMaxSize(),state=list){
                        itemsIndexed(data){index,row->Result(row,selection==index){selection=index;execute(row)}}
                    }
                }
            }
            if(wide && !minimal){
                VerticalDivider(color=colors.outlineVariant)
                Column(Modifier.weight(.47f).verticalScroll(rememberScrollState()).padding(horizontal=pad,vertical=6.dp)){
                    if(empty)Today(true) else active?.let{PreviewPane(it)}
                }
            }
        }
        if(wide && !compact && LocalDensity.current.fontScale<1.3f){
            DividerLine()
            Row(Modifier.fillMaxWidth().heightIn(min=52.dp).padding(horizontal=pad),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                KeyCap("↑ ↓");Caption("Navigate");KeyCap("Enter");Caption(if(active?.kind=="Copy")"Copy" else "Open")
                KeyCap("Esc");Caption("Back")
                Spacer(Modifier.weight(1f))
                if(active?.kind=="App"){KeyCap("Ctrl P");Caption(if(active.id in favorites)"Unpin" else "Pin")}
                else {KeyCap("F1");Caption("Shortcuts")}
            }
        }
    }
}
@Composable fun Heading(title:String,action:String="",click:()->Unit={}){
    Row(Modifier.fillMaxWidth().heightIn(min=46.dp),verticalAlignment=Alignment.CenterVertically){
        Label(title,Modifier.weight(1f));if(action!="")TextButton(onClick=click){Text(action,fontSize=13.sp)}
    }
}
@Composable fun MainActivity.Glyph(i:Item,dp:Int=22){
    if(i.kind=="App"){
        val img=produceState<ImageBitmap?>(null,i.id){
            value=withContext(Dispatchers.IO){runCatching{packageManager.getActivityIcon(android.content.ComponentName.unflattenFromString(i.id)!!).toBitmap(96,96).asImageBitmap()}.getOrNull()}
        }.value
        if(img!=null){Image(img,null,Modifier.size(32.dp));return}
    }
    val color=accent
    val key=when(i.kind){"Task"->"t";"Note"->"n";"File"->"Files";"Event"->"event";else->i.id}
    if(key in listOf("ask","shot","Files","t","tr","n")){
        Canvas(Modifier.size(dp.dp)){
            val s=size.width/24
            fun line(x:Int,y:Int,a:Int,b:Int)=drawLine(color,Offset(x*s,y*s),Offset(a*s,b*s),s*1.7f,StrokeCap.Round)
            val stroke=androidx.compose.ui.graphics.drawscope.Stroke(1.7f*s)
            when(key){
                "ask"->{val p=Path().apply{moveTo(11*s,1*s);quadraticBezierTo(12*s,10*s,21*s,11*s);quadraticBezierTo(12*s,12*s,11*s,22*s);quadraticBezierTo(10*s,12*s,1*s,11*s);quadraticBezierTo(10*s,10*s,11*s,1*s)};drawPath(p,color);line(20,1,20,6);line(18,3,22,3)}
                "t"->{drawCircle(color,9*s,style=stroke);line(8,12,11,15);line(11,15,16,9)}
                "shot"->{for(x in listOf(3,21))for(y in listOf(3,21)){line(x,y,if(x==3)9 else 15,y);line(x,y,x,if(y==3)9 else 15)};drawCircle(color,4*s,style=stroke)}
                "Files"->{val p=Path().apply{moveTo(2*s,5*s);lineTo(9*s,5*s);lineTo(12*s,8*s);lineTo(22*s,8*s);lineTo(22*s,20*s);lineTo(2*s,20*s);close()};drawPath(p,color,style=stroke)}
                "tr"->{line(2,6,14,6);line(8,3,8,6);line(12,6,9,12);line(9,12,3,17);line(5,9,11,15);line(12,21,17,10);line(17,10,22,21);line(14,17,20,17)}
                else->{drawRoundRect(color,Offset(4*s,3*s),Size(16*s,18*s),CornerRadius(3*s),style=stroke);line(8,9,16,9);line(8,14,13,14)}
            }
        }
    }else Icon(when(key){"Weather"->Symbol.Place;"event","Agenda"->Symbol.DateRange;"Settings"->Symbol.Settings;"Guide"->Symbol.Info;"photo"->Symbol.Edit;else->if(i.kind=="Copy")Symbol.Check else Symbol.ArrowForward},null,tint=color,modifier=Modifier.size(dp.dp))
}
@Composable fun MainActivity.Result(i:Item,active:Boolean,click:()->Unit){
    val bg by animateColorAsState(if(active)colors.primaryContainer else Color.Transparent,tween(if(motion)110 else 0),label="Selection")
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(bg).semantics{selected=active}
        .clickable(onClick=click).heightIn(min=56.dp).padding(start=12.dp,end=10.dp,top=5.dp,bottom=5.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(32.dp),contentAlignment=Alignment.Center){Glyph(i)}
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)){
            Text(i.name,fontSize=16.sp,lineHeight=21.sp,fontWeight=if(active)FontWeight.SemiBold else FontWeight.Normal,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(i.hint.isNotBlank() && i.kind!="App")Text(i.hint,color=subtle,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(6.dp))
        if(i.kind=="App") IconButton(onClick={pin(i.id)}){Icon(Symbol.Star,if(i.id in favorites)"Unpin" else "Pin",tint=if(i.id in favorites)accent else colors.outline.copy(.55f),modifier=Modifier.size(20.dp))}
        else if(i.kind=="Action" && tags.containsKey(i.id))KeyCap(tags.getValue(i.id))
        else if(i.kind!="Action")Caption(i.kind)
        else Icon(Symbol.KeyboardArrowRight,null,tint=subtle)
    }
}

