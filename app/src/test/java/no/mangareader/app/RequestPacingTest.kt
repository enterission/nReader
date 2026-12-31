package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class RequestPacingTest {
    @Test fun budgetDoesNotExceedRollingWindow(){
        val w=RequestWindow(2)
        assertEquals(0L,w.reserve(0))
        assertEquals(0L,w.reserve(1000))
        assertEquals(59_000L,w.reserve(1000))
        assertEquals(0L,w.reserve(60_000))
        assertEquals(0L,w.reserve(61_000))
        assertTrue(w.reserve(61_001)>0)
    }
    @Test fun retryAfterIsNeverShortened(){
        assertEquals(7_201_000L,retryDeadline("7200",1000,0))
        assertEquals(61_000L,retryDeadline(null,1000,0))
        assertEquals(31_000L,retryDeadline("0",1000,0))
        assertEquals(121_000L,retryDeadline("Thu, 1 Jan 1970 00:02:00 GMT",1000,0))
        assertTrue(retryDeadline("9999999999999999999999",1000,0)>0)
    }
}
