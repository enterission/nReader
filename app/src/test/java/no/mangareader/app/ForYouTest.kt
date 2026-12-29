package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class ForYouTest {
    private fun row(id:String,tags:List<String> = emptyList(),ids:Set<Long> = emptySet(),lang:String = "",live:Boolean=false)=
        Gallery(id,"Title $id","",tags,10,0,0,0,0,0,0,live=live,tagIds=ids,language=lang)

    @Test fun rankAndExclude() {
        val saved=row("saved",listOf("fantasy"))
        val recent=row("recent",listOf("space"),lang="english")
        val profile=personalProfile(setOf("Fantasy"),emptySet(),listOf(saved),listOf(recent),setOf("english"),setOf("blocked"),emptySet())
        val rows=listOf(row("ordinary"),row("match",listOf("fantasy"),lang="english"),saved,
            row("finished",listOf("fantasy"),lang="english"),row("hidden",listOf("BLOCKED")),row("language",lang="english"))
        val ranked=rankPersonal(rows.map{PersonalCandidate(it)},profile,mapOf("finished" to 9))
        assertEquals(listOf("match","language","ordinary"),ranked.map{it.id})
    }

    @Test fun blockUnclassifiedAndConflictingDuplicate() {
        val profile=personalProfile(emptySet(),setOf(2L),emptyList(),emptyList(),emptySet(),emptySet(),setOf(9L))
        val rows=listOf(PersonalCandidate(row("unknown",live=true),99),
            PersonalCandidate(row("duplicate",ids=setOf(2L),live=true),12),
            PersonalCandidate(row("duplicate",ids=setOf(9L),live=true),0),
            PersonalCandidate(row("allowed",ids=setOf(2L),live=true),0),
            PersonalCandidate(row("allowed",ids=setOf(2L),live=true),10))
        assertEquals(listOf("allowed"),rankPersonal(rows,profile,emptyMap()).map{it.id})
    }

    @Test fun capAndEmpty() {
        val profile=personalProfile(emptySet(),emptySet(),emptyList(),emptyList(),emptySet(),emptySet(),emptySet())
        assertEquals(60,rankPersonal((1..100).map{PersonalCandidate(row(it.toString()))},profile,emptyMap()).size)
        assertTrue(rankPersonal(emptyList(),profile,emptyMap()).isEmpty())
    }
}
