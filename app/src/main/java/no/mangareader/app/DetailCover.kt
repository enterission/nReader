package no.mangareader.app

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import java.lang.ref.WeakReference
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.delay

/** Non-owning index of decoded list thumbnails. Coil owns the memory cache; visible images keep their own references. No disk writes. */
internal fun coverResolutionSufficient(cachedWidth:Int,cachedHeight:Int,neededWidth:Int,neededHeight:Int):Boolean =
    cachedWidth>=neededWidth&&cachedHeight>=neededHeight
internal class CoverPreviews {
    private data class Entry(val reference:WeakReference<Bitmap>,val requestedWidth:Int,val requestedHeight:Int){
        val bitmap:Bitmap? get()=reference.get()?.takeUnless{it.isRecycled}
    }
    private val entries=LinkedHashMap<String,Entry>(16,.75f,true)
    private val budget=12L*1024*1024
    private fun bytes(bitmap:Bitmap)=if(bitmap.isRecycled)0L else runCatching{bitmap.allocationByteCount.toLong()}.getOrDefault(bitmap.width.toLong()*bitmap.height*4)
    fun get(url:String?):Bitmap?=url?.let{entries[it]?.bitmap}
    fun getForSize(url:String?,width:Int,height:Int):Bitmap?{
        val entry=url?.let{entries[it]}?:return null
        val bitmap=entry.bitmap?:return null
        return bitmap.takeIf{coverResolutionSufficient(entry.requestedWidth,entry.requestedHeight,width,height)||coverResolutionSufficient(it.width,it.height,width,height)}
    }
    fun put(url:String,bitmap:Bitmap,requestedWidth:Int=bitmap.width,requestedHeight:Int=bitmap.height){
        if(bitmap.isRecycled||bytes(bitmap)>budget)return
        val old=entries[url]
        val previous=old?.bitmap
        if(old!=null&&previous!=null&&coverResolutionSufficient(old.requestedWidth,old.requestedHeight,requestedWidth,requestedHeight)&&bytes(previous)>=bytes(bitmap))return
        entries.entries.removeAll{it.value.bitmap==null}
        entries[url]=Entry(WeakReference(bitmap),requestedWidth,requestedHeight)
        while(entries.size>16||entries.values.sumOf{it.bitmap?.let(::bytes)?:0L}>budget){
            val iterator=entries.entries.iterator()
            if(iterator.hasNext()){iterator.next();iterator.remove()}else break
        }
    }
    fun clear()=entries.clear()
}
internal val LocalCoverPreviews=staticCompositionLocalOf{CoverPreviews()}

/** Keep the exact grid thumbnail visible until a successfully decoded first page is ready. */
@Composable internal fun DetailCover(g:Gallery,modifier:Modifier){
    val previews=LocalCoverPreviews.current
    val context=LocalContext.current
    val mediaActive=LocalMediaActive.current
    val thumb=g.thumbnailUrl
    val first=g.pageUrls.firstOrNull()
    var retry by remember(g.id){mutableIntStateOf(0)}
    var base by remember(g.id,thumb){mutableStateOf(previews.get(thumb))}
    var full by remember(g.id,first){mutableStateOf<Bitmap?>(null)}
    var thumbDone by remember(g.id,thumb,retry){mutableStateOf(thumb==null||thumb==first||base!=null)}
    var fullDone by remember(g.id,first,retry){mutableStateOf(first==null)}
    BoxWithConstraints(modifier.clip(RoundedCornerShape(3.dp)).background(PANEL),contentAlignment=Alignment.Center){
        val density=LocalDensity.current
        val width=with(density){maxWidth.roundToPx()}.coerceIn(1,1200)
        val height=with(density){maxHeight.roundToPx()}.coerceIn(1,1800)
        suspend fun load(url:String):Bitmap?{
            val result=context.imageLoader.execute(ImageRequest.Builder(context).data(url).size(width,height).build())
            return ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap?.takeUnless{it.isRecycled}
        }
        LaunchedEffect(g.id,thumb,first,retry,width,height,mediaActive,full!=null){
            if(full!=null){base=null;thumbDone=true;return@LaunchedEffect}
            if(!mediaActive)return@LaunchedEffect
            if(thumb!=null&&thumb!=first&&base==null){
                base=previews.get(thumb)?:load(thumb)
                base?.let{previews.put(thumb,it)}
            }
            thumbDone=true
        }
        LaunchedEffect(g.id,first,retry,width,height,mediaActive){
            if(!mediaActive)return@LaunchedEffect
            if(first!=null&&full==null){if(thumb!=first)delay(150);full=load(first);if(full!=null)base=null}
            fullDone=true
        }
        val image=full?:base
        if(image!=null)Image(image.asImageBitmap(),contentDescription="Cover",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
        else if(thumbDone&&fullDone)Column(horizontalAlignment=Alignment.CenterHorizontally){
            Text("Cover unavailable",color=MUTED,fontSize=12.sp)
            if(thumb!=null||first!=null)TextButton(onClick={retry++}){Text("Retry")}
        }
        else if(mediaActive)LoadingCover(Modifier.matchParentSize())
    }
}
