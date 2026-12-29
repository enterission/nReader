package no.mangareader.app

import androidx.compose.ui.geometry.Offset

/** Pure transform calculation, independent of pointer dispatch and reading mode. */
internal data class ReaderTransform(val scale:Float,val offset:Offset)
internal fun readerTransform(old:Float,offset:Offset,factor:Float,centroid:Offset,pan:Offset,w:Float,h:Float,ratio:Float?,centered:Boolean=false):ReaderTransform{
    if(!factor.isFinite()||factor<=0f||w<=0f||h<=0f)return ReaderTransform(old,offset)
    val next=(old*factor).coerceIn(1f,4f)
    if(next==1f)return ReaderTransform(1f,Offset.Zero)
    val relative=centroid-Offset(w/2f,h/2f)
    val translated=relative-(relative-offset)*(next/old)+pan
    val fitWidth=if(ratio!=null)minOf(w,h*ratio) else w
    val fitHeight=if(ratio!=null)fitWidth/ratio else h
    val boundX=((fitWidth*next-w)/2f).coerceAtLeast(0f)
    if(centered){
        val boundY=((fitHeight*next-h)/2f).coerceAtLeast(0f)
        return ReaderTransform(next,Offset(translated.x.coerceIn(-boundX,boundX),translated.y.coerceIn(-boundY,boundY)))
    }
    val topOffset=h*(next-1f)/2f
    val lowerY=if(ratio!=null)(h-fitHeight*next+topOffset).coerceAtMost(topOffset) else -topOffset
    return ReaderTransform(next,Offset(translated.x.coerceIn(-boundX,boundX),translated.y.coerceIn(lowerY,topOffset)))
}
