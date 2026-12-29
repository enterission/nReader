package no.mangareader.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class OfflineEntry(val detail:ApiDetail,val bytes:Long,val completedAt:Long)
internal data class OfflineProgress(val id:String,val completed:Int,val total:Int)
internal class OfflineFailure(message:String):IOException(message)

/** Explicit, one-title downloads. Never use external storage, MediaStore, a provider,
 * an export URI, a notification, or the disposable image cache. No credentials on disk. */
internal class OfflineDownloads(context:Context) {
    private val root=File(context.applicationContext.noBackupFilesDir,"offline_galleries_v1")
    private val client by lazy{newMediaClient().newBuilder().retryOnConnectionFailure(false).build()}
    companion object {
        private val gate=Mutex() // also protects a screen recreated while a download is cancelling
        @Volatile private var retryAt=0L
    }

    private fun directory(id:String):File{
        val numeric=offlineId(id)?:throw OfflineFailure("Invalid gallery ID.")
        return File(root,numeric)
    }

    suspend fun scan():List<OfflineEntry> = gate.withLock{
        withContext(Dispatchers.IO){
            if(!root.isDirectory&&!root.mkdirs())throw OfflineFailure("Private download storage is unavailable.")
            // Interrupted downloads are not published and can safely be discarded here.
            root.listFiles()?.filter{it.name.matches(Regex("[1-9][0-9]{0,18}-[0-9a-f-]{36}\\.partial"))}?.forEach{it.deleteRecursively()}
            entries()
        }
    }

    private fun entries():List<OfflineEntry> = root.listFiles().orEmpty().mapNotNull{
        if(offlineId("net:"+it.name)==null||!it.isDirectory||it.canonicalFile.parentFile!=root.canonicalFile)null
        else runCatching{read(it)}.getOrNull()
    }.sortedByDescending{it.completedAt}

    suspend fun remove(id:String) = gate.withLock{
        withContext(Dispatchers.IO){
            val dir=directory(id)
            if(dir.exists()&&!dir.deleteRecursively())throw OfflineFailure("Could not remove all downloaded files.")
        }
    }

    suspend fun download(detail:ApiDetail,onProgress:(Int,Int)->Unit):OfflineEntry = gate.withLock{
        val g=detail.gallery
        val count=g.pageUrls.size
        if(count !in 1..10000||g.pages!=count||g.pageUrls.any{it==null||!it.startsWith("https://")})
            throw OfflineFailure("Some page links are missing or invalid.")
        if(detail.tags.size>2048)throw OfflineFailure("Gallery metadata exceeds the offline limit.")
        if(SystemClock.elapsedRealtime()<retryAt)throw OfflineFailure("The image server requested a wait. Try again later.")
        val dest=directory(g.id)
        val stage=File(root,dest.name+"-"+java.util.UUID.randomUUID()+".partial")
        var committed=false
        try{
            val used=withContext(Dispatchers.IO){
                if(!root.isDirectory&&!root.mkdirs())throw OfflineFailure("Private download storage is unavailable.")
                if(dest.exists()){
                    if(runCatching{read(dest)}.isSuccess)throw OfflineFailure("This gallery is already downloaded.")
                    // An explicit retry may replace a damaged, unreadable copy; not a valid one.
                    if(!dest.deleteRecursively())throw OfflineFailure("Could not replace the damaged download.")
                }
                if(stage.exists()&&!stage.deleteRecursively())throw OfflineFailure("Could not clean the previous download.")
                if(!stage.mkdir())throw OfflineFailure("Could not create private download storage.")
                // Count every completed folder's actual usage, including invalid manifests.
                root.listFiles().orEmpty().filter{it!=stage}.sumOf{folder->folder.walkTopDown().filter{it.isFile}.sumOf{it.length()}}
            }
            val pages=JSONArray()
            var total=0L
            for(index in 0 until count){
                currentCoroutineContext().ensureActive()
                val file=File(stage,offlinePageName(index))
                val limit=withContext(Dispatchers.IO){minOf(MAX_MEDIA_BYTES,offlineBudget(total,used,root.usableSpace))}
                if(limit<=0)throw OfflineFailure("Not enough private storage for this download.")
                fetch(g.pageUrls[index]!!,file,limit)
                val (size,ratio)=withContext(Dispatchers.IO){
                    val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    BitmapFactory.decodeFile(file.absolutePath,options)
                    val w=options.outWidth;val h=options.outHeight
                    if(w !in 1..24000||h !in 1..24000||w.toLong()*h>120_000_000L)
                        throw OfflineFailure("A page could not be validated as an image.")
                    file.length() to (pageAspectRatio(w.toFloat(),h.toFloat())?:.70f)
                }
                total+=size
                pages.put(JSONObject().put("bytes",size).put("ratio",ratio.toDouble()))
                onProgress(index+1,count)
                if(index+1<count)delay(750)
            }
            currentCoroutineContext().ensureActive()
            withContext(Dispatchers.IO){
                val tags=JSONArray().apply{detail.tags.forEach{t->put(JSONObject().put("id",t.id).put("type",t.type).put("name",t.name).put("count",t.count))}}
                val manifest=JSONObject().put("version",1).put("id",g.id).put("title",g.title)
                    .put("thumbnail",g.thumbnailPath).put("tags",tags).put("pages",pages)
                    .put("completed_at",System.currentTimeMillis()).toString().toByteArray(Charsets.UTF_8)
                if(manifest.size>OFFLINE_MANIFEST_LIMIT||root.usableSpace-OFFLINE_FREE_RESERVE<manifest.size||used+total+manifest.size>OFFLINE_TOTAL_LIMIT)
                    throw OfflineFailure("Not enough private storage for metadata.")
                FileOutputStream(File(stage,"manifest.json")).use{it.write(manifest);it.fd.sync()}
                // Same-filesystem rename; the final name appears only after all pages and metadata exist.
                read(stage,g.id)
                currentCoroutineContext().ensureActive()
                if(dest.exists()||!stage.renameTo(dest))throw OfflineFailure("Could not finish the download.")
                committed=true
                read(dest)
            }
        }finally{
            if(!committed)withContext(NonCancellable+Dispatchers.IO){stage.deleteRecursively()}
        }
    }

