package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class TagPreferencesTest {
    private data class Tag(val id:Long,val label:String)

    @Test fun blockRemovesFavoriteAndUnblockDoesNotRestore() {
        val next=changeBlockedTag(listOf("a","b"),emptyList(),"a"){it}
        assertEquals(listOf("b"),next.favorites)
        assertEquals(listOf("a"),next.blocked)
        assertEquals(listOf("b"),changeFavoriteTag(next.favorites,next.blocked,"a"){it})
        val unblocked=changeBlockedTag(next.favorites,next.blocked,"a"){it}
        assertEquals(listOf("b"),unblocked.favorites)
        assertTrue(unblocked.blocked.isEmpty())
        assertEquals(listOf("b","a"),changeFavoriteTag(unblocked.favorites,unblocked.blocked,"a"){it})
    }

    @Test fun oldBackupsAndSavedRowsUseBlockPriorityById() {
        val a=Tag(1,"original")
        val aChanged=Tag(1,"new label")
        val b=Tag(2,"unrelated")
        val c=Tag(3,"third")
        val favorites=listOf(b,a,c,aChanged)
        assertEquals(listOf(b,c),cleanFavoriteTags(favorites,listOf(aChanged)){it.id})
        val unblocked=changeBlockedTag(favorites,listOf(aChanged),a){it.id}
        assertTrue(unblocked.blocked.isEmpty())
        assertEquals(listOf(b,c),unblocked.favorites)
        assertEquals(listOf(b,c),changeFavoriteTag(favorites,listOf(aChanged),a){it.id})
    }

    @Test fun preserveUnrelatedOrderAndIdentity() {
        val favorites=listOf("c","a","b","a")
        assertEquals(listOf("c","a","b"),cleanFavoriteTags(favorites,emptyList()){it})
        assertEquals(listOf("c","b"),changeFavoriteTag(favorites,emptyList(),"a"){it})
        assertEquals(listOf("c","a","b","d"),changeFavoriteTag(favorites,emptyList(),"d"){it})
    }
}
