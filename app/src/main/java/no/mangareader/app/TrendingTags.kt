package no.mangareader.app

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A bounded, metadata-only sample. No covers, reading records or full galleries are retained. */
internal const val TRENDING_TTL = 30 * 60 * 1000L
internal const val TRENDING_PAGES = 2
internal const val TRENDING_PAGE_ROWS = 40
internal const val TRENDING_TAGS_PER_ROW = 256
internal const val TRENDING_BATCH = 100
internal const val TRENDING_LIMIT = 20
internal val trendingFeeds = listOf(Feed.TODAY, Feed.WEEKLY, Feed.MONTHLY)

internal data class TrendingSampleRow(val id:String,val ids:LongArray)
internal data class TrendingSamplePage(val rows:List<TrendingSampleRow>,val numPages:Int)
internal data class TrendingScore<T>(val tag:T,val current:Int,val sample:Int,val baseline:Int,val baselineSample:Int){
    val increase:Double get()=current.toDouble()/sample-baseline.toDouble()/baselineSample
}
internal data class TrendingResult<T>(val rows:List<TrendingScore<T>>,val sample:Int,val baselineSample:Int)

internal fun compactTrendingPage(page:ApiPage):TrendingSamplePage = TrendingSamplePage(
    page.items.asSequence().take(TRENDING_PAGE_ROWS).filter{it.tagIds.isNotEmpty()&&it.tagIds.size<=TRENDING_TAGS_PER_ROW}.map{
        TrendingSampleRow(it.id,it.tagIds.asSequence().filter{n->n>0}.take(TRENDING_TAGS_PER_ROW).toList().toLongArray())
    }.toList(),page.numPages)

private fun <T> distinctSamples(rows:List<Pair<String,Set<T>>>) = rows.distinctBy{it.first}.filter{it.second.isNotEmpty()}

/** Compare prevalence, not total tag counts. Require repeated appearances; never invent a trend. */
internal fun <T> scoreTrending(current:List<Pair<String,Set<T>>>,baseline:List<Pair<String,Set<T>>>,blocked:Set<T>,tie:(T)->String):TrendingResult<T>{
    val period=distinctSamples(current);val reference=distinctSamples(baseline)
    if(period.isEmpty()||reference.isEmpty())return TrendingResult(emptyList(),period.size,reference.size)
    val counts=period.asSequence().flatMap{it.second.asSequence()}.filterNot{it in blocked}.groupingBy{it}.eachCount()
    val all=reference.asSequence().flatMap{it.second.asSequence()}.filterNot{it in blocked}.groupingBy{it}.eachCount()
    val rows=counts.mapNotNull{(tag,n)->
        val previous=all[tag]?:0
        if(n<2||n.toLong()*reference.size<=previous.toLong()*period.size)null
        else TrendingScore(tag,n,period.size,previous,reference.size)
    }.sortedWith(compareByDescending<TrendingScore<T>>{it.increase}.thenByDescending{it.current}.thenBy{tie(it.tag)})
    return TrendingResult(rows,period.size,reference.size)
}

/** A lazy, per-client session: at most eight compact pages and one batch of up to 100 IDs per load.
 * Reopening a fresh result uses the samples and the tag dictionary, not the network.
 * A shared mutex deduplicates concurrent loads; cancellation never starts a fallback crawl. */
internal class TrendingRepository(
    private val fetchPage:suspend(Feed,String,Int)->TrendingSamplePage,
    private val fetchTags:suspend(List<Long>)->List<ApiTag>,
    now:()->Long={System.nanoTime()/1_000_000L}
){
    private data class Key(val feed:Feed,val query:String,val page:Int)
    private data class TagLookup(val tag:ApiTag?)
    private val pages=SessionCache<Key,TrendingSamplePage>(8,TRENDING_TTL,now)
    private val names=SessionCache<Long,TagLookup>(512,TRENDING_TTL,now)
    private val mutex=Mutex()
    fun prune(){pages.evictExpired();names.evictExpired()}
    suspend fun load(feed:Feed,query:String,hidden:Set<String>,blocked:Set<Long>,reuse:(Feed)->ApiPage?={null}):TrendingResult<ApiTag> = mutex.withLock{
        require(feed in trendingFeeds)
        suspend fun sample(rank:Feed):List<Pair<String,Set<Long>>>{
            val rows=ArrayList<TrendingSampleRow>()
            for(page in 1..TRENDING_PAGES){
                val key=Key(rank,query,page)
                val result=pages.get(key)?:pages.put(key,if(page==1)reuse(rank)?.let(::compactTrendingPage)?:fetchPage(rank,query,page) else fetchPage(rank,query,page))
                rows.addAll(result.rows.take(TRENDING_PAGE_ROWS).filter{it.ids.isNotEmpty()&&it.ids.size<=TRENDING_TAGS_PER_ROW})
                if(page>=result.numPages)break
            }
            return rows.asSequence().filter{it.id !in hidden&&it.ids.none{n->n in blocked}}
                .map{it.id to it.ids.toSet()}.toList()
        }
        val period=sample(feed)
        if(period.isEmpty())throw ApiException("Not enough ranking data to calculate trends.")
        val baseline=sample(Feed.ALL_TIME)
        val scored=scoreTrending(period,baseline,blocked){it.toString()}
        if(scored.sample==0||scored.baselineSample==0)throw ApiException("Not enough ranking data to calculate trends.")
        val candidates=scored.rows.take(TRENDING_BATCH)
        val missing=candidates.map{it.tag}.filter{names.get(it)==null}
        if(missing.isNotEmpty()){
            val found=fetchTags(missing).associateBy{it.id}
            missing.forEach{id->names.put(id,TagLookup(found[id]))}
        }
        val resolved=candidates.mapNotNull{r->names.get(r.tag)?.tag?.takeIf{it.type=="tag"}?.let{
            TrendingScore(it,r.current,r.sample,r.baseline,r.baselineSample)
        }}.take(TRENDING_LIMIT)
        TrendingResult(resolved,scored.sample,scored.baselineSample)
    }
}

/** Demo data only: no API call and no synthetic live statistics. */
internal fun demoTrending(catalog:List<Gallery>,feed:Feed,hidden:Set<String>,blocked:Set<String>):TrendingResult<String>{
    val eligible=catalog.filter{it.id !in hidden&&it.tags.none{t->t in blocked}}
    fun sample(rank:Feed)=eligible.sortedByDescending{when(rank){Feed.TODAY->it.today;Feed.WEEKLY->it.weekly;Feed.MONTHLY->it.monthly;else->it.allTime}}
        .take(minOf(TRENDING_PAGE_ROWS*TRENDING_PAGES,maxOf(2,eligible.size/2))).map{it.id to it.tags.toSet()}
    val result=scoreTrending(sample(feed),sample(Feed.ALL_TIME),blocked){it}
    return result.copy(rows=result.rows.take(TRENDING_LIMIT))
}
