package no.mangareader.app

internal enum class TapAction(val label:String) {
    AUTO("Follow reading direction"), PREVIOUS("Previous page"), NEXT("Next page"), CONTROLS("Toggle controls"), NONE("No action");
    companion object {
        fun parse(value:String?)=entries.firstOrNull{it.name==value}?:AUTO
    }
}

/** The center is always available to reveal controls; edges never intercept zoomed gestures. */
internal fun readerTapAction(fraction:Float,enabled:Boolean,zoomed:Boolean,rtl:Boolean,vertical:Boolean,left:TapAction,right:TapAction):TapAction {
    if(!enabled||zoomed||fraction in (1f/3f)..(2f/3f))return TapAction.CONTROLS
    val isLeft=fraction<1f/3f
    val chosen=if(isLeft)left else right
    return if(chosen!=TapAction.AUTO)chosen else if(isLeft==(rtl&&!vertical))TapAction.NEXT else TapAction.PREVIOUS
}
internal fun readerStep(page:Int,delta:Int,count:Int):Int = if(count<=0)0 else (page+delta).coerceIn(0,count-1)

/** Conservative near-white border detection, no mutation of the original bitmap.
 * Scan contiguous edge lines; refuse to trim a side with a very large blank area.
 * Keep a small padding, and skip transparent or colored pixels. */
internal data class MarginBounds(val left:Int,val top:Int,val right:Int,val bottom:Int)
internal fun whiteMarginBounds(width:Int,height:Int,readLine:(horizontal:Boolean,index:Int,line:IntArray)->Unit):MarginBounds {
    val full=MarginBounds(0,0,width,height)
    if(width<32||height<32||width.toLong()*height>12_000_000L)return full
    val rows=IntArray(width);val columns=IntArray(height)
    fun white(pixel:Int):Boolean=(pixel ushr 24)>=250&&((pixel ushr 16) and 255)>=245&&((pixel ushr 8) and 255)>=245&&(pixel and 255)>=245
    fun margin(horizontal:Boolean,reverse:Boolean):Int {
        val extent=if(horizontal)height else width
        val line=if(horizontal)rows else columns
        val cap=extent/5
        var count=0
        while(count<cap){
            readLine(horizontal,if(reverse)extent-1-count else count,line)
            if(!line.all(::white))break
            count++
        }
        return if(count==cap||count<4)0 else (count-maxOf(2,extent/100)).coerceAtLeast(0)
    }
    return MarginBounds(margin(false,false),margin(true,false),width-margin(false,true),height-margin(true,true))
}
