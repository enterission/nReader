package no.mangareader.app

import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import android.os.SystemClock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.TimeUnit
import java.io.IOException
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

data class ApiTag(val id: Long, val type: String, val name: String, val count: Int) {
    fun term(): String {
        val kind = if (type.matches(Regex("[a-zA-Z_]+"))) type else "tag"
        val escaped = name.replace("\\","\\\\").replace("\"","\\\"")
        return "$kind:\"$escaped\""
    }
}
data class ApiPage(val items: List<Gallery>, val numPages: Int,val provider:ApiCdn?=null)
data class ApiTagPage(val items:List<ApiTag>,val numPages:Int,val prefixLimited:Boolean=false)
data class ApiDetail(val gallery: Gallery, val tags: List<ApiTag>)
private val encodedMediaSeparator=Regex("%2f|%5c",RegexOption.IGNORE_CASE)
private val privateMediaSuffixes=listOf(".localhost",".local",".internal",".lan",".home.arpa")
/** Validate a server once, while retaining exactly the provider's base path and order. */
internal fun validatedMediaBase(server:String):URI?{
    if(server.isBlank())return null
    val base=if("://" in server)server else "https://$server"
    return try{
        val uri=URI(base)
        val host=uri.host?.lowercase()?:return null
        if(uri.scheme!="https"||!host.contains('.')||host.endsWith('.')||host.substringAfterLast('.').all{it.isDigit()}||
            privateMediaSuffixes.any{host.endsWith(it)}||host=="localhost"||uri.userInfo!=null||uri.rawQuery!=null||uri.rawFragment!=null||uri.port !in listOf(-1,443))null
        else uri
    }catch(_:Exception){null}
}
data class ApiCdn(val images:List<String>,val thumbs:List<String>){
    private val imageBases=images.mapNotNull(::validatedMediaBase)
    private val thumbBases=thumbs.mapNotNull(::validatedMediaBase)
    internal val usable:Boolean get()=imageBases.isNotEmpty()&&thumbBases.isNotEmpty()
    fun url(path:String,thumb:Boolean):String?{
        if(path.isBlank()||path.length>4096||path.startsWith("//"))return null
        val relative=try{URI(path)}catch(_:Exception){return null}
        val decoded=relative.path?:return null
        if(relative.isAbsolute||relative.rawAuthority!=null||relative.rawQuery!=null||relative.rawFragment!=null||
            decoded.contains('%')||decoded.contains('\\')||decoded.any{it.isISOControl()}||
            decoded.split('/').any{it=="."||it==".."}||encodedMediaSeparator.containsMatchIn(path))return null
        for(uri in if(thumb)thumbBases else imageBases){
            try{
                val result=URI(uri.toString().trimEnd('/')+"/"+path.removePrefix("/"))
                if(result.host==uri.host&&result.scheme=="https")return result.toASCIIString()
            }catch(_:Exception){}
        }
        return null
    }
}
class ApiException(message: String): Exception(message)

/** Catalog client and opt-in favorite synchronization based on OpenAPI v2. The active client holds the key in memory; persistent storage is handled separately by ApiCredentialStore. */
internal fun validApiKey(key:String)=key.length in 1..2048 && key.all{it.code in 33..126}
internal fun safeContact(contact:String)=contact.trim().filter{it.code in 32..126}.take(160).ifBlank{"local development"}

internal fun apiAuthorization(key:String?, auth:Boolean):String? = if(auth && key!=null) "Key $key" else null

/** The same paginated search route is used for every ranked feed. */
internal fun homeCatalogQuery(languages:Set<String>,blocked:List<ApiTag>):String =
    (listOfNotNull(languages.singleOrNull()?.takeIf{it in setOf("english","japanese","chinese")}?.let{"language:"+it})+
        blocked.map{"-"+it.term()}).joinToString(" ")
