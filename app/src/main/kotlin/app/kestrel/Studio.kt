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

import android.content.*
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import java.io.File
import kotlin.math.*

fun MainActivity.decode(uri:Uri,limit:Int):Bitmap{
    return ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,uri)){ decoder,info,_->
        val ratio=max(info.size.width,info.size.height)/limit.toDouble()
        if(ratio>1)decoder.setTargetSize(max(1,(info.size.width/ratio).toInt()),max(1,(info.size.height/ratio).toInt()))
        decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
    }
}
fun MainActivity.loadImage(uri:Uri){
    lifecycleScope.launch{
        val b=withContext(Dispatchers.IO){runCatching{decode(uri,3200)}.getOrNull()}
        if(b==null)notice("Could not read this image") else {image=b;go("Studio")}
    }
}
@Composable fun MainActivity.FileView(i:Item){
    val u=i.uri?:return
    var bitmap by remember(u){mutableStateOf<Bitmap?>(null)}
    var text by remember(u){mutableStateOf("Loading…")}
    LaunchedEffect(u){
        delay(140)
        val output=withContext(Dispatchers.IO){runCatching{
            when{
                i.mime.startsWith("image/")->decode(u,1200)
                i.mime=="application/pdf"->contentResolver.openFileDescriptor(u,"r")!!.use{fd->
                    PdfRenderer(fd).use{pdf->pdf.openPage(0).use{page->
                        val scale=1200f/max(page.width,page.height)
                        Bitmap.createBitmap(max(1,(page.width*scale).toInt()),max(1,(page.height*scale).toInt()),Bitmap.Config.ARGB_8888).apply{
                            eraseColor(android.graphics.Color.WHITE);page.render(this,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }}
                }
                i.mime.startsWith("text/")||i.mime=="application/json"->contentResolver.openInputStream(u)!!.bufferedReader().use{
                    val buf=CharArray(6000);String(buf,0,max(0,it.read(buf)))
                }
                else->"Open this format in another app."
            }
        }.getOrNull()}
        if(output is Bitmap){bitmap=output;text=""}else text=output as? String?:"Preview unavailable"
    }
    Text(i.name,fontFamily=serif,fontSize=22.sp)
    Row(Modifier.horizontalScroll(rememberScrollState())){
        TextButton(onClick={launch(Intent(Intent.ACTION_VIEW).setDataAndType(u,i.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}){Text("Open")}
        TextButton(onClick={shareImage(u,i.mime)}){Text("Share")}
        if(i.mime.startsWith("image/"))TextButton(onClick={loadImage(u)}){Text("Edit image")}
    }
    if(text!="")Text(text)
    bitmap?.let{Image(it.asImageBitmap(),i.name,Modifier.fillMaxWidth().heightIn(max=560.dp))}
}
fun MainActivity.shareImage(uri:Uri,mime:String){
    launch(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),null))
}
fun MainActivity.export(b:Bitmap,share:Boolean,jpeg:Boolean){
    lifecycleScope.launch{
        val ext=if(jpeg)"jpg" else "png"
        val name="Kestrel-"+System.currentTimeMillis()+"."+ext
        val mime=if(jpeg)"image/jpeg" else "image/png"
        val result=withContext(Dispatchers.IO){runCatching{
            val uri=if(share){
                val folder=File(cacheDir,"exports").apply{mkdirs()}
                folder.listFiles()?.filter{System.currentTimeMillis()-it.lastModified()>86400000}?.forEach{it.delete()}
                FileProvider.getUriForFile(this@export,packageName+".share",File(folder,name))
            }else contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,ContentValues().apply{
                put("_display_name",name);put("mime_type",mime);put("relative_path","Pictures/Kestrel");put("is_pending",1)
            })!!
            try{
                contentResolver.openOutputStream(uri)!!.use{check(b.compress(if(jpeg)Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG,82,it))}
                if(!share)contentResolver.update(uri,ContentValues().apply{put("is_pending",0)},null,null)
                uri
            }catch(ex:Exception){contentResolver.delete(uri,null,null);throw ex}
        }}
        result.onSuccess{if(share)shareImage(it,mime)else notice("Saved to Pictures/Kestrel")}.onFailure{notice("Export failed")}
    }
}
@Composable fun MainActivity.Studio(){
    val b=image?:return
    var old by remember{mutableStateOf<Bitmap?>(null)}
    var tool by remember{mutableStateOf("Colour")}
    var jpeg by remember{mutableStateOf(false)}
    var hex by remember(b){mutableStateOf("")}
    var start by remember(b){mutableStateOf(Offset.Zero)}
    var end by remember(b){mutableStateOf(Offset.Zero)}
    Column(Modifier.fillMaxSize().padding(12.dp)){
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            listOf("Colour","Crop","Redact","Highlight").forEach{t->FilterChip(tool==t,{tool=t;start=Offset.Zero;end=start},{Text(t)})}
            TextButton(enabled=old!=null,onClick={image=old;old=null}){Text("Undo")}
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(colors.surfaceVariant,shape),contentAlignment=Alignment.Center){
            val scale=min(maxWidth.value/b.width,maxHeight.value/b.height)
            Box(Modifier.size((scale*b.width).dp,(scale*b.height).dp)
                .pointerInput(b,tool){detectTapGestures{
                    val pixel=b.getPixel((it.x*b.width/size.width).toInt().coerceIn(0,b.width-1),(it.y*b.height/size.height).toInt().coerceIn(0,b.height-1))
                    hex="#%06X".format(pixel and 0xffffff)
                }}.pointerInput(b,tool){detectDragGestures(onDragStart={start=it;end=it},onDragEnd={
                    if(tool!="Colour"){
                        val sx=b.width.toFloat()/size.width;val sy=b.height.toFloat()/size.height
                        val r=android.graphics.Rect((min(start.x,end.x)*sx).toInt().coerceIn(0,b.width),(min(start.y,end.y)*sy).toInt().coerceIn(0,b.height),
                            (max(start.x,end.x)*sx).toInt().coerceIn(0,b.width),(max(start.y,end.y)*sy).toInt().coerceIn(0,b.height))
                        if(r.width()>1 && r.height()>1){
                            old=b
                            image=if(tool=="Crop")Bitmap.createBitmap(b,r.left,r.top,r.width(),r.height()) else b.copy(Bitmap.Config.ARGB_8888,true).apply{
                                android.graphics.Canvas(this).drawRect(r,android.graphics.Paint().apply{color=if(tool=="Redact")android.graphics.Color.BLACK else 0x77FFF000})
                            }
                        }
                    };start=Offset.Zero;end=start
                }){change,_->change.consume();end=change.position}}){
                Image(b.asImageBitmap(),"Editable image",Modifier.fillMaxSize())
                if(start!=end&&tool!="Colour")Canvas(Modifier.fillMaxSize()){
                    drawRect(Color.Yellow,Offset(min(start.x,end.x),min(start.y,end.y)),Size(abs(start.x-end.x),abs(start.y-end.y)),style=androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                }
            }
        }
        Caption(if(tool=="Colour")"Tap a pixel to pick its colour" else "Drag a rectangle to apply "+tool.lowercase())
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
            if(hex!="")TextButton(onClick={copy(hex)}){Text("Copy "+hex)}
            FilterChip(jpeg,{jpeg=!jpeg},{Text(if(jpeg)"JPEG 82%" else "PNG")})
            Button(onClick={export(b,false,jpeg)}){Text("Save")}
            TextButton(onClick={export(b,true,jpeg)}){Text("Share")}
            TextButton(onClick={back()}){Text("Done   Ctrl Enter")}
        }
    }
}
