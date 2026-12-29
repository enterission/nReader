package no.mangareader.app

/** A read-mode change captures the current page under a new, immutable generation. */
internal data class ReaderViewport(val generation:Int,val vertical:Boolean,val anchor:Int){
    fun change(toVertical:Boolean,page:Int,pageCount:Int):ReaderViewport {
        require(pageCount>0)
        return if(toVertical==vertical)this else ReaderViewport(generation+1,toVertical,page.coerceIn(0,pageCount-1))
    }
}
internal fun readerAcceptedPage(activeGeneration:Int,observedGeneration:Int,page:Int?,pageCount:Int):Int? =
    page?.takeIf{activeGeneration==observedGeneration&&it in 0 until pageCount}
