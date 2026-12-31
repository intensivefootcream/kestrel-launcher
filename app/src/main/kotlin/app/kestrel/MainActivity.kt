package app.kestrel

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.provider.CalendarContract
import android.provider.DocumentsContract as DC
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import org.json.*
import java.time.*
import java.time.format.DateTimeFormatter

class LaunchTile: TileService() {
    override fun onClick(){
        val i=Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if(Build.VERSION.SDK_INT>=34) startActivityAndCollapse(PendingIntent.getActivity(this,0,i,PendingIntent.FLAG_IMMUTABLE))
        else startActivityAndCollapse(i)
    }
}
data class Item(val name:String,val kind:String,val id:String="",val hint:String="",val uri:Uri?=null,val mime:String="")
data class Entry(val task:Boolean,val text:String,val done:Boolean=false,val due:String="",val id:String=java.util.UUID.randomUUID().toString())

class MainActivity:ComponentActivity(){
    val prefs by lazy { getSharedPreferences("palette",0) }
    fun get(k:String,d:String="")=prefs.getString(k,d)?:d
    fun put(k:String,v:String){prefs.edit().putString(k,v).apply()}
    var apps by mutableStateOf(listOf<Item>())
    var files by mutableStateOf(listOf<Item>())
    var events by mutableStateOf(listOf<Item>())
    var entries by mutableStateOf(listOf<Entry>())
    var favorites by mutableStateOf(listOf<String>())
    var mode by mutableStateOf("System")
    var minimal by mutableStateOf(false)
    var motion by mutableStateOf(true)
    var page by mutableStateOf("")
    var query by mutableStateOf("")
    var selection by mutableIntStateOf(0)
    var selected by mutableStateOf<Item?>(null)
    var editing by mutableStateOf(Entry(false,""))
    var sky by mutableStateOf<Sky?>(null)
    var xml by mutableStateOf("")
    var status by mutableStateOf("")
    var fileStatus by mutableStateOf("")
    var calendarStatus by mutableStateOf("")
    var provider by mutableStateOf("OpenAI")
    var conversation by mutableStateOf(listOf<Pair<String,String>>())
    var busy by mutableStateOf(false)
    var draft by mutableStateOf("")
    var translation by mutableStateOf(false)
    var image by mutableStateOf<Bitmap?>(null)
    private val history=mutableListOf<String>()
    var webLinks by mutableStateOf(mapOf<String,String>())
    var webText by mutableStateOf("")
    var nav by mutableIntStateOf(0)
    var now by mutableStateOf(LocalDateTime.now())
    val calendar=registerForActivityResult(RequestPermission()){ agenda() }
    val folder=registerForActivityResult(OpenDocumentTree()){ uri->
        if(uri!=null) runCatching {
            contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            index()
        }.onFailure{notice("Choose a subfolder such as Documents/Kestrel")}
    }
    val picture=registerForActivityResult(OpenDocument()){it?.let{loadImage(it)}}
    val projection=registerForActivityResult(StartActivityForResult()){ result->
        if(result.resultCode==RESULT_OK && result.data!=null){
            window.decorView.alpha=0f
            runCatching{ startForegroundService(Intent(this,Capture::class.java).putExtra("data",result.data)) }
                .onFailure{window.decorView.alpha=1f;notice("Capture unavailable")}
            window.decorView.postDelayed({ window.decorView.alpha=1f },5500)
        }
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        window.setDecorFits()
        mode=get("theme","System");minimal=get("minimal")=="yes";motion=get("motion")!="off"
        provider=get("provider","OpenAI")
        val links=JSONObject(get("links","{}"))
        webLinks=links.keys().asSequence().associateWith{links.getString(it)}
        favorites=get("pins").split('|').filter{it.isNotBlank()}
        val a=JSONArray(get("entries","[]"))
        entries=(0 until a.length()).map{
            val o=a.getJSONObject(it)
            Entry(o.getBoolean("task"),o.getString("text"),o.getBoolean("done"),o.optString("due"),o.getString("id"))
        }
        xml=get("rates")
        runCatching{sky=weather(get("forecast"),get("source")=="yr")}
        handle(intent)
        setContent { Palette() }
        lifecycleScope.launch{while(isActive){now=LocalDateTime.now();delay(30000)}}
        lifecycleScope.launch{Capture.frames.collect{frame->
            if(frame!=null){
                Capture.frames.value=null
                window.decorView.alpha=1f
                if(frame.width<=1) notice("Capture stopped. Try sharing another window.")
                else {image=frame;go("Studio")}
            }
        }}
        index()
    }
    private fun android.view.Window.setDecorFits(){
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(this,false)
        isNavigationBarContrastEnforced=false
    }
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);handle(intent)}
    fun handle(i:Intent){
        if(i.action==Intent.ACTION_SEND) {
            home()
            i.getCharSequenceExtra(Intent.EXTRA_TEXT)?.let{search(it.toString().take(24000))}
            i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.takeIf{it.scheme=="content"}?.let{ loadImage(it) }
        } else if(i.action==Intent.ACTION_ASSIST) home()
    }
    var syncing=false
    override fun onResume(){
        super.onResume()
        agenda()
        lifecycleScope.launch{
            apps=withContext(Dispatchers.IO){
                val pm=packageManager
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
                    .filter{it.activityInfo.packageName!=packageName}.map{
                        Item(it.loadLabel(pm).toString(),"App",ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString(),it.activityInfo.packageName)
                    }.distinctBy{it.id}.sortedBy{it.name.lowercase()}
            }
        }
        refresh()
    }
    fun go(s:String){
        if(s=="") history.clear()
        else if(page.isNotBlank() && page!=s && page!="Studio") history.add(page)
        page=s;nav++
    }
    fun search(s:String){
        query=s;selection=0
        if(s.equals("ai ",true)||s.equals("tr ",true)){query="";newChat("",s.startsWith("tr",true))}
    }
    fun home(){search("");go("")}
    fun back(){
        when{
            page=="Studio"->{image=null;go("")}
            page.isNotEmpty()->{ page=history.removeLastOrNull()?:"";nav++ }
            query.isNotEmpty()->search("")
            else->finish()
        }
    }
    fun notice(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    fun launch(i:Intent,close:Boolean=false){
        runCatching{startActivity(i);if(close)finish()}.onFailure{notice("No available app for this action")}
    }
    fun copy(s:String,close:Boolean=false){
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Kestrel",s))
        if(Build.VERSION.SDK_INT<33)notice("Copied")
        if(close)finish()
    }
    fun write(list:List<Entry>){
        entries=list
        val a=JSONArray()
        list.forEach{a.put(JSONObject().put("task",it.task).put("text",it.text).put("done",it.done).put("due",it.due).put("id",it.id))}
        put("entries",a.toString())
    }
    fun edit(e:Entry){editing=e;go(if(e.task)"Task" else "Note")}
    fun pin(id:String){
        favorites=if(id in favorites) favorites-id else (listOf(id)+favorites).take(16)
        put("pins",favorites.joinToString("|"))
    }
    fun agenda(){
        if(checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED){
            events=emptyList();calendarStatus="Connect calendar";return
        }
        lifecycleScope.launch {
            val result=withContext(Dispatchers.IO){runCatching{
                val start=System.currentTimeMillis()
                val builder=CalendarContract.Instances.CONTENT_URI.buildUpon()
                ContentUris.appendId(builder,start);ContentUris.appendId(builder,start+7*86400000L)
                val list=mutableListOf<Item>()
                contentResolver.query(builder.build(),arrayOf("title","begin","event_id","allDay","end"),"visible=1",null,"begin ASC")?.use {
                    while(it.moveToNext() && list.size<150){
                        val all=it.getInt(3)==1
                        val dt=Instant.ofEpochMilli(it.getLong(1)).atZone(if(all)ZoneOffset.UTC else ZoneId.systemDefault())
                        val label=(if(dt.toLocalDate()==LocalDate.now())"" else dt.format(DateTimeFormatter.ofPattern("EEE ")))+
                            if(all)"All day" else dt.format(DateTimeFormatter.ofPattern("HH:mm"))
                        list+=Item(it.getString(0)?:"Untitled","Event",it.getLong(2).toString(),label,
                            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI,it.getLong(2)))
                    }
                }
                list
            }}
            events=result.getOrDefault(emptyList())
            calendarStatus=if(result.isSuccess)"No events this week" else "Calendar unavailable"
        }
    }
    var scan:Job?=null
    fun index(){
        scan?.cancel()
        fileStatus="Indexing…"
        scan=lifecycleScope.launch {
            val roots=contentResolver.persistedUriPermissions.filter{it.isReadPermission && DC.isTreeUri(it.uri)}
            var failed=false
            val list=withContext(Dispatchers.IO){
                val found=mutableListOf<Item>()
                val visited=hashSetOf<Uri>()
                for(perm in roots) runCatching{
                    val root=perm.uri
                    val queue=ArrayDeque<String>()
                    queue.add(DC.getTreeDocumentId(root))
                    while(queue.isNotEmpty() && found.size<5000 && visited.size<1200){
                        ensureActive()
                        val children=DC.buildChildDocumentsUriUsingTree(root,queue.removeFirst())
                        if(!visited.add(children)) continue
                        contentResolver.query(children,arrayOf("document_id","_display_name","mime_type"),null,null,null)?.use{
                            while(it.moveToNext() && found.size<5000){
                                val id=it.getString(0);val type=it.getString(2)?:"application/octet-stream"
                                if(type==DC.Document.MIME_TYPE_DIR)queue.add(id)
                                else found+=Item(it.getString(1)?:id,"File",id,type.substringAfter('/'),DC.buildDocumentUriUsingTree(root,id),type)
                            }
                        }
                    }
                }.onFailure{failed=true}
                found
            }
            files=list
            fileStatus=when{roots.isEmpty()->"Add a search folder";failed->"Some folders unavailable";else->list.size.toString()+" files indexed"}
        }
    }
    fun refresh(force:Boolean=false){
        if(syncing)return
        val t=System.currentTimeMillis()
        val rates=force||t-prefs.getLong("ratesAt",0)>12*3600000
        val forecast=force||t-prefs.getLong("skyAt",0)>30*60000
        if(!rates && !forecast)return
        syncing=true
        lifecycleScope.launch{
            status="Updating…"
            val yr=get("source")=="yr"
            val path=skyUrl(get("lat").toDoubleOrNull()?:55.6761,get("lon").toDoubleOrNull()?:12.5683,yr)
            var error=false
            if(forecast) runCatching{
                val raw=withContext(Dispatchers.IO){fetch(path)}
                sky=weather(raw,yr);put("forecast",raw);prefs.edit().putLong("skyAt",t).apply()
            }.onFailure{error=true}
            status=if(error)"Forecast offline" else ""
            if(rates)runCatching{
                val data=withContext(Dispatchers.IO){fetch("www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml")}
                require(data.contains("DKK"));xml=data;put("rates",data);prefs.edit().putLong("ratesAt",t).apply()
            }
            syncing=false
        }
    }
    var chatDraft=""
    var trDraft=""
    fun newChat(s:String,tr:Boolean=false){
        if(translation)trDraft=draft else chatDraft=draft
        translation=tr;draft=s.ifEmpty{if(tr)trDraft else chatDraft};go(if(tr)"Translate" else "Ask")
    }
    fun send(){
        if(busy || draft.isBlank()) return
        val token=runCatching{secret(this,provider)}.getOrNull()
        if(token.isNullOrBlank()){if(translation){webText=draft;go("Google Translate")}else go("Connections");return}
        val p=provider
        val tr=translation
        val msg=draft
        val instructions=if(tr)"Translate into "+get("language","Danish")+". Respond with only the translation." else get("instructions")
        val past=if(tr) emptyList() else conversation
        val model=get("model$p",providers.getValue(p).second)
        busy=true;draft=""
        lifecycleScope.launch{
            val answer=runCatching{withContext(Dispatchers.IO){chat(p,model,token,instructions,past+("user" to msg))}}
            if(answer.isSuccess){
                val reply=answer.getOrThrow()
                if(tr)translationResult=reply else conversation=(past+("user" to msg)+("assistant" to reply)).takeLast(40)
            } else {
                if(draft.isBlank())draft=msg
                notice("Request failed. Check network, model, quota and key.")
            }
            busy=false
        }
    }
    var translationResult by mutableStateOf("")
    fun execute(i:Item){
        when(i.kind){
            "App"->launch(Intent.makeMainActivity(ComponentName.unflattenFromString(i.id)!!),true)
            "Copy"->copy(i.name,true)
            "File"->{selected=i;go("Preview")}
            "Task","Note"->entries.find{it.id==i.id}?.let{edit(it)}
            "Event"->{selected=i;go("Event")}
            "Web"->launch(Intent(Intent.ACTION_VIEW,Uri.parse(i.id)),true)
            else->when(i.id){
                "ask"->newChat(i.hint)
                "tr"->newChat(i.hint,true)
                "t","n"->if(i.hint.isBlank()) edit(Entry(i.id=="t","")) else {write(listOf(Entry(i.id=="t",i.hint))+entries);home();notice("Saved")}
                "clip"->{
                    val s=getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()
                    if(s.isNullOrBlank())notice("Copy some text first") else {search(s.take(24000));go("")}
                }
                "event"->launch(Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI).putExtra(CalendarContract.Events.TITLE,i.hint))
                "photo"->picture.launch(arrayOf("image/*"))
                "shot"->projection.launch(getSystemService(android.media.projection.MediaProjectionManager::class.java).createScreenCaptureIntent())
                "volume"->getSystemService(AudioManager::class.java).adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_SAME,AudioManager.FLAG_SHOW_UI)
                "folder"->folder.launch(null)
                "minimal"->{minimal=!minimal;put("minimal",if(minimal)"yes" else "no");home()}
                "rates"->{refresh(true);notice("Updating ECB rates")}
                else->go(i.id)
            }
        }
    }
}

