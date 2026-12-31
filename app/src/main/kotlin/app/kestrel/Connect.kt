package app.kestrel

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.security.KeyStore
import java.time.*
import java.time.format.DateTimeFormatter
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt

val providers=linkedMapOf(
    "OpenAI" to Pair("api.openai.com/v1/chat/completions","gpt-4o-mini"),
    "Gemini" to Pair("generativelanguage.googleapis.com/v1beta/openai/chat/completions","gemini-2.5-flash"),
    "Claude" to Pair("api.anthropic.com/v1/messages","claude-sonnet-4-6"),
    "Mistral" to Pair("api.mistral.ai/v1/chat/completions","mistral-small-latest"),
    "DeepSeek" to Pair("api.deepseek.com/chat/completions","deepseek-chat")
)
fun secret(context:Context,name:String,input:String?=null):String {
    val pref=context.getSharedPreferences("keys",0)
    if(input==""){ pref.edit().remove(name).apply();return "" }
    val saved=pref.getString(name,null)
    if(input==null && saved==null) return ""
    val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    val key=store.getKey("kestrel",null) ?: KeyGenerator.getInstance("AES","AndroidKeyStore").run {
        init(KeyGenParameterSpec.Builder("kestrel",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
        generateKey()
    }
    val cipher=Cipher.getInstance("AES/GCM/NoPadding")
    if(input!=null){
        cipher.init(Cipher.ENCRYPT_MODE,key)
        val data=cipher.iv+cipher.doFinal(input.toByteArray())
        pref.edit().putString(name,Base64.encodeToString(data,Base64.NO_WRAP)).apply()
        return input
    }
    val bytes=Base64.decode(saved!!,Base64.NO_WRAP)
    cipher.init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,bytes,0,12))
    return String(cipher.doFinal(bytes,12,bytes.size-12))
}
fun fetch(path:String,body:JSONObject?=null,token:String="",claude:Boolean=false):String {
    val h=URL("https://"+path).openConnection() as HttpsURLConnection
    try {
        h.connectTimeout=9000; h.readTimeout=if(body==null) 12000 else 55000
        h.instanceFollowRedirects=false
        h.setRequestProperty("User-Agent","Kestrel/1.0 github.com/intensivefootcream/kestrel-launcher")
        if(body!=null) {
            h.doOutput=true
            h.setRequestProperty("Content-Type","application/json")
            if(claude) {
                h.setRequestProperty("x-api-key",token)
                h.setRequestProperty("anthropic-version","2023-06-01")
            } else h.setRequestProperty("Authorization","Bearer "+token)
            h.outputStream.use{it.write(body.toString().toByteArray())}
        }
        check(h.responseCode in 200..299){"HTTP "+h.responseCode}
        return h.inputStream.bufferedReader().use{it.readText()}
    } finally { h.disconnect() }
}
fun chat(provider:String,model:String,key:String,system:String,history:List<Pair<String,String>>):String {
    val claude=provider=="Claude"
    val messages=JSONArray()
    fun add(role:String,s:String){messages.put(JSONObject().put("role",role).put("content",s))}
    if(!claude && system.isNotBlank()) add("system",system)
    history.takeLast(21).forEach{add(it.first,it.second)}
    val req=JSONObject().put("model",model).put("messages",messages).put("max_tokens",1500)
    if(claude && system.isNotBlank()) req.put("system",system)
    val result=JSONObject(fetch(providers.getValue(provider).first,req,key,claude))
    return if(claude) result.getJSONArray("content").getJSONObject(0).getString("text")
        else result.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
}
data class Hour(val time:String,val temp:Int,val rain:Double)
data class Sky(val temp:Int,val feels:Int,val wind:Int,val words:String,val daylight:String,val hours:List<Hour>,val source:String)
fun weather(raw:String,yr:Boolean):Sky {
    val o=JSONObject(raw)
    if(yr){
        val ts=o.getJSONObject("properties").getJSONArray("timeseries")
        fun point(i:Int)=ts.getJSONObject(i).getJSONObject("data")
        val d=point(0).getJSONObject("instant").getJSONObject("details")
        val hours=(0..7).map{
            Hour(Instant.parse(ts.getJSONObject(it).getString("time")).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH")),
            point(it).getJSONObject("instant").getJSONObject("details").getDouble("air_temperature").roundToInt(),
            point(it).optJSONObject("next_1_hours")?.getJSONObject("details")?.optDouble("precipitation_amount",0.0)?:0.0)
        }
        val desc=point(0).optJSONObject("next_1_hours")?.getJSONObject("summary")?.getString("symbol_code")?.substringBefore('_')?:"Forecast"
        return Sky(hours.first().temp,-999,(d.getDouble("wind_speed")*3.6).roundToInt(),desc.replace("partlycloudy","partly cloudy").replaceFirstChar{it.uppercase()},"",hours,"MET Norway")
    }
    val now=o.getJSONObject("current")
    val hourly=o.getJSONObject("hourly")
    val day=o.getJSONObject("daily")
    val hours=(0..7).map{ Hour(hourly.getJSONArray("time").getString(it).takeLast(5).take(2),
        hourly.getJSONArray("temperature_2m").getDouble(it).roundToInt(),hourly.getJSONArray("precipitation").getDouble(it)) }
    val text=when(now.getInt("weather_code")){
        0->"Clear sky";1,2->"Partly cloudy";3->"Overcast";45,48->"Fog";in 71..77,85,86->"Snow";in 95..99->"Storms";else->"Rain"
    }
    return Sky(now.getDouble("temperature_2m").roundToInt(),now.getDouble("apparent_temperature").roundToInt(),
        now.getDouble("wind_speed_10m").roundToInt(),text,"Sunrise "+day.getJSONArray("sunrise").getString(0).takeLast(5)+"   ·   Sunset "+day.getJSONArray("sunset").getString(0).takeLast(5),hours,"Open-Meteo")
}
fun skyUrl(lat:Double,lon:Double,yr:Boolean) = if(yr)
    "api.met.no/weatherapi/locationforecast/2.0/compact?lat=$lat&lon=$lon"
    else "api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&hourly=temperature_2m,precipitation&forecast_hours=8&daily=sunrise,sunset&timezone=auto"

