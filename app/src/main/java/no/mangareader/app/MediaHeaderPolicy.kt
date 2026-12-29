package no.mangareader.app

import okio.BufferedSource
import java.io.IOException

/** Inspect common raster headers without decoding, copying the file, or consuming it.
 * Unknown formats still go through the byte cap and Coil's existing sampled decoder. */
internal object MediaHeaderPolicy {
    private const val MAX_SIDE=24000L
    private const val MAX_PIXELS=120_000_000L
    private const val MAX_JPEG_HEADER=512L*1024
    private fun checked(width:Long,height:Long){
        if(width !in 1..MAX_SIDE||height !in 1..MAX_SIDE||width*height>MAX_PIXELS)
            throw IOException("Image dimensions exceed the supported limit.")
    }
    private fun ByteArray.u(i:Int)=this[i].toInt() and 255
    private fun ByteArray.be32(i:Int)=(u(i).toLong() shl 24) or (u(i+1).toLong() shl 16) or (u(i+2).toLong() shl 8) or u(i+3).toLong()
    private fun ByteArray.le16(i:Int)=u(i) or (u(i+1) shl 8)
    private fun ByteArray.le24(i:Int)=u(i) or (u(i+1) shl 8) or (u(i+2) shl 16)
    private fun ByteArray.ascii(i:Int,n:Int)=String(this,i,n,Charsets.US_ASCII)
    fun validate(source:BufferedSource){
        val peek=source.peek()
        if(!peek.request(12))throw IOException("Incomplete image response.")
        val head=peek.readByteArray(12)
        when{
            head.u(0)==137&&head.ascii(1,3)=="PNG"&&head.u(4)==13&&head.u(5)==10&&head.u(6)==26&&head.u(7)==10->{
                if(head.be32(8)!=13L)throw IOException("Invalid PNG header.")
                val fields=peek.readByteArray(12)
                if(fields.ascii(0,4)!="IHDR")throw IOException("Invalid PNG header.")
                checked(fields.be32(4),fields.be32(8))
            }
            head.ascii(0,6) in listOf("GIF87a","GIF89a")->checked(head.le16(6).toLong(),head.le16(8).toLong())
            head.ascii(0,4)=="RIFF"&&head.ascii(8,4)=="WEBP"->{
                val chunk=peek.readByteArray(8)
                when(chunk.ascii(0,4)){
                    "VP8X"->{val payload=peek.readByteArray(10);checked(payload.le24(4)+1L,payload.le24(7)+1L)}
                    "VP8L"->{
                        val payload=peek.readByteArray(5)
                        if(payload.u(0)!=0x2f)throw IOException("Invalid WebP header.")
                        val width=1L+payload.u(1)+( (payload.u(2) and 0x3f) shl 8)
                        val height=1L+(payload.u(2) shr 6)+(payload.u(3) shl 2)+((payload.u(4) and 0x0f) shl 10)
                        checked(width,height)
                    }
                    "VP8 "->{
                        val payload=peek.readByteArray(10)
                        if(payload.u(3)!=0x9d||payload.u(4)!=1||payload.u(5)!=0x2a)throw IOException("Invalid WebP frame.")
                        checked((payload.le16(6) and 0x3fff).toLong(),(payload.le16(8) and 0x3fff).toLong())
                    }
                    else->Unit
                }
            }
            head.u(0)==0xff&&head.u(1)==0xd8->jpeg(source.peek())
            else->Unit
        }
    }
    private fun jpeg(p:BufferedSource){
        p.skip(2)
        var scanned=2L
        val sof=setOf(0xc0,0xc1,0xc2,0xc3,0xc5,0xc6,0xc7,0xc9,0xca,0xcb,0xcd,0xce,0xcf)
        fun byte():Int{
            if(++scanned>MAX_JPEG_HEADER)throw IOException("JPEG metadata exceeds size limit.")
            return p.readByte().toInt() and 255
        }
        fun short()=(byte() shl 8) or byte()
        while(scanned<MAX_JPEG_HEADER){
            if(byte()!=0xff)throw IOException("Invalid JPEG marker.")
            var marker=byte()
            while(marker==0xff)marker=byte()
            if(marker==0xd9||marker==0xda||marker==0)throw IOException("JPEG dimensions are missing.")
            if(marker==1||marker in 0xd0..0xd7)continue
            val length=short()
            if(length<2)throw IOException("Invalid JPEG metadata.")
            if(marker in sof){
                if(length<8)throw IOException("Invalid JPEG frame.")
                byte() // sample precision
                val height=short();val width=short()
                checked(width.toLong(),height.toLong())
                return
            }
            scanned+=length-2L
            if(scanned>MAX_JPEG_HEADER)throw IOException("JPEG metadata exceeds size limit.")
            p.skip(length-2L)
        }
        throw IOException("JPEG dimensions are missing.")
    }
}
