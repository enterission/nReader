package no.mangareader.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal fun nextGalleryColumns(columns:Int)=columns.coerceIn(1,4)%4+1

@Composable internal fun GalleryCycleButton(boxed:Boolean=false,beforeChange:()->Unit={}){
    val settings=LocalReaderSettings.current
    val columns=settings.columns
    IconButton(onClick={beforeChange();settings.columns=nextGalleryColumns(columns);settings.save()},modifier=Modifier.size(44.dp)
        .semantics{contentDescription="Gallery layout: $columns ${if(columns==1)"column" else "columns"}. Tap to change"}){
        val shape=RoundedCornerShape(8.dp)
        Box(if(boxed)Modifier.size(34.dp,30.dp).clip(shape).background(SOFT_ROSE_BG).border(1.dp,SOFT_ROSE_BORDER,shape) else Modifier,contentAlignment=Alignment.Center){
        Canvas(Modifier.size(24.dp,18.dp)){
            val gap=2.dp.toPx()
            val width=(size.width-gap*(columns-1))/columns
            repeat(columns){i->drawRoundRect(if(boxed)SOFT_ROSE_INK else ACCENT,topLeft=Offset(i*(width+gap),0f),size=Size(width,size.height),cornerRadius=CornerRadius(1.5.dp.toPx()))}
        }
        }
    }
}


// Distinguish a layout reflow from actual user scrolling, without changing the visible scroll anchor.
internal data class GalleryPaginationSample(val columns:Int,val scrolling:Boolean,val count:Int,val near:Boolean)
internal class GalleryPaginationGuard(initialColumns:Int){
    private var columns=initialColumns
    private var blocked=false
    private var waitingForIdle=false
    private var lastRequestCount=-1
    private var wasNear=false
    fun accept(sample:GalleryPaginationSample):Boolean{
        if(sample.columns!=columns){
            columns=sample.columns;blocked=true;waitingForIdle=sample.scrolling;wasNear=false
            return false
        }
        if(blocked){
            if(waitingForIdle){if(!sample.scrolling)waitingForIdle=false;return false}
            if(!sample.scrolling)return false
            blocked=false
        }
        val request=sample.near&&(!wasNear||sample.count!=lastRequestCount)
        wasNear=sample.near
        if(request)lastRequestCount=sample.count
        return request
    }
}
