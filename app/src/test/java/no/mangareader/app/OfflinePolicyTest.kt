package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class OfflinePolicyTest {
    @Test fun numericProviderIdsOnly(){
        assertEquals("709353",offlineId("net:709353"))
        listOf("01","net:0","net:01","net:-1","net:../1","net:1/2","net:1\\2","net:9223372036854775808","net:%2F1","file:///1").forEach{
            assertNull(offlineId(it))
        }
    }
    @Test fun stablePageFilenames(){
        assertEquals("page-00001.img",offlinePageName(0))
        assertEquals("page-10000.img",offlinePageName(9999))
        assertTrue(runCatching{offlinePageName(-1)}.isFailure)
        assertTrue(runCatching{offlinePageName(10000)}.isFailure)
    }
    @Test fun incompleteCleanupNamesDoNotMatchCompletedOrUnrelatedStorage(){
        assertTrue(isOfflinePartialName("123.resume"))
        assertTrue(isOfflinePartialName("123-12345678-1234-1234-1234-123456789abc.partial"))
        listOf("123","0.resume","01.resume","../123.resume","123.resume/manifest.json","image_cache","reader_live","123.partial","nReader-backup.json").forEach{assertFalse(it,isOfflinePartialName(it))}
    }
    @Test fun quotasAndFreeSpace(){
        assertEquals(OFFLINE_GALLERY_LIMIT,offlineBudget(0,0,OFFLINE_TOTAL_LIMIT))
        assertEquals(0L,offlineBudget(OFFLINE_GALLERY_LIMIT,0,OFFLINE_TOTAL_LIMIT))
        assertEquals(15L,offlineBudget(10,OFFLINE_TOTAL_LIMIT-25,OFFLINE_TOTAL_LIMIT))
        assertEquals(5L,offlineBudget(0,0,OFFLINE_FREE_RESERVE+5))
        assertEquals(0L,offlineBudget(0,0,OFFLINE_FREE_RESERVE-1))
    }
}
