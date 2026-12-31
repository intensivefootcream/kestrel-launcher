package app.kestrel

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow

class Capture:Service() {
    companion object { val frames=MutableStateFlow<Bitmap?>(null) }
    private var reader:ImageReader?=null
    private var projection:MediaProjection?=null
    private var screen:VirtualDisplay?=null
    private val handler=Handler(Looper.getMainLooper())
    private var ended=false
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        val channel="screen"
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(channel,"Capture",NotificationManager.IMPORTANCE_LOW))
        startForeground(23,Notification.Builder(this,channel).setSmallIcon(R.drawable.wing).setContentTitle("Capturing one image").build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        runCatching{
            val data=intent!!.getParcelableExtra<Intent>("data")!!
            val p=getSystemService(MediaProjectionManager::class.java).getMediaProjection(Activity.RESULT_OK,data)!!
            projection=p
            p.registerCallback(object:MediaProjection.Callback(){override fun onStop(){end(null)}},handler)
            val manager=getSystemService(WindowManager::class.java)
            val bounds=if(Build.VERSION.SDK_INT>=30)manager.maximumWindowMetrics.bounds else {
                val point=Point(); manager.defaultDisplay.getRealSize(point);Rect(0,0,point.x,point.y)
            }
            handler.postDelayed({
                if(ended)return@postDelayed
                runCatching{
                    val w=bounds.width();val h=bounds.height()
                    val r=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2)
                    reader=r
                    r.setOnImageAvailableListener({
                        if(!ended)runCatching{
                            it.acquireLatestImage()?.use{img->
                                val plane=img.planes[0]
                                val b=Bitmap.createBitmap(plane.rowStride/plane.pixelStride,h,Bitmap.Config.ARGB_8888)
                                b.copyPixelsFromBuffer(plane.buffer)
                                Bitmap.createBitmap(b,0,0,w,h)
                            }?.let{frame->end(frame)}
                        }.onFailure{end(null)}
                    },handler)
                    screen=p.createVirtualDisplay("Kestrel",w,h,resources.displayMetrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,r.surface,null,handler)
                }.onFailure{end(null)}
            },500)
            handler.postDelayed({end(null)},4800)
        }.onFailure{end(null)}
        return START_NOT_STICKY
    }
    fun end(frame:Bitmap?){
        if(ended)return
        ended=true
        handler.removeCallbacksAndMessages(null)
        screen?.release();reader?.close();projection?.stop()
        frames.value=frame?:Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    override fun onDestroy(){end(null);super.onDestroy()}
}
