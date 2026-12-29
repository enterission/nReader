package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class ReaderViewportTest {
    @Test fun handoffPreservesPageInBothDirections(){
        val swipe=ReaderViewport(0,false,0)
        val scroll=swipe.change(true,27,80)
        assertEquals(27,scroll.anchor)
        assertTrue(scroll.vertical)
        assertNull(readerAcceptedPage(scroll.generation,swipe.generation,0,80))
        assertEquals(27,readerAcceptedPage(scroll.generation,scroll.generation,27,80))
        val again=scroll.change(false,39,80)
        assertEquals(39,again.anchor)
        assertFalse(again.vertical)
        assertNull(readerAcceptedPage(again.generation,scroll.generation,0,80))
        assertEquals(39,readerAcceptedPage(again.generation,again.generation,39,80))
    }
    @Test fun rapidModeSwitchesAndBoundaries(){
        val initial=ReaderViewport(0,false,1)
        val second=initial.change(true,999,40)
        val third=second.change(false,39,40)
        assertEquals(39,second.anchor)
        assertEquals(39,third.anchor)
        assertNull(readerAcceptedPage(third.generation,initial.generation,0,40))
        assertNull(readerAcceptedPage(third.generation,second.generation,0,40))
        assertNull(readerAcceptedPage(third.generation,third.generation,-1,40))
        assertNull(readerAcceptedPage(third.generation,third.generation,40,40))
        assertEquals(third,third.change(false,0,40))
    }
    @Test fun mergePagesRetainsOrderAndIdentity(){
        val original=listOf("a","b")
        assertSame(original,mergePagedRows(original,listOf("b","a")){it})
        assertEquals(listOf("a","b","c","d"),mergePagedRows(original,listOf("b","c","c","d")){it})
    }
}
