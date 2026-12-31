package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class PerformancePolicyTest {
    @Test fun layoutReflowDoesNotRequestMoreUntilScrollingResumes(){
        val guard=GalleryPaginationGuard(2)
        assertFalse(guard.accept(GalleryPaginationSample(2,false,20,false)))
        assertFalse(guard.accept(GalleryPaginationSample(3,false,20,true)))
        assertFalse(guard.accept(GalleryPaginationSample(4,false,20,true)))
        assertTrue(guard.accept(GalleryPaginationSample(4,true,20,true)))
        assertFalse(guard.accept(GalleryPaginationSample(4,false,20,true)))
        assertTrue(guard.accept(GalleryPaginationSample(4,false,40,true)))
    }
    @Test fun changingColumnsDuringScrollWaitsForNextScroll(){
        val guard=GalleryPaginationGuard(2)
        assertFalse(guard.accept(GalleryPaginationSample(2,true,20,false)))
        assertFalse(guard.accept(GalleryPaginationSample(3,true,20,true)))
        assertFalse(guard.accept(GalleryPaginationSample(3,false,20,true)))
        assertTrue(guard.accept(GalleryPaginationSample(3,true,20,true)))
    }
    @Test fun paginatedFeedStillLoadsInitiallyAndAfterAppend(){
        val guard=GalleryPaginationGuard(2)
        assertTrue(guard.accept(GalleryPaginationSample(2,false,10,true)))
        assertFalse(guard.accept(GalleryPaginationSample(2,false,10,true)))
        assertFalse(guard.accept(GalleryPaginationSample(2,false,10,false)))
        assertTrue(guard.accept(GalleryPaginationSample(2,false,20,true)))
    }
    @Test fun pageIndexMatchesReferenceAndRecoversFromRestoredSnapshots(){
        val index=PagedRowIndex<String,String>{it}
        val first=listOf("a","b")
        val second=index.merge(first,listOf("b","c","c"))
        assertEquals(mergePagedRows(first,listOf("b","c","c")){it},second)
        assertSame(second,index.merge(second,listOf("a","c")))
        // Simulate cancellation of a prepared result, or returning to an earlier search.
        assertEquals(listOf("a","b","d"),index.merge(first,listOf("d","a")))
        val newQuery=listOf("x","y")
        assertEquals(listOf("x","y","a"),index.merge(newQuery,listOf("a")))
        index.clear()
        assertEquals(listOf("a","b","c"),index.merge(first,listOf("c")))
    }
    @Test fun privateCdnCacheIsShortLivedAndRejectsClockRollback(){
        val received=1_000_000L
        assertEquals(CDN_CACHE_TTL_MS,cdnCacheRemaining(received,received)!!)
        assertEquals(1L,cdnCacheRemaining(received,received+CDN_CACHE_TTL_MS-1)!!)
        assertNull(cdnCacheRemaining(received,received+CDN_CACHE_TTL_MS))
        assertNull(cdnCacheRemaining(received,received-1))
        assertNull(cdnCacheRemaining(0,received))
        val cdn=ApiCdn(listOf("http://rejected.example","https://allowed.example/base"),listOf("thumb.example"))
        assertTrue(cdn.usable)
        assertEquals("https://allowed.example/base/a.webp",cdn.url("a.webp",false))
        assertFalse(ApiCdn(listOf("https://x.local"),listOf("thumb.example")).usable)
    }
    @Test fun cacheResolutionNeedsBothDimensionsAndExplicitEvictionIsScoped(){
        assertFalse(coverResolutionSufficient(100,150,200,300))
        assertFalse(coverResolutionSufficient(400,100,200,300))
        assertTrue(coverResolutionSufficient(400,600,200,300))
        val cache=SessionCache<String,String>(3,1000L){0L}
        cache.put("old","first");cache.put("other","keep")
        cache.remove("old")
        assertNull(cache.get("old"));assertEquals("keep",cache.get("other"))
    }
    @Test fun originalEncodedRecordsArePreserved(){
        val a="""{"id":"net:1","title":"A, B \" C","unknown":true}"""
        val b="""{"id":"net:2","title":"雪","tag_ids":[1,2]}"""
        assertEquals("["+a+","+b+"]",joinEncodedRows(listOf(a,b)))
        assertEquals("[]",joinEncodedRows(emptyList()))
    }
    @Test fun progressDoesNotChangeTheLibrarySummary(){
        val initial=TransferState(token=2,progress=OfflineProgress("net:1",1,40),id="net:1")
        assertEquals(initial.summary(),initial.copy(progress=OfflineProgress("net:1",2,40)).summary())
        assertNotEquals(initial.summary(),initial.copy(progress=null,note="Completed",completion=1).summary())
    }
}