internal fun catalogRequest(feed:Feed,query:String,page:Int):Pair<String,Map<String,String>>{
    val sort=when(feed){Feed.TODAY->"popular-today";Feed.WEEKLY->"popular-week";Feed.MONTHLY->"popular-month";Feed.ALL_TIME->"popular";Feed.LATEST->"date"}
    return if(query.isBlank()&&feed==Feed.LATEST) "/api/v2/galleries" to mapOf("page" to page.toString(),"per_page" to "25")
    else "/api/v2/search" to mapOf("query" to query.ifBlank{"pages:>0"},"sort" to sort,"page" to page.toString())
}
class LiveApi(private val key: String? = null, contact: String = "", context:android.content.Context?=null) {
    init { require(key==null || validApiKey(key)) { "Invalid API key." } }
    val hasApiKey:Boolean get()=key!=null
    private fun requireAccount(){ if(!hasApiKey)throw ApiException("Connect your own API key to use account features.") }
    private val userAgent = "MangaReader/${BuildConfig.VERSION_NAME} (" + safeContact(contact) + ")"
    private val backoff = AtomicLong(0)
    // A cancellable, reusable API HTTP client. Separate from the media client;
    // no redirects, implicit connection retries, persistent HTTP cache or cookies.
    private val transport by lazy {
        OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(15,TimeUnit.SECONDS).readTimeout(25,TimeUnit.SECONDS)
            .callTimeout(40,TimeUnit.SECONDS).build()
    }
    private val guestMutex=Mutex()
    private val anonymousSearch= RequestWindow(10)
    private val authenticatedSearch= RequestWindow(20)
    private var lastGuestRequest:Long?=null
    private val cdnMutex=Mutex()
    private var cdn: ApiCdn? = null
    private val diskCdn=context?.applicationContext?.let(::CdnConfigStore)
    private var diskCdnChecked=false
    private var cachedCdnUntil=0L
    private data class BrowseKey(val feed:Feed,val query:String,val page:Int)
    private data class TagKey(val query:String,val sort:TagSort,val page:Int)
    private val catalogCache=SessionCache<BrowseKey,ApiPage>(16,45_000L)
    private val detailCache=SessionCache<String,ApiDetail>(6,120_000L)
    private val relatedCache=SessionCache<String,List<Gallery>>(20,10*60_000L)
    private val relatedMutex=Mutex()
    private val tagCache=SessionCache<TagKey,ApiTagPage>(12,120_000L)
    private val languageCache=SessionCache<Unit,Map<Long,String>>(1,15*60_000L)
    // Optional discovery cache is allocated only when Trending tags is first opened.
    private val trendingDelegate=lazy{TrendingRepository(::trendingPage,::resolveTrendingTags)}
    private val trendingRepository by trendingDelegate
    private val languageMutex=Mutex()
    private var languageRetryAfter=0L
    private suspend fun request(path: String, params: Map<String,String> = emptyMap(), body: JSONObject? = null, auth: Boolean = true, method:String = if(body!=null) "POST" else "GET"): String {
        val authenticated=hasApiKey&&auth
        fun reserveSearch(){
            if(path=="/api/v2/search"){
                val wait=(if(authenticated)authenticatedSearch else anonymousSearch).reserve(SystemClock.elapsedRealtime())
                if(wait>0)throw ApiException("Search request limit reached. Wait before trying again.")
            }
        }
        if(authenticated){reserveSearch();return performRequest(path,params,body,auth,method)}
        return guestMutex.withLock {
            if(SystemClock.elapsedRealtime()<backoff.get())throw ApiException("Rate limit reached. Wait before trying again.")
            lastGuestRequest?.let{delay((2000L-(SystemClock.elapsedRealtime()-it)).coerceAtLeast(0))}
            if(SystemClock.elapsedRealtime()<backoff.get())throw ApiException("Rate limit reached. Wait before trying again.")
            reserveSearch()
            lastGuestRequest=SystemClock.elapsedRealtime()
            performRequest(path,params,body,auth,method)
        }
    }
    private suspend fun performRequest(path:String,params:Map<String,String>,body:JSONObject?,auth:Boolean,method:String):String {
        if(SystemClock.elapsedRealtime()<backoff.get())throw ApiException("Rate limit reached. Wait before trying again.")
        val query=params.entries.joinToString("&"){URLEncoder.encode(it.key,"UTF-8")+"="+URLEncoder.encode(it.value,"UTF-8")}
        val requestBuilder=Request.Builder().url("https://nhentai.net"+path+(if(query.isNotEmpty())"?$query" else ""))
            .header("Accept","application/json").header("User-Agent",userAgent)
        apiAuthorization(key,auth)?.let{requestBuilder.header("Authorization",it)}
        // OkHttp requires a body for POST, including an otherwise empty favorite operation.
        val requestBody=when{
            body!=null->body.toString().toRequestBody("application/json".toMediaType())
            method=="POST"->"".toRequestBody(null)
            else->null
        }
        val call=transport.newCall(requestBuilder.method(method,requestBody).build())
        return suspendCancellableCoroutine { continuation->
            continuation.invokeOnCancellation{call.cancel()}
            call.enqueue(object:Callback{
                override fun onFailure(call:Call,e:IOException){
                    if(continuation.isActive)continuation.resumeWith(Result.failure(e))
                }
                override fun onResponse(call:Call,response:Response){
                    val result=runCatching {
                        response.use { reply->
                            val status=reply.code
                            if(status==429){
                                val until=retryDeadline(reply.header("Retry-After"),SystemClock.elapsedRealtime(),System.currentTimeMillis())
                                backoff.updateAndGet{maxOf(it,until)}
                                throw ApiException("Rate limit reached. Wait before retrying.")
                            }
                            if(status==401||status==403)throw ApiException(if(hasApiKey&&auth)"API denied access. Check the key and account permissions." else "Public API access denied. You can connect your own API key in Settings if required.")
                            if(status in 300..399)throw ApiException("Unexpected redirect. Credentials were not forwarded.")
                            if(status !in 200..299)throw ApiException("API returned HTTP $status.")
                            if(reply.header("Content-Type")?.contains("json",ignoreCase=true)!=true)throw ApiException("API returned non-JSON content.")
                            val content=reply.body?:throw ApiException("API returned an empty response.")
                            content.byteStream().use{it.readBoundedUtf8(8*1024*1024)}
                        }
                    }
                    if(continuation.isActive)continuation.resumeWith(result)
                }
            })
        }
    }
    suspend fun cdnConfig(): ApiCdn = withContext(Dispatchers.Default){cdnMutex.withLock {
        val now=SystemClock.elapsedRealtime()
        cdn?.let{if(cachedCdnUntil==0L||now<cachedCdnUntil)return@withLock it}
        if(!diskCdnChecked){
            diskCdnChecked=true
            val cached=withContext(Dispatchers.IO){diskCdn?.load()}
            if(cached!=null){cdn=cached.first;cachedCdnUntil=SystemClock.elapsedRealtime()+cached.second;return@withLock cached.first}
        }
        val obj=JSONObject(request("/api/v2/cdn",auth=false))
        val fresh=ApiCdn(strings(obj.getJSONArray("image_servers")),strings(obj.getJSONArray("thumb_servers")))
        cdn=fresh;cachedCdnUntil=0L
        withContext(Dispatchers.IO){diskCdn?.save(fresh)}
        fresh
    }}
    /** The session lists/positions belong to UI; only redundant expired API responses are removed. */
    internal fun pruneExpiredCaches(){
        catalogCache.evictExpired();detailCache.evictExpired();relatedCache.evictExpired()
        tagCache.evictExpired();languageCache.evictExpired();if(trendingDelegate.isInitialized())trendingRepository.prune()
    }
    internal fun invalidateCatalog(feed:Feed,query:String,page:Int){catalogCache.remove(BrowseKey(feed,query,page))}
    private val browseMutex=Mutex()
    private val detailMutex=Mutex()
    private val tagMutex=Mutex()
    suspend fun browse(feed:Feed,query:String,page:Int):ApiPage =
        catalogCache.get(BrowseKey(feed,query,page)) ?: browseMutex.withLock {
            withContext(Dispatchers.Default){browseInternal(feed,query,page)}
        }
    private suspend fun browseInternal(feed:Feed,query:String,page:Int):ApiPage {
        val cacheKey=BrowseKey(feed,query,page)
        catalogCache.get(cacheKey)?.let{return it}
        val provider=cdnConfig()
        val (path,params)=catalogRequest(feed,query,page)
        val result=JSONObject(request(path,params))
        val parsed=ApiPage(parseList(result.getJSONArray("result"),provider),result.getInt("num_pages").coerceIn(0,1_000_000),provider)
        currentCoroutineContext().ensureActive()
        return catalogCache.put(cacheKey,parsed)
    }
    internal suspend fun trendingTags(feed:Feed,query:String,hidden:Set<String>,blocked:Set<Long>,reuse:(Feed)->ApiPage?={null}):TrendingResult<ApiTag> =
        withContext(Dispatchers.Default){trendingRepository.load(feed,query,hidden,blocked,reuse)}

