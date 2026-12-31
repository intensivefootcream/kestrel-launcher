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

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.input.PasswordVisualTransformation
import java.time.LocalDate

@Composable fun Field(value:String,label:String,multi:Boolean=false,password:Boolean=false,modifier:Modifier=Modifier,change:(String)->Unit){
    OutlinedTextField(value,change,modifier.fillMaxWidth().padding(vertical=4.dp),label={Text(label)},singleLine=!multi,minLines=if(multi)3 else 1,
        visualTransformation=if(password)PasswordVisualTransformation() else VisualTransformation.None,shape=RoundedCornerShape(14.dp))
}
@Composable fun Action(label:String,desc:String="",run:()->Unit){
    Row(Modifier.fillMaxWidth().clip(shape).clickable(onClick=run).heightIn(min=56.dp).padding(horizontal=6.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){Text(label,fontWeight=FontWeight.Medium);if(desc!="")Caption(desc)}
        Icon(Symbol.KeyboardArrowRight,null,tint=subtle)
    }
}
@Composable fun MainActivity.Detail(wide:Boolean){
    if(page=="Studio"){Studio();return}
    if(page=="Google Translate"){WebTranslation();return}
    if(page=="Ask"||page=="Translate"){ChatBox();return}
    val scroll=rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal=if(wide)32.dp else 16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
        when(page){
            "Weather"->Weather()
            "Settings"->SettingsPage()
            "Web shortcuts"->WebShortcuts()
            "Task","Note"->Editor()
            "Commands"->commands.forEach{item->Result(item,false){execute(item)}}
            "Preview"->selected?.let{FileView(it)}
            "Connections"->Connections()
            "Event"->selected?.let{
                Caption(it.hint)
                SelectionContainerFix(it.name)
                Action("Open calendar"){launch(Intent(Intent.ACTION_VIEW,it.uri))}
                Action("Make a task"){edit(Entry(true,it.name))}
                Action("Prepare with AI","Review the draft before sending"){newChat("Help me prepare for "+it.name)}
            }
            "Files"->{
                SelectionContainerFix(fileStatus)
                Caption("Choose a subfolder in Documents or Downloads. Android can block the top-level Downloads folder. Search covers up to 5,000 files in 1,200 folders.")
                Action("Add folder"){folder.launch(null)}
                Action("Refresh file index"){index()}
                Action("Search by name","Type f followed by a space"){go("");search("f ")}
                contentResolver.persistedUriPermissions.filter{it.isReadPermission}.forEach{
                    Action("Remove access",it.uri.lastPathSegment?:"Folder"){
                        runCatching{contentResolver.releasePersistableUriPermission(it.uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
                        files=emptyList();index();nav++
                    }
                }
            }
            "Notebook"->{
                Row{TextButton(onClick={edit(Entry(true,""))}){Text("+ Task")};TextButton(onClick={edit(Entry(false,""))}){Text("+ Note")}}
                if(entries.isNotEmpty())Action("Draft a daily brief","Review the local task and calendar text before sending"){newChat("Plan my day using these tasks and upcoming events. Identify three priorities.\n"+(entries.filter{it.task&&!it.done}.map{it.text+" "+it.due}+events.map{it.hint+" "+it.name}).joinToString("\n").take(8000))}
                if(entries.isEmpty())Caption("Type t followed by a space and a task, or n and a note. Press Enter to save.")
                Heading("Tasks")
                entries.filter{it.task}.sortedBy{it.done}.forEach{TaskRow(it)}
                Heading("Notes")
                entries.filterNot{it.task}.forEach{e->Action(e.text){edit(e)}}
            }
            "Agenda"->{
                Action("Add event","Review and save it in your calendar app"){execute(command("","event"))}
                if(events.isEmpty()){
                    if(calendarStatus=="Connect calendar"){
                        Action("Connect calendar","Allow read access to show the next seven days here."){calendar.launch(android.Manifest.permission.READ_CALENDAR)}
                        Action("Review Android permissions"){appSettings()}
                    } else Caption(calendarStatus)
                }
                events.forEach{EventLine(it)}
            }
            "Guide"->{
                SelectionContainerFix("Start by typing.")
                Caption("Kestrel opens over your workspace. Add it to Quick Settings, pin it to the DeX taskbar or make it your assistant. Tap a command below to try it.")
                listOf("12 x 49,95" to "Calculate locally","100 EUR to DKK" to "Convert at the dated ECB rate","t Review proposal" to "Save a task","n Book ideas" to "Save a note","f " to "Search linked folders","ai " to "Open chat","tr " to "Translate in place","wc A short line" to "Count text","clip" to "Use copied text","ev Lunch" to "Draft a calendar event","yt Copenhagen" to "Search YouTube · g for Google, maps or wiki").forEach{(key,desc)->
                    Action(key,desc){go("");search(key)}
                }
                DividerLine()
                Heading("Keyboard")
                listOf("↑ ↓     Select a result","Enter     Run or copy","Esc     Back, clear or close","Ctrl K     Return to search","Ctrl P     Pin selected app","Alt 1–6     Task, note, ask, translate, capture, files","Ctrl Shift S     Screenshot","Ctrl Enter     Send chat or exit Studio","Ctrl S     Save task or note","Ctrl ,     Settings","F1     This guide").forEach{Text(it)}
                Button(onClick={put("guided","yes");home()}){Text("Start searching")}
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}
fun MainActivity.appSettings()=launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))
@Composable fun MainActivity.SettingsPage(){
    Heading("Appearance")
    val themes=listOf("System","Light","Dark","AMOLED")
    BoxWithConstraints(Modifier.fillMaxWidth()){
    val perLine=if(maxWidth<350.dp || LocalDensity.current.fontScale>1.1f)2 else 4
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
    themes.chunked(perLine).forEach{group->
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        group.forEach{m->
            Column(Modifier.weight(1f).clip(shape).clickable{mode=m;put("theme",m)}.border(if(m==mode)2.dp else 1.dp,if(m==mode)accent else colors.outlineVariant,shape).padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(8.dp)).background(when(m){"Light"->Color.White;"Dark"->Color(0xFF101B1C);"AMOLED"->Color.Black;else->colors.surfaceVariant})){
                    Image(painterResource(if(m=="Light"||m=="System")R.drawable.harbour else R.drawable.dusk),null,Modifier.padding(6.dp).fillMaxSize(),contentScale=ContentScale.FillWidth)
                }
                Text(m,fontSize=12.sp)
            }
        }
    }}}}
    Row(verticalAlignment=Alignment.CenterVertically){Text("Search only",Modifier.weight(1f));Switch(minimal,{minimal=it;put("minimal",if(it)"yes" else "no")})}
    Row(verticalAlignment=Alignment.CenterVertically){Text("Motion",Modifier.weight(1f));Switch(motion,{motion=it;put("motion",if(it)"on" else "off")})}
    DividerLine()
    Heading("Sources & access")
    Action("Weather",get("city","Copenhagen")+"  ·  "+if(get("source")=="yr")"MET Norway" else "Open-Meteo"){go("Weather")}
    Action("Search folders",fileStatus){go("Files")}
    Action("Calendar","View this week or add an event"){go("Agenda")}
    Action("Web shortcuts","Search your own sites with a keyword"){go("Web shortcuts")}
    Action("AI and translation",provider+"  ·  Optional API key"){go("Connections")}
    Action("Digital assistant","Choose Kestrel if available on this device"){
        val role=getSystemService(android.app.role.RoleManager::class.java)
        if(role.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT) && !role.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT))
            launch(role.createRequestRoleIntent(android.app.role.RoleManager.ROLE_ASSISTANT))
        else launch(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
    }
    Action("App permissions"){appSettings()}
    Action("Shortcuts and quick start","F1"){go("Guide")}
    Action("Kestrel 1.0","Check releases on GitHub"){launch(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/intensivefootcream/kestrel-launcher/releases/latest")))}
    Caption("No telemetry. Notes and tasks live on this device. Weather and ECB requests use the internet. Chat, translation and web search send your submitted text to the selected service.")
}
@Composable fun MainActivity.Editor(){
    val original=editing
    var e by remember(original){mutableStateOf(original)}
    val focus=remember{FocusRequester()}
    LaunchedEffect(original){focus.requestFocus()}
    fun save(){
        if(e.text.isBlank()){notice("Add some text first");return}
        if(e.due.isNotEmpty() && runCatching{LocalDate.parse(e.due)}.isFailure){notice("Use YYYY-MM-DD");return}
        write(listOf(e.copy(text=e.text.trim()))+entries.filterNot{it.id==e.id});home()
    }
    Field(e.text,if(e.task)"What needs doing?" else "Your note",true,modifier=Modifier.focusRequester(focus).onPreviewKeyEvent{
        if(it.nativeKeyEvent.run{action==Key.ACTION_DOWN && isCtrlPressed && keyCode==Key.KEYCODE_S}){save();true}else false
    }){e=e.copy(text=it)}
    if(e.task) Field(e.due,"Due date · YYYY-MM-DD"){e=e.copy(due=it)}
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Button(onClick={save()}){Text("Save   Ctrl S")}
        TextButton(onClick={e=e.copy(task=!e.task,done=false,due="")}){Text(if(e.task)"Make note" else "Make task")}
    }
    Action("Share via…","Send to another app, such as Keep or Samsung Notes"){launch(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,e.text),null))}
    Action("Draft in chat","Review before sending"){newChat(e.text)}
    var confirm by remember{mutableStateOf(false)}
    if(entries.any{it.id==e.id})TextButton(onClick={if(confirm){write(entries.filterNot{it.id==e.id});home()}else confirm=true}){Text(if(confirm)"Confirm deletion" else "Delete",color=colors.error)}
}
@Composable fun MainActivity.Connections(){
    var p by remember{mutableStateOf(provider)}
    var model by remember(p){mutableStateOf(get("model$p",providers.getValue(p).second))}
    var token by remember(p){mutableStateOf("")}
    var system by remember{mutableStateOf(get("instructions"))}
    var lang by remember{mutableStateOf(get("language","Danish"))}
    Caption("AI chat and model translations use your chosen provider’s API. Usage may cost money. A chat subscription may not include API access. Changing providers clears the conversation.")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        providers.keys.forEach{FilterChip(p==it,{p=it},{Text(it)})}
    }
    Field(model,"Model ID"){model=it}
    Field(token,if(getSharedPreferences("keys",0).contains(p))"Key saved · leave blank to keep" else "API key",password=true){token=it}
    Field(lang,"Translate into"){lang=it}
    Field(system,"Persistent chat instructions",true){system=it}
    Button(enabled=!busy,onClick={
        runCatching{
            if(token.isNotBlank())secret(this,p,token.trim())
            if(p!=provider || model!=get("model$p",providers.getValue(p).second)){conversation=emptyList();translationResult=""}
            provider=p;put("provider",p);put("model$p",model.trim().ifBlank{providers.getValue(p).second})
            put("instructions",system);put("language",lang.ifBlank{"Danish"});back()
        }.onFailure{notice("Could not save credentials")}
    }){Text("Save and continue")}
    TextButton(onClick={secret(this,p,"");token="";notice("Key removed")}){Text("Remove saved key")}
}
@Composable fun MainActivity.ChatBox(){
    val focus=remember{FocusRequester()}
    val scroll=rememberScrollState()
    LaunchedEffect(page){focus.requestFocus()}
    LaunchedEffect(conversation,busy,translationResult){scroll.animateScrollTo(scroll.maxValue)}
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp,vertical=8.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            TextButton(onClick={go("Connections")}){Text(provider+"  ·  "+if(translation)get("language","Danish") else "Model & key")}
            Spacer(Modifier.weight(1f))
            TextButton(enabled=!busy,onClick={conversation=emptyList();translationResult="";draft=""}){Text("Clear")}
        }
        Column(Modifier.weight(1f).verticalScroll(scroll),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(!translation && !getSharedPreferences("keys",0).contains(provider))Action("Connect "+provider,"Requires a provider API key. Usage may incur charges."){go("Connections")}
            if(translation){
                Caption("Google Translate opens here without an API key. Sending shares this text with Google. If you have connected a model, Send uses that provider instead.")
                if(translationResult!=""){SelectionContainer{Text(translationResult)};TextButton(onClick={copy(translationResult)}){Text("Copy translation")}}
            }else{
                if(conversation.isEmpty())SelectionContainerFix("What’s on your mind?")
                conversation.forEach{(role,text)->
                    Label(if(role=="user")"You" else provider)
                    SelectionContainer{Text(text)}
                    if(role!="user")Row{
                        TextButton(onClick={copy(text)}){Text("Copy")}
                        TextButton(onClick={edit(Entry(true,text))}){Text("Make task")}
                    }
                }
            }
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        Field(draft,if(translation)"Translate into "+get("language","Danish") else "Message "+provider,true,modifier=Modifier.focusRequester(focus).heightIn(max=155.dp)){draft=it}
        Row(Modifier.horizontalScroll(rememberScrollState())){
            Button(enabled=!busy && draft.isNotBlank(),onClick={send()}){Text(if(translation && !getSharedPreferences("keys",0).contains(provider))"Google Translate   Ctrl Enter" else "Send   Ctrl Enter")}
            if(translation && getSharedPreferences("keys",0).contains(provider))TextButton(enabled=draft.isNotBlank(),onClick={webText=draft;go("Google Translate")}){Text("Google Translate")}
        }
    }
}
