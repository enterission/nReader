package no.mangareader.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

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

class ReaderApplication: Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient {
            OkHttpClient.Builder()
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
                    chain.proceed(request.newBuilder().removeHeader("Authorization").removeHeader("Cookie").build())
                }
                .build()
        }
        .build()
}