    private suspend fun trendingPage(feed:Feed,query:String,page:Int):TrendingSamplePage = browseMutex.withLock{
        catalogCache.get(BrowseKey(feed,query,page))?.let{return@withLock compactTrendingPage(it)}
        val (path,params)=catalogRequest(feed,query,page)
        // No CDN lookup, thumbnails, image loader, full details or gallery retention.
        val response=JSONObject(request(path,params))
        val array=response.getJSONArray("result")
        val rows=ArrayList<TrendingSampleRow>()
        for(i in 0 until minOf(array.length(),TRENDING_PAGE_ROWS)){
            val item=array.optJSONObject(i)?:continue
            if(item.optBoolean("blacklisted"))continue
            val id=item.optLong("id");if(id<=0)continue
            val ids=item.optJSONArray("tag_ids")?:continue
            if(ids.length()>TRENDING_TAGS_PER_ROW)continue
            val numeric=LongArray(ids.length()){ids.optLong(it)}
                .filter{it>0}.toLongArray()
            if(numeric.isNotEmpty())rows.add(TrendingSampleRow("net:$id",numeric))
        }
        currentCoroutineContext().ensureActive()
        TrendingSamplePage(rows,response.getInt("num_pages").coerceIn(0,1_000_000))
    }
    private suspend fun resolveTrendingTags(ids:List<Long>):List<ApiTag>{
        require(ids.isNotEmpty()&&ids.size<=TRENDING_BATCH&&ids.all{it>0}&&ids.distinct().size==ids.size)
        // OpenAPI v2 batch lookup returns an array; public and uses the existing pacing/backoff.
        val result=JSONArray(request("/api/v2/tags/ids",mapOf("ids" to ids.joinToString(",")),auth=false))
        require(result.length()<=TRENDING_BATCH)
        val wanted=ids.toHashSet()
        return parseTags(result,strict=true).filter{it.id in wanted}
    }
    suspend fun detail(id:String):ApiDetail =
        detailMutex.withLock{withContext(Dispatchers.Default){detailInternal(id)}}
    private suspend fun detailInternal(id:String):ApiDetail {
        val numeric=id.removePrefix("net:")
        if(galleryIdInput(numeric)!=numeric)throw ApiException("Invalid gallery ID.")
        detailCache.get(numeric)?.let{return it}
        val provider=cdnConfig()
        val result=JSONObject(request("/api/v2/galleries/$numeric"))
        if(result.getLong("id").toString()!=numeric)throw ApiException("Gallery ID did not match the request.")
        val tags=parseTags(result.getJSONArray("tags"),strict=true)
        val titles=result.getJSONObject("title")
        val pageArray=result.optJSONArray("pages")?:throw ApiException("Gallery pages are missing.")
        if(pageArray.length() !in 1..10000)throw ApiException("Invalid gallery page count.")
        val rawRows=objects(pageArray)
        val numbered=rawRows.count{it.has("number")&&!it.isNull("number")}
        if(numbered!=0&&numbered!=rawRows.size)throw ApiException("Incomplete gallery page numbering.")
        val pageRows=if(numbered==0)rawRows else rawRows.sortedBy{it.optInt("number",-1)}
        if(numbered>0){
            val numbers=pageRows.map{it.optInt("number",-1)}
            val first=numbers.first()
            if(first !in 0..1||numbers.withIndex().any{(i,n)->n!=first+i})throw ApiException("Invalid gallery page numbering.")
        }
        val pages=pageRows.map{provider.url(it.optString("path"),false)}
        val ratios=pageRows.map{
            // These are optional size hints only. Missing/invalid values are harmless;
            // the decoded bitmap's real aspect ratio is preferred in scrolling mode.
            pageAspectRatio(it.optDouble("width",it.optDouble("w")).toFloat(),it.optDouble("height",it.optDouble("h")).toFloat())
        }
        val gallery=Gallery(id="net:"+result.getLong("id"),title=titles.optString("english").ifBlank{titles.optString("pretty","Untitled")}.filterNot{it.isISOControl()}.take(2048).ifBlank{"Untitled"},
            artist=tags.filter{it.type=="artist"}.joinToString(", "){it.name},group=tags.filter{it.type=="group"}.joinToString(", "){it.name},tags=tags.map{it.name},
            pages=pageRows.size,added=0,today=0,weekly=0,monthly=0,allTime=0,palette=0,
            thumbnailUrl=provider.url(result.getJSONObject("thumbnail").getString("path"),true),
            thumbnailPath=result.getJSONObject("thumbnail").getString("path"),
            coverUrl=result.optJSONObject("cover")?.optString("path")?.let{provider.url(it,false)} ?: provider.url(result.getJSONObject("thumbnail").getString("path"),true),pageUrls=pages,pageRatios=ratios,live=true,tagIds=tags.map{it.id}.toSet(),language=tags.filter{it.type=="language"}.joinToString(", "){it.name})
        currentCoroutineContext().ensureActive()
        return detailCache.put(numeric,ApiDetail(gallery,tags))
    }
    internal fun cachedRelated(id:String):List<Gallery>? = relatedCache.get(id.removePrefix("net:"))
    /** Optional provider relation feed; one request, bounded memory, no fallback search. */
    internal suspend fun related(id:String):List<Gallery>{
        val numeric=id.removePrefix("net:")
        if(galleryIdInput(numeric)!=numeric)throw ApiException("Invalid gallery ID.")
        return relatedCache.get(numeric)?:relatedMutex.withLock{
            relatedCache.get(numeric)?.let{return@withLock it}
            withContext(Dispatchers.Default){
                val provider=cdnConfig()
                val raw=request("/api/v2/galleries/$numeric/related")
                val result=parseRelatedResponse(raw,provider)
                currentCoroutineContext().ensureActive()
                relatedCache.put(numeric,result)
            }
        }
    }
    private val favoritesMutex=Mutex()
    private var lastFavoriteRequest:Long?=null
    private suspend fun favoriteRequest(path:String,params:Map<String,String> = emptyMap(),method:String="GET"):JSONObject =
        favoritesMutex.withLock {
            requireAccount()
            lastFavoriteRequest?.let{delay((4200L-(SystemClock.elapsedRealtime()-it)).coerceAtLeast(0))}
            lastFavoriteRequest=SystemClock.elapsedRealtime()
            JSONObject(request(path,params,method=method))
        }

