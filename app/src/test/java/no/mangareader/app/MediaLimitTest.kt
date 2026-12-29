package no.mangareader.app

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import okio.Buffer

class MediaLimitTest {
    @Test fun exactBoundaryAllowedAndExcessFails(){
        val type="image/webp".toMediaType()
        LimitedMediaBody(ByteArray(16).toResponseBody(type),16).use{
            assertEquals(16,it.source().readByteArray().size)
        }
        LimitedMediaBody(ByteArray(17).toResponseBody(type),16).use{
            assertTrue(runCatching{it.source().readByteArray()}.exceptionOrNull() is IOException)
        }
    }
    @Test fun rejectExplicitNonImageTypes(){
        assertTrue(allowedMediaType("image/jpeg".toMediaType()))
        assertTrue(allowedMediaType("application/octet-stream".toMediaType()))
        assertTrue(allowedMediaType(null))
        assertFalse(allowedMediaType("text/html".toMediaType()))
        assertFalse(allowedMediaType("application/json".toMediaType()))
    }
    private fun png(width:Int,height:Int)=Buffer().write(byteArrayOf(137.toByte(),80,78,71,13,10,26,10)).writeInt(13).writeUtf8("IHDR").writeInt(width).writeInt(height)
    @Test fun pngHeaderIsCheckedWithoutConsumingImage(){
        val good=png(1080,1600)
        val before=good.size
        MediaHeaderPolicy.validate(good)
        assertEquals(before,good.size)
        assertTrue(runCatching{MediaHeaderPolicy.validate(png(24001,1600))}.exceptionOrNull() is IOException)
        assertTrue(runCatching{MediaHeaderPolicy.validate(png(20000,20000))}.exceptionOrNull() is IOException)
        assertTrue(runCatching{MediaHeaderPolicy.validate(png(0,1600))}.exceptionOrNull() is IOException)
    }
    @Test fun jpegHeaderIsCheckedWithoutConsumingImage(){
        fun jpeg(width:Int,height:Int)=Buffer().writeByte(0xff).writeByte(0xd8)
            .writeByte(0xff).writeByte(0xc0).writeShort(11).writeByte(8).writeShort(height).writeShort(width).writeByte(1).writeByte(1)
        val good=jpeg(1200,1800)
        val before=good.size
        MediaHeaderPolicy.validate(good);assertEquals(before,good.size)
        assertTrue(runCatching{MediaHeaderPolicy.validate(jpeg(30000,1000))}.exceptionOrNull() is IOException)
    }
}
