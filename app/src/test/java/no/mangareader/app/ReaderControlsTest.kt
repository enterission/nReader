package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class ReaderControlsTest {
    @Test fun tapZonesRespectModeAndConfiguration(){
        fun action(x:Float,rtl:Boolean=false,vertical:Boolean=false,enabled:Boolean=true,zoom:Boolean=false,left:TapAction=TapAction.AUTO,right:TapAction=TapAction.AUTO)=
            readerTapAction(x,enabled,zoom,rtl,vertical,left,right)
        assertEquals(TapAction.PREVIOUS,action(.1f))
        assertEquals(TapAction.NEXT,action(.9f))
        assertEquals(TapAction.NEXT,action(.1f,rtl=true))
        assertEquals(TapAction.PREVIOUS,action(.9f,rtl=true))
        assertEquals(TapAction.PREVIOUS,action(.1f,rtl=true,vertical=true))
        assertEquals(TapAction.CONTROLS,action(.5f,rtl=true))
        assertEquals(TapAction.CONTROLS,action(.1f,enabled=false))
        assertEquals(TapAction.CONTROLS,action(.9f,zoom=true))
        assertEquals(TapAction.NONE,action(.1f,left=TapAction.NONE))
        assertEquals(TapAction.NEXT,action(.1f,left=TapAction.NEXT))
        assertEquals(TapAction.AUTO,TapAction.parse("bad"))
        assertEquals(0,readerStep(0,-1,8));assertEquals(7,readerStep(7,1,8))
    }
    @Test fun trimsOnlyContiguousWhiteEdgesWithPadding(){
        val white=0xffffffff.toInt();val black=0xff000000.toInt()
        fun bounds(pixel:(Int,Int)->Int)=whiteMarginBounds(100,100){horizontal,i,line->
            for(j in line.indices)line[j]=if(horizontal)pixel(j,i)else pixel(i,j)
        }
        assertEquals(MarginBounds(8,6,92,94),bounds{x,y->if(x<10||x>=90||y<8||y>=92)white else black})
        assertEquals(MarginBounds(0,0,100,100),bounds{_,_->white})
        assertEquals(MarginBounds(0,0,100,100),bounds{_,_->black})
        assertEquals(MarginBounds(0,0,100,100),bounds{_,_->0x00ffffff})
        assertEquals(MarginBounds(0,0,100,100),bounds{_,_->0xfffff000.toInt()})
        assertEquals(MarginBounds(0,0,100,100),bounds{x,y->if(x<10&&y!=50)white else black})
    }
}
