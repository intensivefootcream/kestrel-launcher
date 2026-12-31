package app.kestrel
import android.os.Looper
import android.view.KeyEvent
import java.util.concurrent.TimeUnit
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w440dp-h800dp-mdpi")
class RestartTest {
    @Test fun startTypeAndReturn(){
        val context=RuntimeEnvironment.getApplication()
        context.getSharedPreferences("palette",0).edit().putLong("skyAt",System.currentTimeMillis())
            .putLong("ratesAt",System.currentTimeMillis()).putString("motion","off").apply()
        val ctrl=Robolectric.buildActivity(MainActivity::class.java).setup()
        val a=ctrl.get()
        fun tick()=Shadows.shadowOf(Looper.getMainLooper()).idleFor(180,TimeUnit.MILLISECONDS)
        fun press(key:Int){
            a.window.decorView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,key))
            a.window.decorView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP,key))
            tick()
        }
        tick()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(1,a.selection)
        press(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals(0,a.selection)
        press(KeyEvent.KEYCODE_F1)
        assertEquals("Guide",a.page)
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals("",a.page)
        a.search("t Review draft")
        tick()
        press(KeyEvent.KEYCODE_ENTER)
        assertEquals("Review draft",a.entries.first().text)
        a.execute(command("","minimal"))
        a.pin("demo")
        a.put("theme","AMOLED")
        ctrl.pause().stop().destroy()
        val ctrl2=Robolectric.buildActivity(MainActivity::class.java).setup()
        val b=ctrl2.get()
        assertTrue(b.minimal)
        assertEquals("AMOLED",b.mode)
        assertEquals("demo",b.favorites.single())
        assertEquals("Review draft",b.entries.single().text)
        b.search("tr ")
        assertEquals("Translate",b.page)
        ctrl2.pause().stop().destroy()
    }
}
