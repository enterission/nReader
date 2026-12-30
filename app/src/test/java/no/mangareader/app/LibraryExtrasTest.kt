package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class LibraryExtrasTest {
    private fun g(id:String,tags:Set<Long> = setOf(7L),live:Boolean=true)=
        Gallery(id,id,"",listOf("fantasy"),10,0,0,0,0,0,0,live=live,tagIds=tags)
    @Test fun hiddenAndBlockedRulesHavePriority(){
        assertFalse(galleryAllowed(g("net:1"),setOf("net:1")))
        assertFalse(galleryAllowed(g("net:1"),emptySet(),setOf(7L)))
        assertFalse(galleryAllowed(g("net:1",emptySet()),emptySet(),setOf(7L)))
        assertTrue(galleryAllowed(g("net:1",emptySet()),emptySet()))
        assertFalse(galleryAllowed(g("01",live=false),emptySet(),blockedNames=setOf("Fantasy")))
        assertTrue(galleryAllowed(g("net:1"),emptySet(),setOf(8L)))
    }
    @Test fun readingSummaryUsesRetainedEntriesWithoutDuplicates(){
        assertEquals(2 to 1,readingSummary(listOf(g("net:1"),g("net:1"),g("net:2"),g("net:3")),mapOf("net:1" to 9,"net:2" to 0)))
    }
    @Test fun hiddenRecommendationIsExcludedBeforeLayout(){
        assertEquals(listOf("net:2"),eligibleRelated(listOf(g("net:1"),g("net:2"),g("net:3")),"net:3",emptySet(),setOf("net:1")).map{it.id})
    }
    @Test fun idsCannotBePaths(){
        assertTrue(extrasValidId("net:123"))
        assertTrue(extrasValidId("01"))
        assertFalse(extrasValidId("../test"))
        assertFalse(extrasValidId("net:0"))
    }
}
