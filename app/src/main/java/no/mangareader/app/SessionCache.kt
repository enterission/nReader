package no.mangareader.app

/** Small memory-only LRU cache. Never shared between clients or written to disk. */
internal class SessionCache<K,V:Any>(
    private val maxEntries:Int,
    private val ttlMillis:Long,
    private val now:()->Long={System.nanoTime()/1_000_000L}
){
    init { require(maxEntries>0&&ttlMillis>0) }
    private data class Entry<V>(val value:V,val created:Long)
    private val entries=LinkedHashMap<K,Entry<V>>(maxEntries,0.75f,true)
    @Synchronized fun get(key:K):V? {
        val entry=entries[key]?:return null
        if(now()-entry.created>=ttlMillis){entries.remove(key);return null}
        return entry.value
    }
    @Synchronized fun put(key:K,value:V):V {
        entries[key]=Entry(value,now())
        while(entries.size>maxEntries)entries.remove(entries.keys.first())
        return value
    }
    @Synchronized fun remove(key:K){entries.remove(key)}
    @Synchronized fun clear(){entries.clear()}
}
