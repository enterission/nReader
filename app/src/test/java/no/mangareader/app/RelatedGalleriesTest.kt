package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class RelatedGalleriesTest {
    private fun row(id:String,tags:Set<Long> = setOf(1L))=Gallery(id,id,"",emptyList(),20,0,0,0,0,0,0,live=true,tagIds=tags)
    @Test fun excludesCurrentDuplicatesUnknownAndBlockedPreservingOrder(){
        val items=listOf(row("self"),row("a"),row("unknown",emptySet()),row("bad",setOf(99L)),row("a"),row("b"))+
            (1..8).map{row("r$it")}
        assertEquals(listOf("a","b","r1","r2","r3","r4"),eligibleRelated(items,"self",setOf(99L)).map{it.id})
    }
    @Test fun unknownTagsAllowedOnlyWithoutBlockRules(){
        val rows=listOf(row("unknown",emptySet()))
        assertEquals(1,eligibleRelated(rows,"self",emptySet()).size)
        assertTrue(eligibleRelated(rows,"self",setOf(99L)).isEmpty())
    }
    @Test fun keepsSameRecommendationsAcrossAllColumnCounts(){
        assertEquals(5 to 2,relatedLayout(5,2))
        assertEquals(6 to 2,relatedLayout(6,2))
        assertEquals(6 to 3,relatedLayout(6,3))
        assertEquals(5 to 3,relatedLayout(5,3))
        assertEquals(6 to 4,relatedLayout(6,4))
        assertEquals(3 to 3,relatedLayout(3,3))
        assertEquals(1 to 2,relatedLayout(1,2))
        assertEquals(0 to 2,relatedLayout(0,2))
        assertEquals(6 to 1,relatedLayout(6,1))
        assertEquals(2 to 4,relatedLayout(2,4))
        assertEquals(listOf(2,3,4,1),(1..4).map(::nextGalleryColumns))
    }
}
