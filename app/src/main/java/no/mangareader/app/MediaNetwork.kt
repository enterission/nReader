package no.mangareader.app

import android.app.Application
import android.app.ActivityManager
import kotlinx.coroutines.Dispatchers
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import coil.disk.DiskCache
import androidx.compose.runtime.staticCompositionLocalOf
import okhttp3.Dispatcher
import okhttp3.ResponseBody
import okhttp3.MediaType
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/** Image composables leave the pipeline when the activity is hidden or locked. */
internal val LocalMediaActive=staticCompositionLocalOf{true}

/** Limit decoded HTTP transfer bytes even with chunked/gzip HTTP responses. */
internal const val MAX_MEDIA_BYTES=32L*1024*1024
internal class LimitedMediaBody(private val upstream:ResponseBody,private val limit:Long=MAX_MEDIA_BYTES):ResponseBody(){
    init{require(limit>0)}
    private val stream:BufferedSource=object:ForwardingSource(upstream.source()){
        private var consumed=0L
        override fun read(sink:Buffer,byteCount:Long):Long{
            // Request at most one byte beyond the cap so the boundary is exact.
            val n=super.read(sink,minOf(byteCount,limit-consumed+1L))
            if(n>0){consumed+=n;if(consumed>limit)throw IOException("Image exceeds size limit.")}
            return n
        }
    }.buffer()
    override fun contentType():MediaType?=upstream.contentType()
    override fun contentLength():Long=upstream.contentLength()
    override fun source():BufferedSource=stream
}
internal fun allowedMediaType(value:MediaType?):Boolean =
    value==null||value.type=="image"||(value.type=="application"&&value.subtype=="octet-stream")

/** Reject local, private and obvious special-use addresses; no DNS queries in policy tests. */
internal object MediaAddressPolicy {
    private fun publicV4(bytes: ByteArray): Boolean {
        val a=bytes[0].toInt() and 255
        val b=bytes[1].toInt() and 255
        val c=bytes[2].toInt() and 255
        return !(a==0 || a==10 || a==127 || a>=224 ||
            (a==100 && b in 64..127) || (a==169 && b==254) ||
            (a==172 && b in 16..31) || (a==192 && (b==168 || (b==0 && c in listOf(0,2)))) ||
            (a==198 && (b in 18..19 || (b==51 && c==100))) || (a==203 && b==0 && c==113))
    }
    fun permitted(address: InetAddress): Boolean {
        if(address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
            address.isSiteLocalAddress || address.isMulticastAddress)return false
        val bytes=address.address
        if(bytes.size==4)return publicV4(bytes)
        if(bytes.size!=16)return false
        val first=bytes[0].toInt() and 255
        val second=bytes[1].toInt() and 255
        // ULA, IPv6 documentation range and deprecated IPv4-compatible addresses.
        if((first and 0xfe) == 0xfc || (first==0x20 && second==0x01 && (bytes[2].toInt() and 255)==0x0d && (bytes[3].toInt() and 255)==0xb8))return false
        if(bytes.take(10).all{it==0.toByte()} && bytes[10]==(-1).toByte() && bytes[11]==(-1).toByte())
            return publicV4(bytes.copyOfRange(12,16))
        // DNS64's well-known NAT64 prefix: validate the embedded IPv4 target too.
        if(first==0 && second==0x64 && (bytes[2].toInt() and 255)==0xff && (bytes[3].toInt() and 255)==0x9b &&
            bytes.sliceArray(4..11).all{it==0.toByte()})return publicV4(bytes.copyOfRange(12,16))
        // Normal IPv6 global unicast range. No guesses about local routes.
        return (first and 0xe0) == 0x20
    }
}

/** Use at most 12% of the normal heap class and never more than 40 MiB.
 *  Visible painters and weak previews are not counted by Coil's strong cache. */
internal fun mediaMemoryBudget(heapMiB:Int):Int =
    (heapMiB.coerceAtLeast(1).toLong()*1024*1024*12/100).coerceIn(1L,40L*1024*1024).toInt()

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ReaderApplication: Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        // Use the existing app-private Coil directory (no second disk cache).
        // Keep the heap budget conservative alongside the small cover buffer.
        .memoryCache {
            val heap=(getSystemService(ACTIVITY_SERVICE) as ActivityManager).memoryClass
            MemoryCache.Builder(this).maxSizeBytes(mediaMemoryBudget(heap)).build()
        }
        // Keep fetches independent; only decoding/transformation work is bounded.
        .decoderDispatcher(Dispatchers.IO.limitedParallelism(2))
        .transformationDispatcher(Dispatchers.Default.limitedParallelism(1))
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("image_cache")).maxSizeBytes(128L*1024*1024).build() }
        .okHttpClient {
            newMediaClient()
        }
        .build()
}

/** Shared validated transport for streaming images and explicit private downloads. */
internal fun newMediaClient():OkHttpClient =
OkHttpClient.Builder()
                .dispatcher(Dispatcher().apply{maxRequests=6;maxRequestsPerHost=4})
                .followRedirects(false)
                .followSslRedirects(false)
                .callTimeout(40, TimeUnit.SECONDS)
                .dns(object:Dns{
                    override fun lookup(hostname:String):List<InetAddress>{
                        val addresses=Dns.SYSTEM.lookup(hostname)
                        if(addresses.isEmpty() || addresses.any{!MediaAddressPolicy.permitted(it)})
                            throw UnknownHostException("Media host did not resolve to permitted public addresses.")
                        return addresses
                    }
                })
                .addInterceptor { chain ->
                    val request=chain.request()
                    if(!request.url.isHttps || request.url.port!=443 ||
                        request.url.username.isNotEmpty() || request.url.password.isNotEmpty())
                        throw IOException("Invalid media origin.")
                    // Media requests never need the account's API Authorization or cookies.
                    val response=chain.proceed(request.newBuilder().removeHeader("Authorization").removeHeader("Cookie").build())
                    val body=response.body
                    if(!response.isSuccessful||body==null)return@addInterceptor response
                    if(body.contentLength()>MAX_MEDIA_BYTES||!allowedMediaType(body.contentType())){
                        response.close()
                        throw IOException("Invalid or oversized image response.")
                    }
                    val limited=LimitedMediaBody(body)
                    try{
                        // Peek common image dimensions before handing off to Coil.
                        MediaHeaderPolicy.validate(limited.source())
                        response.newBuilder().body(limited).build()
                    }catch(e:IOException){response.close();throw e}
                }
                .build()
