package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class SessionCacheTest {
    @Test fun expiryAndAccessOrder(){
        var now=100L
        val cache=SessionCache<String,String>(2,100L){now}
        cache.put("a","first")
        cache.put("b","second")
        assertEquals("first",cache.get("a"))
        cache.put("c","third")
        assertNull(cache.get("b"))
        assertEquals("first",cache.get("a"))
        now=200L
        assertNull(cache.get("a"))
        assertNull(cache.get("c"))
        cache.put("fresh","data")
        assertEquals("data",cache.get("fresh"))
        cache.clear()
        assertNull(cache.get("fresh"))
    }

    @Test fun accountAndSessionIsolation(){
        val first=SessionCache<String,String>(3,100L){0L}
        val second=SessionCache<String,String>(3,100L){0L}
        first.put("same-query","first account")
        assertNull(second.get("same-query"))
        second.put("same-query","second account")
        assertEquals("first account",first.get("same-query"))
        assertEquals("second account",second.get("same-query"))
    }

    @Test fun realPageAspectIsFiniteAndBounded(){
        assertEquals(.5f,pageAspectRatio(600f,1200f)!!,.0001f)
        assertEquals(1.5f,pageAspectRatio(1200f,800f)!!,.0001f)
        assertNull(pageAspectRatio(0f,800f))
        assertNull(pageAspectRatio(Float.NaN,800f))
        assertNull(pageAspectRatio(100f,0f))
        assertNull(pageAspectRatio(100f,1000000f))
    }
}