    internal suspend fun favoriteAccountId():Long{ requireAccount();return JSONObject(request("/api/v2/user")).getLong("id").also{require(it>0)} }
    internal data class FavoriteSnapshot(val ids:Set<String>,val galleries:List<Gallery>)
    /** A partial, changing or malformed response must never be treated as an empty account. */
    internal suspend fun favoriteSnapshot(progress:(Int,Int)->Unit):FavoriteSnapshot {
        requireAccount()
        val provider=cdnConfig()
        val ids=linkedSetOf<String>();val rows=mutableListOf<Gallery>()
        var pages=1;var total:Int?=null;var page=1
        do {
            val obj=favoriteRequest("/api/v2/favorites",mapOf("page" to page.toString()))
            val reported=obj.getInt("num_pages")
            if(reported !in 0..400)throw ApiException("Favorites list is too large or invalid. No local data changed.")
            val expected=if(obj.has("total")&&!obj.isNull("total"))obj.getInt("total") else null
            if(page==1){pages=reported.coerceAtLeast(1);total=expected}
            else if(reported!=pages||expected!=total)throw ApiException("Favorites changed during sync. Try again.")
            val list=obj.getJSONArray("result")
            if((reported==0&&list.length()!=0)||(page<pages&&list.length()==0))throw ApiException("Incomplete favorites response.")
            for(i in 0 until list.length()){
                val id="net:"+list.getJSONObject(i).getLong("id")
                if(syncGalleryId(id)==null||!ids.add(id)||ids.size>10000)throw ApiException("Invalid or changing favorites list. Try again.")
            }
            rows+=parseList(list,provider,strict=true)
            progress(page,pages);page++
        }while(page<=pages)
        if(total!=null&&total!=ids.size)throw ApiException("Incomplete favorites response. Try again.")
        return FavoriteSnapshot(ids,rows)
    }
    internal suspend fun checkFavorite(id:String):Boolean {
        val numeric=syncGalleryId(id)?:throw ApiException("Invalid gallery ID.")
        return favoriteRequest("/api/v2/galleries/$numeric/favorite").getBoolean("favorited")
    }
    internal suspend fun setFavorite(id:String,wanted:Boolean){
        val numeric=syncGalleryId(id)?:throw ApiException("Invalid gallery ID.")
        val result=favoriteRequest("/api/v2/galleries/$numeric/favorite",method=if(wanted)"POST" else "DELETE")
        if(result.getBoolean("favorited")!=wanted)throw ApiException("Favorite change was not confirmed. Try again.")
    }

