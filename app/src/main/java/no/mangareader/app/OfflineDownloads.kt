package no.mangareader.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.util.AtomicFile
import java.security.MessageDigest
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
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class OfflineEntry(val detail:ApiDetail,val bytes:Long,val completedAt:Long){
    fun asIndex():OfflineEntry=copy(detail=detail.copy(gallery=detail.gallery.copy(pageUrls=emptyList(),pageRatios=emptyList())))
}
internal data class OfflineProgress(val id:String,val completed:Int,val total:Int)
internal data class OfflineUsage(val completeBytes:Long,val incompleteBytes:Long,val incompleteCount:Int)
internal class OfflineFailure(message:String):IOException(message)

/** Explicit, one-title downloads. Never use external storage, MediaStore, a provider,
 * an export URI, or the disposable image cache. No credentials on disk. The service
 * notification contains no gallery information. */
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

    suspend fun scan():List<OfflineEntry> = withContext(Dispatchers.IO){
        if(!root.isDirectory&&!root.mkdirs()&&!root.isDirectory)throw OfflineFailure("Private download storage is unavailable.")
        // Scan only completed directories; interrupted stages are handled by explicit cleanup.
        val owner=currentCoroutineContext()
        entries{owner.ensureActive()}
    }

    /** Inspect only known app-private directory formats. Never traverse arbitrary paths or delete a completed gallery. */
    private fun partialDirectory(file:File):Boolean = isOfflinePartialName(file.name)&&file.isDirectory&&
        runCatching{file.canonicalFile.parentFile==root.canonicalFile&&file.canonicalFile.name==file.name}.getOrDefault(false)

    suspend fun storageUsage():OfflineUsage=withContext(Dispatchers.IO){
        var complete=0L;var incomplete=0L;var partialCount=0
        root.listFiles().orEmpty().forEach{dir->
            if(!dir.isDirectory||dir.canonicalFile.parentFile!=root.canonicalFile||dir.canonicalFile.name!=dir.name)return@forEach
            val partial=partialDirectory(dir)
            if(partial||offlineId("net:"+dir.name)!=null){
                val bytes=dir.listFiles().orEmpty().filter{it.isFile&&it.canonicalFile.parentFile==dir.canonicalFile}.sumOf{it.length()}
                if(partial){incomplete+=bytes;partialCount++}else complete+=bytes
            }
        }
        OfflineUsage(complete,incomplete,partialCount)
    }

    /** An active download owns the gate. Cleanup never waits behind it and never touches completed files. */
    suspend fun clearIncomplete():Boolean{
        if(!gate.tryLock())return false
        try{return withContext(Dispatchers.IO){
            root.listFiles().orEmpty().filter(::partialDirectory).map{dir->
                // Resume/legacy stages contain flat files only. Refuse unexpected nested directories
                // and symlinks instead of following them or touching any other storage.
                val children=dir.listFiles()?:return@map false
                if(children.any{!it.isFile||it.canonicalFile.parentFile!=dir.canonicalFile||it.canonicalFile.name!=it.name})false
                else children.map{it.delete()}.all{it}&&dir.delete()
            }.all{it}
        }}finally{gate.unlock()}
    }

    private fun stageFor(id:String)=File(root,directory(id).name+".resume")

    suspend fun discardPartial(id:String)=gate.withLock{
        withContext(Dispatchers.IO){val stage=stageFor(id);if(stage.exists())stage.deleteRecursively()}
    }

    private fun fingerprint(urls:List<String?>):String{
        val digest=MessageDigest.getInstance("SHA-256")
        urls.forEach{url->digest.update(url.orEmpty().toByteArray(Charsets.UTF_8));digest.update(0.toByte())}
        return digest.digest().joinToString(""){byte->"%02x".format(byte.toInt() and 255)}
    }

    private fun checkpoint(stage:File,signature:String,pages:JSONArray){
        val data=JSONObject().put("version",1).put("signature",signature).put("pages",pages).toString().toByteArray(Charsets.UTF_8)
        if(data.size>OFFLINE_MANIFEST_LIMIT)throw OfflineFailure("Download metadata exceeds the private storage limit.")
        val atomic=AtomicFile(File(stage,"resume.json"))
        val output=atomic.startWrite()
        try{output.write(data);atomic.finishWrite(output)}
        catch(e:Exception){atomic.failWrite(output);throw e}
    }

    private fun validatedRatio(file:File):Float{
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeFile(file.absolutePath,options)
        val w=options.outWidth;val h=options.outHeight
        if(w !in 1..24000||h !in 1..24000||w.toLong()*h>120_000_000L)
            throw OfflineFailure("A page could not be validated as an image.")
        return pageAspectRatio(w.toFloat(),h.toFloat())?:.70f
    }

    private fun resumePages(stage:File,signature:String,count:Int):JSONArray{
        val file=File(stage,"resume.json")
        val saved=runCatching{
            val atomic=AtomicFile(file)
            val raw=atomic.readFully()
            require(raw.size.toLong() in 1..OFFLINE_MANIFEST_LIMIT)
            val obj=JSONObject(raw.toString(Charsets.UTF_8))
            require(obj.getInt("version")==1&&obj.getString("signature")==signature)
            obj.getJSONArray("pages").also{require(it.length()<=count)}
        }.getOrNull()
        val verified=JSONArray()
        var total=0L
        if(saved!=null){
            for(i in 0 until saved.length()){
                val image=File(stage,offlinePageName(i))
                val row=runCatching{
                    val expected=saved.getJSONObject(i).getLong("bytes")
                    require(image.isFile&&image.canonicalFile.parentFile==stage.canonicalFile&&image.length()==expected&&expected in 1..MAX_MEDIA_BYTES)
                    require(total+expected<=OFFLINE_GALLERY_LIMIT)
                    JSONObject().put("bytes",expected).put("ratio",validatedRatio(image).toDouble())
                }.getOrNull()?:break
                total+=row.getLong("bytes");verified.put(row)
            }
        }
        // Delete only uncommitted bytes/orphan checkpoint files; retain validated prefix.
        val keep=(0 until verified.length()).map(::offlinePageName).toSet()
        stage.listFiles().orEmpty().filter{it.name !in keep&&it.name!="resume.json"}.forEach{
            if(!it.deleteRecursively())throw OfflineFailure("Could not clean an interrupted download.")
        }
        checkpoint(stage,signature,verified)
        return verified
    }

    private fun completedDirectory(dir:File):Boolean=offlineId("net:"+dir.name)!=null&&dir.isDirectory&&
        dir.canonicalFile.parentFile==root.canonicalFile&&dir.canonicalFile.name==dir.name
    private fun entries(checkActive:()->Unit):List<OfflineEntry> = root.listFiles().orEmpty().mapNotNull{
        checkActive()
        if(!completedDirectory(it))null
        else try{read(it,indexOnly=true,checkActive=checkActive)}catch(e:CancellationException){throw e}catch(_:Exception){null}
    }.sortedByDescending{it.completedAt}

    /** Validate a selected completed title independently of a potentially large full scan. */
    suspend fun findCompleted(id:String):OfflineEntry?=withContext(Dispatchers.IO){
        val owner=currentCoroutineContext()
        val dir=directory(id)
        if(!completedDirectory(dir))null
        else try{read(dir,id){owner.ensureActive()}}catch(e:CancellationException){throw e}catch(_:Exception){null}
    }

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
        val stage=stageFor(g.id)
        val signature=fingerprint(g.pageUrls)
        val (used,pages)=withContext(Dispatchers.IO){
            if(!root.isDirectory&&!root.mkdirs()&&!root.isDirectory)throw OfflineFailure("Private download storage is unavailable.")
            if(dest.exists()){
                if(runCatching{read(dest)}.isSuccess)throw OfflineFailure("This gallery is already downloaded.")
                if(!dest.deleteRecursively())throw OfflineFailure("Could not replace the damaged download.")
            }
            // Expire incomplete downloads after 7 days; complete offline libraries are never touched.
            val expiration=System.currentTimeMillis()-7L*24*60*60*1000
            root.listFiles().orEmpty().filter{it!=stage&&it.name.matches(Regex("[1-9][0-9]{0,18}\\.resume"))&&it.lastModified()<expiration}
                .forEach{it.deleteRecursively()}
            if(stage.exists()&&!stage.isDirectory)throw OfflineFailure("Private download storage is unavailable.")
            if(!stage.isDirectory&&!stage.mkdir())throw OfflineFailure("Could not create private download storage.")
            val otherBytes=root.listFiles().orEmpty().filter{it!=stage}.sumOf{folder->folder.walkTopDown().filter{it.isFile}.sumOf{it.length()}}
            otherBytes to resumePages(stage,signature,count)
        }
        var total=(0 until pages.length()).sumOf{pages.getJSONObject(it).getLong("bytes")}
        onProgress(pages.length(),count)
        for(index in pages.length() until count){
            currentCoroutineContext().ensureActive()
            val file=File(stage,offlinePageName(index))
            val temp=File(stage,"page-"+java.util.UUID.randomUUID()+".tmp")
            try{
                val limit=withContext(Dispatchers.IO){minOf(MAX_MEDIA_BYTES,offlineBudget(total,used,root.usableSpace))}
                if(limit<=0)throw OfflineFailure("Not enough private storage for this download.")
                fetch(g.pageUrls[index]!!,temp,limit)
                val (size,ratio)=withContext(Dispatchers.IO){
                    val ratio=validatedRatio(temp)
                    if(file.exists()&&!file.delete())throw OfflineFailure("Could not replace an incomplete page.")
                    if(!temp.renameTo(file))throw OfflineFailure("Could not save a validated page.")
                    file.length() to ratio
                }
                total+=size;pages.put(JSONObject().put("bytes",size).put("ratio",ratio.toDouble()))
                withContext(Dispatchers.IO){checkpoint(stage,signature,pages)}
                onProgress(index+1,count)
            }finally{withContext(NonCancellable+Dispatchers.IO){temp.delete()}}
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
            read(stage,g.id)
            currentCoroutineContext().ensureActive()
            // Completion is published only by a same-filesystem rename. v0.26 format unchanged.
            if(dest.exists()||!stage.renameTo(dest))throw OfflineFailure("Could not finish the download.")
            AtomicFile(File(dest,"resume.json")).delete()
            read(dest)
        }
    }

    private fun read(dir:File,expectedId:String="net:"+dir.name,indexOnly:Boolean=false,checkActive:()->Unit={}):OfflineEntry{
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
        val urls=ArrayList<String>(if(indexOnly)0 else pageArray.length())
        val ratios=ArrayList<Float?>(if(indexOnly)0 else pageArray.length())
        var firstUrl:String?=null
        val canonicalDir=dir.canonicalFile
        for(i in 0 until pageArray.length()){
            checkActive()
            val file=File(dir,offlinePageName(i))
            val row=pageArray.getJSONObject(i)
            val length=row.getLong("bytes")
            require(file.isFile&&file.canonicalFile.parentFile==canonicalDir&&length in 1..MAX_MEDIA_BYTES&&file.length()==length)
            bytes+=length
            require(bytes<=OFFLINE_GALLERY_LIMIT)
            val ratio=row.getDouble("ratio").toFloat()
            require(ratio.isFinite()&&ratio in .12f..8f)
            if(i==0)firstUrl=Uri.fromFile(file).toString()
            if(!indexOnly){
                ratios.add(ratio)
                urls.add(if(i==0)requireNotNull(firstUrl)else Uri.fromFile(file).toString())
            }
        }
        val thumb=obj.optString("thumbnail").take(4096)
        fun names(type:String)=tags.filter{it.type==type}.joinToString(", "){it.name}
        val gallery=Gallery(id,title,names("artist"),tags.map{it.name},pageArray.length(),0,0,0,0,0,0,
            thumbnailUrl=firstUrl,thumbnailPath=thumb,coverUrl=firstUrl,pageUrls=urls,live=true,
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
                            retryAt=maxOf(retryAt,retryDeadline(it.header("Retry-After"),SystemClock.elapsedRealtime(),System.currentTimeMillis()))
                            throw OfflineFailure("The image server requested a wait. Try again later.")
                        }
                        if(!it.isSuccessful)throw OfflineFailure("The image server refused the download. Retry when permitted.")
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
