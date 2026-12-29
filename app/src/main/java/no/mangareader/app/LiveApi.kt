package no.mangareader.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import android.os.SystemClock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicLong

data class ApiTag(val id: Long, val type: String, val name: String, val count: Int) {
    fun term(): String {
        val kind = if (type.matches(Regex("[a-zA-Z_]+"))) type else "tag"
        val escaped = name.replace("\\","\\\\").replace("\"","\\\"")
        return "$kind:\"$escaped\""
    }
}
data class ApiPage(val items: List<Gallery>, val numPages: Int)
data class ApiTagPage(val items:List<ApiTag>,val numPages:Int,val prefixLimited:Boolean=false)
data class ApiDetail(val gallery: Gallery, val tags: List<ApiTag>)
data class ApiCdn(val images: List<String>, val thumbs: List<String>) {
    fun url(path: String, thumb: Boolean): String? {
        if (path.isBlank() || path.length > 4096 || path.startsWith("//")) return null
        val relative = try { URI(path) } catch (_: Exception) { return null }
        val decoded = relative.path ?: return null
        if (relative.isAbsolute || relative.rawAuthority != null || relative.rawQuery != null || relative.rawFragment != null ||
            decoded.contains('%') || decoded.contains('\\') || decoded.any { it.isISOControl() } ||
            decoded.split('/').any { it == "." || it == ".." } ||
            Regex("%2f|%5c", RegexOption.IGNORE_CASE).containsMatchIn(path)) return null
        for (server in if (thumb) thumbs else images) {
            if (server.isBlank()) continue
            val base=if ("://" in server) server else "https://$server"
            try {
                val uri=URI(base)
                val host=uri.host?.lowercase() ?: continue
                if (uri.scheme!="https" || !host.contains('.') || host.endsWith('.') ||
                    host.substringAfterLast('.').all { it.isDigit() } ||
                    listOf(".localhost",".local",".internal",".lan",".home.arpa").any { host.endsWith(it) } ||
                    host == "localhost" || uri.userInfo!=null || uri.rawQuery!=null || uri.rawFragment!=null ||
                    uri.port !in listOf(-1,443)) continue
                val result=URI(base.trimEnd('/')+"/"+path.removePrefix("/"))
                if(result.host == uri.host && result.scheme == "https")return result.toASCIIString()
            } catch (_: Exception) {}
        }
        return null
    }
}
class ApiException(message: String): Exception(message)

/** Catalog client and opt-in favorite synchronization based on OpenAPI v2. The active client holds the key in memory; persistent storage is handled separately by ApiCredentialStore. */
internal fun validApiKey(key:String)=key.length in 1..2048 && key.all{it.code in 33..126}
internal fun safeContact(contact:String)=contact.trim().filter{it.code in 32..126}.take(160).ifBlank{"local development"}

internal fun apiAuthorization(key:String?, auth:Boolean):String? = if(auth && key!=null) "Key $key" else null

