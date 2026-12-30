package no.mangareader.app
import org.junit.Assert.*
import org.junit.Test

class PrivateCounterTest {
    private fun entry(id:String,n:Int)=CounterEntry(id,"Example","",10,emptySet(),emptySet(),n,0)
    @Test fun stableRankAndTotal(){
        val rows=listOf(entry("02",5),entry("01",5),entry("03",0),entry("04",9))
        assertEquals(listOf("04","01","02"),rankCounters(rows).map{it.id})
        assertEquals(19L,counterTotal(rows))
        assertEquals(0L,counterTotal(emptyList()))
    }
    @Test fun liveAndDemoNamespaces(){
        assertTrue(entry("net:123",1).live)
        assertFalse(entry("01",1).live)
    }
}
