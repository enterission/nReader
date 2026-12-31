package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class CollectionsTest {
    private val row=CollectionGallery("net:12","Example","galleries/12/thumb.jpg",10,setOf(3L),setOf("fantasy"),0,"english")
    @Test fun membershipIsIndependentAndIdempotent(){
        val initial=listOf(MangaCollection("a","A",true),MangaCollection("b","B",true),MangaCollection("demo","Demo",false))
        val both=applyMembership(initial,row,setOf("a","b","demo"))
        assertEquals(listOf(1,1,0),both.map{it.entries.size})
        assertEquals(both,applyMembership(both,row,setOf("a","b","demo")))
        val one=applyMembership(both,row,setOf("b"))
        assertEquals(listOf(0,1,0),one.map{it.entries.size})
        assertEquals(row,one[1].entries.single())
        assertTrue(initial.all{it.entries.isEmpty()})
    }
    @Test fun validateNamesAndIdentities(){
        assertTrue(validCollectionName("Reading list"))
        assertFalse(validCollectionName(" "))
        assertFalse(validCollectionName("a\n"))
        assertFalse(validCollectionName("x".repeat(81)))
        assertTrue(validCollectionGalleryId("net:12",true))
        assertFalse(validCollectionGalleryId("net:abc",true))
        assertFalse(validCollectionGalleryId("net:0",true))
        assertFalse(validCollectionGalleryId("net:12",false))
        assertTrue(validCollectionGalleryId("demo-1",false))
    }
    @Test fun matchingCreatorAndHomeLanguage(){
        val artist=ApiTag(3,"artist","Example creator",12)
        val blocked=ApiTag(8,"tag","Example blocked",2)
        val p=personalProfile(setOf(artist.name),setOf(artist.id),emptyList(),emptyList(),emptySet(),emptySet(),setOf(blocked.id))
        assertTrue(personalExplanation(row.gallery(null),listOf(artist),p).contains("Example creator (artist)"))
        assertFalse(personalExplanation(row.copy(tagIds=emptySet()).gallery(null),listOf(artist),p).contains("Example creator"))
        assertEquals("language:english -tag:\"Example blocked\"",homeCatalogQuery(setOf("english"),listOf(blocked)))
        assertEquals("-tag:\"Example blocked\"",homeCatalogQuery(emptySet(),listOf(blocked)))
    }
    @Test fun largeTagSetsAreNeverTrustedAsPartialMetadata(){
        val all=(1L..MAX_SAVED_TAG_IDS.toLong()).toSet()
        val full=collectionSnapshot(row.copy(tagIds=all).gallery(null))
        assertEquals(all,full.tagIds)
        val oversized=collectionSnapshot(row.copy(tagIds=all+999999L).gallery(null))
        assertTrue(oversized.tagIds.isEmpty())
        assertFalse(galleryIdentityAllowed(oversized.id,true,oversized.tagIds,emptySet(),setOf(999999L)))
    }
}
