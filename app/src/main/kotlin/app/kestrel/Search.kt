package app.kestrel

import android.net.Uri

fun command(title:String,id:String,hint:String="")=Item(title,"Action",id,hint)
val quick=listOf(command("Add a task","t"),command("New note","n"),command("Ask AI","ask"),command("Translate","tr"),command("Take a screenshot","shot"),command("Search files","Files"))
val commands=quick+listOf(command("New calendar event","event"),command("Weather forecast","Weather"),command("Image studio · compress or pick colour","photo"),
    command("Paste clipboard","clip"),command("Media volume","volume"),command("Add a search folder","folder"),command("Web shortcuts","Web shortcuts"),
    command("Toggle minimal mode","minimal"),command("Notes and tasks","Notebook"),command("Week ahead","Agenda"),
    command("Settings","Settings"),command("AI connections","Connections"),command("Keyboard shortcuts and aliases","Guide"),command("Refresh currency rates","rates"))
val tags=mapOf("t" to "t","n" to "n","ask" to "ai","tr" to "tr","shot" to "⇧ Ctrl S","Files" to "f","event" to "ev","clip" to "clip","Settings" to "Ctrl ,","Guide" to "F1")
fun Entry.asItem()=Item(text,if(task)"Task" else "Note",id,due)
fun MainActivity.results():List<Item>{
    val s=query.trim()
    val q=s.lowercase()
    val pins=favorites.mapNotNull{key->apps.find{it.id==key}}
    if(q.isEmpty())return pins+quick+apps.filterNot{it in pins}+commands.drop(quick.size)
    val key=q.substringBefore(" ")
    val rest=query.trimStart().substringAfter(" ","").trim()
    val results=mutableListOf<Item>()
    if(key in listOf("f","pv") && query.contains(" ")){
        return files.filter{it.name.contains(rest,true)}.take(150).ifEmpty{listOf(command(fileStatus,"Files"))}
    }
    if(query.contains(" ")) webLinks[key]?.let { url->
        return listOf(Item("Search "+Uri.parse(url).host+" for "+rest,"Web",url.replace("{q}",Uri.encode(rest))))
    }
    if(query.contains(" "))when(key){
        "t","n","ev","ai","tr"->return listOf(command(when(key){"t"->"Add task";"n"->"Save note";"ev"->"Create event";"ai"->"Ask AI";else->"Translate"},when(key){"ev"->"event";"ai"->"ask";else->key},rest))
        "wc","count"->return listOf(Item(countText(rest),"Copy",hint="Word & character count"))
        "clean"->return listOf(Item(cleaned(rest),"Copy",hint="Clean link"))
        "g","yt","maps","wiki"->{
            val base=when(key){"yt"->"www.youtube.com/results?search_query=";"maps"->"www.google.com/maps/search/?api=1&query=";"wiki"->"en.wikipedia.org/wiki/Special:Search?search=";else->"www.google.com/search?q="}
            return listOf(Item("Search "+base.substringBefore('/')+" for "+rest,"Web","https://"+base+Uri.encode(rest)))
        }
    }
    if(s.length<200){
        Expression(s).result()?.let{results+=Item(it,"Copy",hint="Calculation")}
        price(s,xml)?.let{results+=Item(it.first,"Copy",hint=it.second)}
        if(Regex("""(?i)[0-9.,]+\s*[a-z]{3}\s+(to |in )?[a-z]{3}""").matches(s) && results.isEmpty())results+=command("Rate unavailable · update ECB rates","rates")
    }
    if(q.startsWith("http://")||q.startsWith("https://")){
        results+=Item(cleaned(s),"Copy",hint=if(cleaned(s)==s)"Original link" else "Clean link")
        results+=Item("Open in browser","Web",s)
    }
    if(q.length<200){
        val extra=when(q){"compress","color","colour"->"photo";"aliases","help"->"Guide";"tasks","notes"->"Notebook";"calendar"->"Agenda";"weather"->"Weather";"apps"->"apps";else->null}
        if(extra=="apps")return apps
        val all=apps+commands+entries.map{it.asItem()}+events+files
        results+=all.mapNotNull{
            val rank=if(it.kind=="Action" && (it.id==extra || it.id.lowercase()==q || tags[it.id]==q)) 0 else score(q,it.name)
            if(rank==9)null else it to rank
        }.sortedBy{it.second}.take(100).map{it.first}
    }
    if(s.length<2000)results+=Item("Search the web","Web","https://www.google.com/search?q="+Uri.encode(s),s)
    results+=command("Ask AI","ask",s)
    results+=command("Save note","n",s)
    results+=Item(countText(s),"Copy",hint="Text statistics")
    return results
}
