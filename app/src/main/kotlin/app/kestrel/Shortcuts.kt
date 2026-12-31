package app.kestrel

import android.net.Uri
import android.webkit.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

@Composable fun MainActivity.WebShortcuts(){
    var key by remember{mutableStateOf("")}
    var template by remember{mutableStateOf("")}
    fun save(items:Map<String,String>){webLinks=items;put("links",JSONObject(items).toString())}
    Heading("Add a site")
    Caption("Use a short keyword, then type a space and your query. Kestrel replaces {q} in the address when you press Enter.")
    Field(key,"Keyword, e.g. gh"){key=it.lowercase().trim()}
    Field(template,"https://github.com/search?q={q}"){template=it.trim()}
    Button(onClick={
        val u=Uri.parse(template)
        if(!key.matches(Regex("[a-z][a-z0-9]{1,14}")) || key in listOf("ai","ev","tr","pv","wc","count","clean","yt","maps","wiki"))notice("Use a unique keyword of 2–15 letters or digits")
        else if(u.scheme!="https" || u.host.isNullOrBlank() || u.userInfo!=null || "{q}" in u.authority.orEmpty() || "{q}" !in template) notice("Use an HTTPS address with {q} after the host")
        else{save(webLinks+(key to template));key="";template=""}
    }){Text("Save shortcut")}
    webLinks.forEach{(k,v)->
        Action(k,v){key=k;template=v}
        TextButton(onClick={save(webLinks-k)}){Text("Remove "+k)}
    }
}
@Composable fun MainActivity.WebTranslation(){
    val language=get("language","Danish").lowercase()
    val lang=mapOf("danish" to "da","turkish" to "tr","english" to "en","german" to "de","italian" to "it","spanish" to "es","french" to "fr","dutch" to "nl","swedish" to "sv")[language]?:language.takeIf{it.matches(Regex("[a-z]{2}"))}?:"en"
    val addr="https://translate.google.com/?sl=auto&tl="+lang+"&text="+Uri.encode(webText)+"&op=translate"
    var error by remember { mutableStateOf(false) }
    if(error){Caption("Google Translate couldn’t load. Check your connection or use a connected model.");return}
    AndroidView(factory={context->
        WebView(context).apply{
            settings.apply{
                javaScriptEnabled=true
                allowContentAccess=false
                allowFileAccess=false
                domStorageEnabled=true
                mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
            webViewClient=object:WebViewClient(){
                override fun shouldOverrideUrlLoading(view:WebView,r:WebResourceRequest)=
                    r.url.scheme!="https" || r.url.host !in setOf("translate.google.com","consent.google.com")
                override fun onReceivedError(view:WebView,r:WebResourceRequest,e:WebResourceError){if(r.isForMainFrame)error=true}
            }
            loadUrl(addr)
        }
    },modifier=Modifier.fillMaxSize(),onRelease={it.stopLoading();it.destroy()})
}
