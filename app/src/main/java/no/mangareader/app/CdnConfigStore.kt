package no.mangareader.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal const val CDN_CACHE_TTL_MS=5*60_000L
internal fun cdnCacheRemaining(received:Long,now:Long):Long?{
    if(received<=0L||now<received)return null
    val age=now-received
    return (CDN_CACHE_TTL_MS-age).takeIf{it>0L}
}
internal class CdnConfigStore(context:Context){
    private val prefs=context.getSharedPreferences("reader_cdn_cache_v1",Context.MODE_PRIVATE)
    private fun safeServers(rows:List<String>)=rows.filter{it.length<=768&&validatedMediaBase(it)!=null}.take(24)
    fun load():Pair<ApiCdn,Long>?=runCatching{
        val raw=prefs.getString("config",null)?:return@runCatching null
        require(raw.length<=48_000)
        val obj=JSONObject(raw)
        val remaining=cdnCacheRemaining(obj.getLong("received"),System.currentTimeMillis())?:return@runCatching null
        fun servers(key:String):List<String>{
            val a=obj.getJSONArray(key);require(a.length() in 1..24)
            return safeServers((0 until a.length()).map{a.getString(it)})
        }
        val cdn=ApiCdn(servers("images"),servers("thumbs"))
        if(cdn.usable)cdn to remaining else null
    }.getOrNull()
    fun save(cdn:ApiCdn){
        // An invalid/missing optional cache must never block an otherwise valid response.
        runCatching{
            val images=safeServers(cdn.images);val thumbs=safeServers(cdn.thumbs)
            if(images.isEmpty()||thumbs.isEmpty())return
            val raw=JSONObject().put("received",System.currentTimeMillis()).put("images",JSONArray(images)).put("thumbs",JSONArray(thumbs)).toString()
            if(raw.length<=48_000)prefs.edit().putString("config",raw).apply()
        }
    }
}