    // The documented language-tag catalog is requested once per connection, never per gallery.
    suspend fun languageTags():Map<Long,String> = withContext(Dispatchers.Default){
        languageMutex.withLock{
            languageCache.get(Unit)?.let{return@withLock it}
            if(SystemClock.elapsedRealtime()<languageRetryAfter)return@withLock emptyMap()
            try{languageTagsInternal().also{if(it.isEmpty())languageRetryAfter=SystemClock.elapsedRealtime()+60_000}}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){languageRetryAfter=SystemClock.elapsedRealtime()+60_000;throw e}
        }
    }
    private suspend fun languageTagsInternal():Map<Long,String>{
        languageCache.get(Unit)?.let{return it}
        val result=mutableMapOf<Long,String>()
        for(page in 1..4){
            val obj=JSONObject(request("/api/v2/tags/language",mapOf("sort" to "name","page" to page.toString(),"per_page" to "40"),auth=false))
            parseTags(obj.getJSONArray("result")).filter{it.type=="language"&&languageFlag(it.name)!=null}.forEach{result[it.id]=it.name}
            if(page>=obj.getInt("num_pages"))break
        }
        currentCoroutineContext().ensureActive()
        return languageCache.put(Unit,result.toMap())
    }
    private fun tagKey(query:String,sort:TagSort,page:Int)=if(query.isNotBlank())TagKey(query.take(100),TagSort.POPULAR,1)else TagKey("",sort,page)
    internal fun cachedTags(query:String,sort:TagSort,page:Int=1):ApiTagPage?=tagCache.get(tagKey(query,sort,page))
    suspend fun tags(query:String,sort:TagSort=TagSort.POPULAR,page:Int=1):ApiTagPage =
        tagCache.get(tagKey(query,sort,page)) ?: tagMutex.withLock{withContext(Dispatchers.Default){tagsInternal(query,sort,page)}}
    private suspend fun tagsInternal(query:String,sort:TagSort,page:Int):ApiTagPage {
        val cacheKey=tagKey(query,sort,page)
        tagCache.get(cacheKey)?.let{return it}
        // OpenAPI v2: list by type is paginated and accepts name/popular; autocomplete is prefix-only, max 50.
        if(query.isNotBlank()){
            val list=parseTags(JSONArray(request("/api/v2/tags/search",body=JSONObject().put("query",query.take(100)).put("limit",50),auth=false)))
            currentCoroutineContext().ensureActive()
            return tagCache.put(cacheKey,ApiTagPage(list,1,list.size>=50))
        }
        val result=JSONObject(request("/api/v2/tags/tag",mapOf("sort" to sort.apiValue,"page" to page.coerceAtLeast(1).toString(),"per_page" to "40"),auth=false))
        val parsed=ApiTagPage(parseTags(result.getJSONArray("result")),result.getInt("num_pages").coerceIn(1,1_000_000))
        currentCoroutineContext().ensureActive()
        return tagCache.put(cacheKey,parsed)
    }
    private fun parseList(array:JSONArray,cdn:ApiCdn,strict:Boolean=false):List<Gallery>{
        val rows=LinkedHashMap<String,Gallery>()
        var invalid=0
        for(i in 0 until array.length()){
            val item=array.optJSONObject(i)
            if(item?.optBoolean("blacklisted")==true)continue
            val gallery=try{
                require(item!=null)
                val id=item.getLong("id");require(id>0)
                val pages=item.optInt("num_pages");require(pages in 1..10000)
                val path=item.getString("thumbnail");require(path.length<=4096&&path.none{it.isISOControl()})
                val ids=item.optJSONArray("tag_ids")?.let { a ->
                    (0 until a.length()).map{n->a.getLong(n).also{require(it>0)}}.toSet()
                }?:emptySet()
                Gallery(id="net:$id",title=item.optString("english_title","Untitled").filterNot{it.isISOControl()}.take(2048).ifBlank{"Untitled"},artist="",tags=emptyList(),
                    pages=pages,added=0,today=0,weekly=0,monthly=0,allTime=0,palette=0,thumbnailUrl=cdn.url(path,true),thumbnailPath=path,live=true,tagIds=ids)
            }catch(_:Exception){
                invalid++
                if(strict)throw ApiException("Invalid favorites response. No local data changed.")
                continue
            }
            rows.putIfAbsent(gallery.id,gallery)
        }
        if(rows.isEmpty()&&invalid>0)throw ApiException("The catalog returned invalid titles. Try again.")
        return rows.values.toList()
    }
    private fun parseTags(array:JSONArray,strict:Boolean=false):List<ApiTag>{
        val rows=LinkedHashMap<Long,ApiTag>()
        var invalid=0
        for(i in 0 until array.length()){
            val tag=try{
                val item=array.getJSONObject(i)
                val id=item.getLong("id");val type=item.getString("type");val name=item.getString("name")
                require(id>0&&type.length<=32&&type.matches(Regex("[a-zA-Z_]+"))&&name.isNotBlank()&&name.length<=256&&name.none{it.isISOControl()})
                ApiTag(id,type,name,item.optInt("count").coerceAtLeast(0))
            }catch(_:Exception){invalid++;if(strict)throw ApiException("Invalid gallery tag metadata.");continue}
            rows.putIfAbsent(tag.id,tag)
        }
        if(rows.isEmpty()&&invalid>0)throw ApiException("The API returned invalid tags. Try again.")
        return rows.values.toList()
    }
    private fun strings(array:JSONArray)=(0 until array.length()).map{array.getString(it)}
    private fun objects(array:JSONArray?)=if(array==null) emptyList() else (0 until array.length()).map{array.getJSONObject(it)}
}
