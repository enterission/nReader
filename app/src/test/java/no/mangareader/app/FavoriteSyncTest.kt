package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class FavoriteSyncTest {
    @Test fun initialMergeNeverRemoves(){
        val p=planFavoriteSync(setOf("a","b"),setOf("b","c"),null)
        assertEquals(setOf("a"),p.upload)
        assertEquals(setOf("c"),p.download)
        assertTrue(p.deleteRemote.isEmpty())
        assertTrue(p.checkRemoteRemoval.isEmpty())
    }
    @Test fun changesInBothLibraries(){
        val p=planFavoriteSync(setOf("old","newLocal"),setOf("removedLocal","newRemote"),setOf("old","removedLocal"))
        assertEquals(setOf("newLocal"),p.upload)
        assertEquals(setOf("newRemote"),p.download)
        assertEquals(setOf("removedLocal"),p.deleteRemote)
        assertEquals(setOf("old"),p.checkRemoteRemoval)
    }
    @Test fun identicalLibrariesDoNotWrite(){
        val ids=setOf("x","y")
        val p=planFavoriteSync(ids,ids,ids)
        assertEquals(FavoriteSyncPlan(emptySet(),emptySet(),emptySet(),emptySet()),p)
    }
    @Test fun onlyBoundedNumericGalleryIds(){
        assertEquals("123",syncGalleryId("net:123"))
        listOf("net:0","net:01","net:1/other","123","net:9999999999999999999","net:1?x=2").forEach{assertNull(syncGalleryId(it))}
    }
}
