package app.kestrel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w1280dp-h840dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PaletteTest {
    @Test fun renderAndExercise(){
        val context=RuntimeEnvironment.getApplication()
        context.getSharedPreferences("palette",0).edit().putLong("skyAt",System.currentTimeMillis())
            .putLong("ratesAt",System.currentTimeMillis()).putString("motion","off").apply()
        val ctrl=Robolectric.buildActivity(MainActivity::class.java).setup()
        val a=ctrl.get()
        val v=a.window.decorView
        fun render(name:String,w:Int,h:Int){
            repeat(4){
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(60,TimeUnit.MILLISECONDS)
                v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY))
                v.layout(0,0,w,h)
            }
            val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(b)
            canvas.drawColor(0xff506465.toInt())
            v.draw(canvas)
            val dir=File("build/kestrel").apply{mkdirs()}
            File(dir,"$name.png").outputStream().use{assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        }
        a.apps=emptyList()
        a.mode="Light"
        a.now=java.time.LocalDateTime.of(2026,6,16,9,41)
        render("first-run",390,830)
        a.sky=Sky(17,16,12,"Partly cloudy","",emptyList(),"Open-Meteo")
        a.entries=listOf(Entry(true,"Send the project brief",due="2026-06-16"),Entry(true,"Pick up coffee beans"),Entry(false,"Ideas for Friday"))
        a.events=listOf(Item("Design review","Event",hint="10:30"),Item("Lunch with Alex","Event",hint="12:15"))
        render("day",1280,840)
        render("phone",390,840)
        a.mode="Dark"
        render("night",1280,840)
        a.mode="AMOLED"
        render("black",412,880)
        a.search("12 x 49,95")
        assertEquals("599.4",a.results().first().name)
        render("calculation",1120,680)
        a.home();a.search("ai ");assertEquals("Ask",a.page)
        a.back();a.search("t Buy bread");a.execute(a.results().first())
        assertEquals("Buy bread",a.entries.first().text)
        assertTrue(a.get("entries").contains("Buy bread"))
        a.go("Settings");render("settings",390,840)
        ctrl.pause().stop().destroy()
    }
}
