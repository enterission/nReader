package no.mangareader.app

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/** Avoid allocating an unbounded string for a remote response. */
internal fun InputStream.readBoundedUtf8(maxBytes: Int): String {
    require(maxBytes > 0)
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (count > maxBytes - output.size()) throw IOException("Response exceeds size limit")
        output.write(buffer, 0, count)
    }
    return output.toString(Charsets.UTF_8.name())
}
