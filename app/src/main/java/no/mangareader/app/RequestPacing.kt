package no.mangareader.app

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** A conservative per-client search budget. Cached results don't consume a slot.
 * A denied slot never triggers an automatic network retry. */
internal class RequestWindow(private val limit:Int,private val spanMs:Long=60_000L){
    private val starts=ArrayDeque<Long>()
    init{require(limit>0&&spanMs>0)}
    @Synchronized fun reserve(now:Long):Long{
        while(starts.isNotEmpty()&&now-starts.first()>=spanMs)starts.removeFirst()
        if(starts.size>=limit)return (spanMs-(now-starts.first())).coerceAtLeast(1L)
        starts.addLast(now)
        return 0L
    }
}

/** Retry-After can be delta-seconds or an HTTP date. Round up, never shorten
 * a server-supplied delay, and saturate safely instead of overflowing. */
internal fun retryDeadline(value:String?,elapsed:Long,wall:Long):Long{
    val raw=value?.trim()
    val seconds=raw?.toLongOrNull()?.coerceAtLeast(0L)
        ?:if(raw!=null&&raw.isNotEmpty()&&raw.all{it in '0'..'9'})Long.MAX_VALUE
        else runCatching{
            val target=ZonedDateTime.parse(raw.orEmpty(),DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
            val ms=(target-wall).coerceAtLeast(0L)
            ms/1000L+if(ms%1000L==0L)0L else 1L
        }.getOrDefault(60L)
    return elapsed+seconds.coerceAtLeast(30L).coerceAtMost((Long.MAX_VALUE-elapsed)/1000L)*1000L
}
