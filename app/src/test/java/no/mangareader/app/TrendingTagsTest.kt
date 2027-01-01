package no.mangareader.app

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test

class TrendingTagsTest {
    private fun row(id:String,vararg tags:Long)=TrendingSampleRow(id,tags)
    private fun tag(id:Long,type:String="tag")=ApiTag(id,type,"Tag $id",500)
    @Test fun prevalenceIsComparedWithAllTimeAndDuplicatesDoNotInflate(){
        val result=scoreTrending(
            listOf("a" to setOf(1,2),"b" to setOf(1,2),"a" to setOf(1,2),"c" to setOf(2,3)),
            listOf("d" to setOf(2),"e" to setOf(2),"f" to setOf(1,2)),emptySet()){it.toString()}
        assertEquals(3,result.sample)
        assertEquals(listOf(1),result.rows.map{it.tag})
        assertEquals(1.0/3,result.rows.single().increase,0.00001)
    }
    @Test fun cacheBoundedAndSharedAcrossPeriods()=runBlocking {
        var time=0L
        val calls=mutableListOf<Pair<Feed,Int>>()
        val batches=mutableListOf<List<Long>>()
        val repo=TrendingRepository({feed,_,page->
            calls.add(feed to page)
            TrendingSamplePage(if(feed==Feed.ALL_TIME)listOf(row("base$page",2))else listOf(row("hot$page",1,2,3)),2)
        },{ids->batches.add(ids);ids.map{tag(it,if(it==3L)"artist" else "tag")}}, {time})
        val first=repo.load(Feed.TODAY,"",emptySet(),emptySet())
        assertEquals(listOf(1L),first.rows.map{it.tag.id})
        assertEquals(4,calls.size);assertEquals(1,batches.size)
        assertEquals(setOf(1L,3L),batches.single().toSet())
        repo.load(Feed.TODAY,"",emptySet(),emptySet())
        assertEquals(4,calls.size);assertEquals(1,batches.size)
        repo.load(Feed.WEEKLY,"",emptySet(),emptySet())
        assertEquals(6,calls.size);assertEquals(1,batches.size)
        time+=TRENDING_TTL
        repo.load(Feed.TODAY,"",emptySet(),emptySet())
        assertEquals(10,calls.size);assertEquals(2,batches.size)
    }
    @Test fun hiddenAndBlockedRowsAreExcludedBeforeRankingAndLookup()=runBlocking {
        val lookedUp=mutableListOf<Long>()
        val repo=TrendingRepository({feed,_,_->
            TrendingSamplePage(if(feed==Feed.ALL_TIME)listOf(row("base",2))else
                listOf(row("hidden",9,1),row("blocked",8,1),row("visible1",7,2),row("visible2",7,2)),1)
        },{ids->lookedUp.addAll(ids);ids.map{tag(it)}})
        val result=repo.load(Feed.TODAY,"",setOf("hidden"),setOf(8L))
        assertEquals(2,result.sample)
        assertEquals(listOf(7L),lookedUp)
        assertEquals(listOf(7L),result.rows.map{it.tag.id})
    }
    @Test fun batchIsLimitedAndNoPerTitleRequestsAreMade()=runBlocking {
        val calls=mutableListOf<List<Long>>()
        val ids=(1L..150L).toList().toLongArray()
        val repo=TrendingRepository({feed,_,_->
            TrendingSamplePage(if(feed==Feed.ALL_TIME)listOf(row("base",999))else
                listOf(TrendingSampleRow("first",ids),TrendingSampleRow("second",ids)),1)
        },{batch->calls.add(batch);batch.map{tag(it)}})
        val result=repo.load(Feed.MONTHLY,"",emptySet(),emptySet())
        assertEquals(1,calls.size);assertEquals(100,calls.single().size)
        assertEquals(20,result.rows.size)
    }
    @Test fun failedLookupRetriesOnlyTheLookup()=runBlocking {
        var pageCalls=0;var batchCalls=0
        val repo=TrendingRepository({feed,_,_->
            pageCalls++;TrendingSamplePage(if(feed==Feed.ALL_TIME)listOf(row("base",2))else listOf(row("a",1),row("b",1)),1)
        },{ids->batchCalls++;if(batchCalls==1)throw ApiException("Rate limited");ids.map{tag(it)}})
        try{repo.load(Feed.TODAY,"",emptySet(),emptySet());fail("Expected lookup failure")}catch(_:ApiException){}
        assertEquals(2,pageCalls)
        assertEquals(listOf(1L),repo.load(Feed.TODAY,"",emptySet(),emptySet()).rows.map{it.tag.id})
        assertEquals(2,pageCalls);assertEquals(2,batchCalls)
    }
    @Test fun homeFirstPageCanBeReusedWithoutFetchingIt()=runBlocking {
        val calls=mutableListOf<Pair<Feed,Int>>()
        val cached=ApiPage(listOf(Gallery("home1","Example","",emptyList(),10,0,0,0,0,0,0,tagIds=setOf(1L)),
            Gallery("home2","Example","",emptyList(),10,0,0,0,0,0,0,tagIds=setOf(1L))),1)
        val repo=TrendingRepository({feed,_,page->calls.add(feed to page);TrendingSamplePage(listOf(row("base",2)),1)},
            {ids->ids.map{tag(it)}})
        val result=repo.load(Feed.TODAY,"",emptySet(),emptySet()){rank->if(rank==Feed.TODAY)cached else null}
        assertEquals(listOf(Feed.ALL_TIME to 1),calls)
        assertEquals(listOf(1L),result.rows.map{it.tag.id})
    }
    @Test fun canceledLoadDoesNotContinueToBaselineOrLookup()=runBlocking {
        var pageCalls=0;var batchCalls=0
        val repo=TrendingRepository({_,_,_->pageCalls++;throw CancellationException("left page")},{_->batchCalls++;emptyList()})
        try{repo.load(Feed.TODAY,"",emptySet(),emptySet());fail("Expected cancellation")}catch(_:CancellationException){}
        assertEquals(1,pageCalls)
        assertEquals(0,batchCalls)
    }
}
