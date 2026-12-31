package app.kestrel

import java.math.BigDecimal
import java.math.MathContext
import java.net.URLDecoder
import kotlin.math.pow

/** Bounded expression parser. No script evaluation or network calls. */
class Expression(input: String) {
    private val source = input.lowercase().replace(" ","").replace(',','.').replace('×','*')
        .replace('x','*').replace('÷','/').replace('−','-')
    private var cursor = 0
    private fun take(c:Char) = (source.getOrNull(cursor)==c).also { if(it) cursor++ }
    private fun primary():Double {
        if(take('-')) return -primary()
        if(take('+')) return primary()
        var x = if(take('(')) sum().also{require(take(')'))} else {
            val start=cursor
            while(source.getOrNull(cursor)?.let{it.isDigit()||it=='.'}==true) cursor++
            source.substring(start,cursor).toDouble()
        }
        if(take('%')) x/=100
        return if(take('^')) x.pow(primary()) else x
    }
    private fun product():Double {
        var x=primary()
        while(true) when {
            take('*')->x*=primary()
            take('/')->x/=primary()
            else->return x
        }
    }
    private fun sum():Double {
        var x=product()
        while(true) when {
            take('+')->x+=product()
            take('-')->x-=product()
            else->return x
        }
    }
    fun result():String? = runCatching {
        require(source.length in 2..180 && source.any {it in "+-*/^%"})
        val n=sum()
        require(cursor==source.length && n.isFinite())
        BigDecimal.valueOf(n).round(MathContext(12)).stripTrailingZeros().toPlainString()
    }.getOrNull()
}
fun cleaned(s:String):String {
    if(!s.startsWith("https://",true)&&!s.startsWith("http://",true)) return s
    val url=s.substringBefore('#')
    if('?' !in url) return s
    val keep=url.substringAfter('?').split('&').filter {
        val key=runCatching{URLDecoder.decode(it.substringBefore('='),"UTF-8")}.getOrDefault(it).lowercase()
        !key.startsWith("utm_") && key !in listOf("fbclid","gclid","msclkid","mc_eid","mc_cid","igshid","dclid","gbraid","wbraid")
    }
    return url.substringBefore('?')+(if(keep.isEmpty()) "" else "?"+keep.joinToString("&"))+s.removePrefix(url)
}
fun countText(s:String) = Regex("""\S+""").findAll(s).count().toString()+" words  ·  "+s.codePointCount(0,s.length)+" characters"
fun price(s:String,xml:String):Pair<String,String>? {
    val m=Regex("""(?i)([+-]?\d+(?:[.,]\d+)?)\s*([a-z]{3})\s+(?:to\s+|in\s+)?([a-z]{3})""").matchEntire(s)?:return null
    val (_,amount,a,b)=m.groupValues
    fun rate(code:String)=if(code.uppercase()=="EUR") 1.0 else Regex("""currency=['"]${code.uppercase()}['"]\s+rate=['"]([\d.]+)""").find(xml)?.groupValues?.get(1)?.toDoubleOrNull()
    val from=rate(a)?:return null
    val to=rate(b)?:return null
    val date=Regex("""time=['"]([0-9-]+)""").find(xml)?.groupValues?.get(1)?:""
    return "%.2f %s".format(java.util.Locale.US,amount.replace(',','.').toDouble()*to/from,b.uppercase()) to "ECB  ·  $date"
}
fun score(q:String,s:String):Int {
    val k=s.lowercase()
    return when {
        q==k -> 0
        k.startsWith(q) -> 1
        k.contains(" $q") -> 2
        k.contains(q) -> 3
        q.length>=2 && k.split(' ').mapNotNull{it.firstOrNull()}.joinToString("").startsWith(q) -> 4
        else -> 9
    }
}
