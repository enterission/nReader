package no.mangareader.app

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class ReaderTransformTest {
    @Test fun pinchKeepsFocalPointAndCanReturnToOne(){
        val center=Offset(120f,300f)
        val result=readerTransform(1f,Offset.Zero,2f,center,Offset.Zero,400f,800f,null)
        assertEquals(2f,result.scale,0.001f)
        assertEquals(80f,result.offset.x,0.001f)
        assertEquals(100f,result.offset.y,0.001f)
        val reset=readerTransform(result.scale,result.offset,.25f,center,Offset.Zero,400f,800f,null)
        assertEquals(1f,reset.scale,0.001f)
        assertEquals(Offset.Zero,reset.offset)
    }
    @Test fun panIsBoundedAndScaleCannotExceedFour(){
        val result=readerTransform(2f,Offset.Zero,9f,Offset(200f,400f),Offset(9000f,-9000f),400f,800f,null)
        assertEquals(4f,result.scale,0.001f)
        assertEquals(600f,result.offset.x,0.001f)
        assertEquals(-1200f,result.offset.y,0.001f)
    }
    @Test fun shortTopAlignedPageDoesNotDriftBelowViewport(){
        val result=readerTransform(1f,Offset.Zero,1.25f,Offset(200f,400f),Offset.Zero,400f,800f,2f)
        assertEquals(100f,result.offset.y,.001f)
    }
    @Test fun centeredShortPageStaysCenteredUntilItFillsViewport(){
        val result=readerTransform(1f,Offset.Zero,1.25f,Offset(200f,400f),Offset(0f,800f),400f,800f,2f,centered=true)
        assertEquals(0f,result.offset.y,.001f)
    }
    @Test fun centeredPortraitPagePansSymmetrically(){
        val top=readerTransform(1f,Offset.Zero,2f,Offset(200f,400f),Offset(0f,999f),400f,800f,.5f,centered=true)
        val bottom=readerTransform(1f,Offset.Zero,2f,Offset(200f,400f),Offset(0f,-999f),400f,800f,.5f,centered=true)
        assertEquals(400f,top.offset.y,.001f)
        assertEquals(-400f,bottom.offset.y,.001f)
    }
    @Test fun invalidScaleDoesNotChangeTransform(){
        val offset=Offset(15f,10f)
        assertEquals(ReaderTransform(2f,offset),readerTransform(2f,offset,Float.NaN,Offset.Zero,Offset.Zero,400f,800f,null))
    }
}