    private fun read(dir:File,expectedId:String="net:"+dir.name):OfflineEntry{
        val manifest=File(dir,"manifest.json")
        require(manifest.isFile&&manifest.length() in 1..OFFLINE_MANIFEST_LIMIT)
        val obj=JSONObject(manifest.readText(Charsets.UTF_8))
        val id=obj.getString("id")
        require(obj.getInt("version")==1&&offlineId(id)!=null&&id==expectedId)
        val title=obj.getString("title")
        require(title.isNotBlank()&&title.length<=2048&&title.none{it.isISOControl()})
        val tagsArray=obj.getJSONArray("tags")
        require(tagsArray.length()<=2048)
        val tags=(0 until tagsArray.length()).map{
            val t=tagsArray.getJSONObject(it)
            ApiTag(t.getLong("id"),t.getString("type"),t.getString("name"),t.optInt("count")).also{tag->
                require(tag.id>0&&tag.type.length<=32&&tag.type.matches(Regex("[a-zA-Z_]+"))&&tag.name.isNotBlank()&&tag.name.length<=256&&tag.name.none{it.isISOControl()})
            }
        }
        val pageArray=obj.getJSONArray("pages")
        require(pageArray.length() in 1..10000)
        var bytes=0L
        val urls=ArrayList<String>(pageArray.length())
        val ratios=ArrayList<Float?>(pageArray.length())
        for(i in 0 until pageArray.length()){
            val file=File(dir,offlinePageName(i))
            val row=pageArray.getJSONObject(i)
            val length=row.getLong("bytes")
            require(file.isFile&&file.canonicalFile.parentFile==dir.canonicalFile&&length in 1..MAX_MEDIA_BYTES&&file.length()==length)
            bytes+=length
            require(bytes<=OFFLINE_GALLERY_LIMIT)
            val ratio=row.getDouble("ratio").toFloat()
            require(ratio.isFinite()&&ratio in .12f..8f)
            ratios.add(ratio)
            urls.add(Uri.fromFile(file).toString())
        }
        val thumb=obj.optString("thumbnail").take(4096)
        fun names(type:String)=tags.filter{it.type==type}.joinToString(", "){it.name}
        val gallery=Gallery(id,title,names("artist"),tags.map{it.name},urls.size,0,0,0,0,0,0,
            thumbnailUrl=urls.first(),thumbnailPath=thumb,coverUrl=urls.first(),pageUrls=urls,live=true,
            tagIds=tags.map{it.id}.toSet(),language=names("language"),group=names("group"),pageRatios=ratios)
        return OfflineEntry(ApiDetail(gallery,tags),bytes+manifest.length(),obj.getLong("completed_at"))
    }

    private suspend fun fetch(url:String,file:File,limit:Long):Unit=suspendCancellableCoroutine{continuation->
        val call=client.newCall(Request.Builder().url(url).header("Accept","image/*, application/octet-stream").build())
        continuation.invokeOnCancellation{call.cancel()}
        call.enqueue(object:Callback{
            override fun onFailure(call:Call,e:IOException){
                if(continuation.isActive)continuation.resumeWithException(OfflineFailure("A page could not be downloaded. Try again when connected."))
            }
            override fun onResponse(call:Call,response:Response){
                try{
                    response.use{
                        if(it.code==429||it.code==503){
                            val value=it.header("Retry-After")
                            val seconds=value?.toLongOrNull()?.coerceAtLeast(0)
                                ?:runCatching{(ZonedDateTime.parse(value.orEmpty(),DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-System.currentTimeMillis()).coerceAtLeast(0)/1000}.getOrDefault(60L)
                            val now=SystemClock.elapsedRealtime()
                            val wait=seconds.coerceAtLeast(30).coerceAtMost((Long.MAX_VALUE-now)/1000)
                            retryAt=now+wait*1000
                            throw OfflineFailure("The image server requested a wait. Try again later.")
                        }
                        if(!it.isSuccessful)throw OfflineFailure("The image server refused the download. No partial gallery kept.")
                        val body=it.body?:throw OfflineFailure("An image response was empty.")
                        if(body.contentLength()>limit)throw OfflineFailure("Download size or storage limit reached.")
                        var length=0L
                        FileOutputStream(file).use{out->
                            body.byteStream().use{input->
                                val buffer=ByteArray(64*1024)
                                while(true){
                                    if(!continuation.isActive)throw IOException("Cancelled")
                                    val n=input.read(buffer)
                                    if(n<0)break
                                    length+=n
                                    if(length>limit)throw OfflineFailure("Download size or storage limit reached.")
                                    out.write(buffer,0,n)
                                }
                            }
                            if(length<=0)throw OfflineFailure("An image response was empty.")
                            out.fd.sync()
                        }
                    }
                    if(continuation.isActive)continuation.resume(Unit)
                }catch(e:Exception){
                    if(continuation.isActive)continuation.resumeWithException(if(e is OfflineFailure)e else OfflineFailure("Could not save a page. Check connection and storage."))
                }
            }
        })
    }
}
