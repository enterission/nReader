package no.mangareader.app

import android.graphics.Bitmap
import coil.size.Size
import coil.transform.Transformation

/** Coil applies this on its transformation dispatcher to a software-decoded image.
 * The source download/disk cache is not modified; transformed memory entries are keyed separately. */
internal object WhiteMarginTransformation:Transformation {
    override val cacheKey="nReader-white-margins-v1"
    override suspend fun transform(input:Bitmap,size:Size):Bitmap {
        val bounds=whiteMarginBounds(input.width,input.height){horizontal,index,line->
            if(horizontal)input.getPixels(line,0,input.width,0,index,input.width,1)
            else input.getPixels(line,0,1,index,0,1,input.height)
        }
        if(bounds==MarginBounds(0,0,input.width,input.height))return input
        return Bitmap.createBitmap(input,bounds.left,bounds.top,bounds.right-bounds.left,bounds.bottom-bounds.top)
    }
}