class LiveApi(private val key: String? = null, contact: String = "") {
    init { require(key==null || validApiKey(key)) { "Invalid API key." } }
    val hasApiKey:Boolean get()=key!=null
    private fun requireAccount(){ if(!hasApiKey)throw ApiException("Connect your own API key to use account features.") }
    private val userAgent = "MangaReader/${BuildConfig.VERSION_NAME} (" + safeContact(contact) + ")"
    private val backoff = AtomicLong(0)
    private val guestMutex=Mutex()
    private var lastGuestRequest:Long?=null
    private var cdn: ApiCdn? = null
    private suspend fun request(path: String, params: Map<String,String> = emptyMap(), body: JSONObject? = null, auth: Boolean = true, method:String = if(body!=null) "POST" else "GET"): String {
        if(hasApiKey)return performRequest(path,params,body,auth,method)
        return guestMutex.withLock {
            if(System.currentTimeMillis()<backoff.get())throw ApiException("Rate limit reached. Wait before trying again.")
            lastGuestRequest?.let{delay((2000L-(SystemClock.elapsedRealtime()-it)).coerceAtLeast(0))}
            lastGuestRequest=SystemClock.elapsedRealtime()
            performRequest(path,params,body,auth,method)
        }
    }
    private suspend fun performRequest(path:String,params:Map<String,String>,body:JSONObject?,auth:Boolean,method:String):String = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() < backoff.get()) throw ApiException("Rate limit reached. Wait before trying again.")
        val query = params.entries.joinToString("&") { URLEncoder.encode(it.key,"UTF-8")+"="+URLEncoder.encode(it.value,"UTF-8") }
        val connection = URL("https://nhentai.net"+path+(if(query.isNotEmpty()) "?$query" else "")).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects=false
            connection.useCaches=false
            connection.connectTimeout=15000;connection.readTimeout=25000
            connection.setRequestProperty("Accept","application/json")
            connection.setRequestProperty("User-Agent",userAgent)
            apiAuthorization(key,auth)?.let{connection.setRequestProperty("Authorization",it)}
            connection.requestMethod=method
            if(body!=null){
                connection.doOutput=true
                connection.setRequestProperty("Content-Type","application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status=connection.responseCode
            if(status==429){
                val wait=(connection.getHeaderField("Retry-After")?.toLongOrNull()?:60).coerceIn(30,3600)
                backoff.set(System.currentTimeMillis()+wait*1000)
                throw ApiException("Rate limit reached. Wait before retrying.")
            }
            if(status==401||status==403)throw ApiException(if(hasApiKey&&auth)"API denied access. Check the key and account permissions." else "Public API access denied. You can connect your own API key in Settings if required.")
            if(status in 300..399)throw ApiException("Unexpected redirect. Credentials were not forwarded.")
            if(status !in 200..299)throw ApiException("API returned HTTP $status.")
            if(connection.contentType?.contains("json",ignoreCase=true)!=true)throw ApiException("API returned non-JSON content.")
            connection.inputStream.use { it.readBoundedUtf8(8 * 1024 * 1024) }
        } finally { connection.disconnect() }
    }
    suspend fun cdnConfig(): ApiCdn {
        cdn?.let{return it}
        val obj=JSONObject(request("/api/v2/cdn",auth=false))
        return ApiCdn(strings(obj.getJSONArray("image_servers")),strings(obj.getJSONArray("thumb_servers"))).also{cdn=it}
    }
    suspend fun browse(feed:Feed,query:String,page:Int):ApiPage {
        val provider=cdnConfig()
        val sort=when(feed){Feed.TODAY->"popular-today";Feed.WEEKLY->"popular-week";Feed.MONTHLY->"popular-month";Feed.ALL_TIME->"popular";Feed.LATEST->"date"}
        if(query.isBlank()&&feed==Feed.TODAY){
            return ApiPage(parseList(JSONArray(request("/api/v2/galleries/popular")),provider),1)
        }
        val result=if(query.isBlank()&&feed==Feed.LATEST){
            JSONObject(request("/api/v2/galleries",mapOf("page" to page.toString(),"per_page" to "25")))
        }else{
            JSONObject(request("/api/v2/search",mapOf("query" to query.ifBlank{"pages:>0"},"sort" to sort,"page" to page.toString())))
        }
        return ApiPage(parseList(result.getJSONArray("result"),provider),result.getInt("num_pages"))
    }
    suspend fun detail(id:String):ApiDetail {
        val numeric=id.removePrefix("net:")
        if(!numeric.matches(Regex("[1-9][0-9]*")))throw ApiException("Invalid gallery ID.")
        val provider=cdnConfig()
        val result=JSONObject(request("/api/v2/galleries/$numeric"))
        val tags=parseTags(result.getJSONArray("tags"))
        val titles=result.getJSONObject("title")
        val pages=objects(result.optJSONArray("pages")).sortedBy{it.optInt("number")}.map{provider.url(it.optString("path"),false)}
        val gallery=Gallery(id="net:"+result.getLong("id"),title=titles.optString("english").ifBlank{titles.optString("pretty","Untitled")},
            artist=tags.filter{it.type=="artist"}.joinToString(", "){it.name},group=tags.filter{it.type=="group"}.joinToString(", "){it.name},tags=tags.map{it.name},
            pages=result.optInt("num_pages"),added=0,today=0,weekly=0,monthly=0,allTime=0,palette=0,
            thumbnailUrl=provider.url(result.getJSONObject("thumbnail").getString("path"),true),
            thumbnailPath=result.getJSONObject("thumbnail").getString("path"),
            coverUrl=result.optJSONObject("cover")?.optString("path")?.let{provider.url(it,false)} ?: provider.url(result.getJSONObject("thumbnail").getString("path"),true),pageUrls=pages,live=true,tagIds=tags.map{it.id}.toSet(),language=tags.filter{it.type=="language"}.joinToString(", "){it.name})
        return ApiDetail(gallery,tags)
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
            rows+=parseList(list,provider)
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
    suspend fun languageTags():Map<Long,String>{
        val result=mutableMapOf<Long,String>()
        for(page in 1..4){
            val obj=JSONObject(request("/api/v2/tags/language",mapOf("sort" to "name","page" to page.toString(),"per_page" to "40"),auth=false))
            parseTags(obj.getJSONArray("result")).filter{it.type=="language"&&languageFlag(it.name)!=null}.forEach{result[it.id]=it.name}
            if(page>=obj.getInt("num_pages"))break
        }
        return result
    }
    suspend fun tags(query:String,sort:TagSort=TagSort.POPULAR,page:Int=1):ApiTagPage {
        // OpenAPI v2: list by type is paginated and accepts name/popular; autocomplete is prefix-only, max 50.
        if(query.isNotBlank()){
            val list=parseTags(JSONArray(request("/api/v2/tags/search",body=JSONObject().put("query",query.take(100)).put("limit",50),auth=false)))
            return ApiTagPage(list,1,list.size>=50)
        }
        val result=JSONObject(request("/api/v2/tags/tag",mapOf("sort" to sort.apiValue,"page" to page.coerceAtLeast(1).toString(),"per_page" to "40"),auth=false))
        return ApiTagPage(parseTags(result.getJSONArray("result")),result.getInt("num_pages").coerceAtLeast(1))
    }
    private fun parseList(array:JSONArray,cdn:ApiCdn):List<Gallery> = objects(array).filter{!it.optBoolean("blacklisted")}.map {
        val path=it.getString("thumbnail")
        Gallery(id="net:"+it.getLong("id"),title=it.optString("english_title","Untitled"),artist="",tags=emptyList(),
            pages=it.optInt("num_pages"),added=0,today=0,weekly=0,monthly=0,allTime=0,palette=0,thumbnailUrl=cdn.url(path,true),thumbnailPath=path,live=true,tagIds=it.optJSONArray("tag_ids")?.let { a -> (0 until a.length()).map { n -> a.getLong(n) }.toSet() } ?: emptySet())
    }
    private fun parseTags(array:JSONArray)=objects(array).map{ApiTag(it.getLong("id"),it.getString("type"),it.getString("name"),it.optInt("count"))}
    private fun strings(array:JSONArray)=(0 until array.length()).map{array.getString(it)}
    private fun objects(array:JSONArray?)=if(array==null) emptyList() else (0 until array.length()).map{array.getJSONObject(it)}
}
