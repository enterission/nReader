package no.mangareader.app

internal fun <T,K> mergePagedRows(existing:List<T>,incoming:List<T>,key:(T)->K):List<T>{
    if(incoming.isEmpty())return existing
    val seen=HashSet<K>(existing.size+incoming.size)
    existing.forEach{seen.add(key(it))}
    val additions=incoming.filter{seen.add(key(it))}
    return if(additions.isEmpty())existing else buildList(existing.size+additions.size){
        addAll(existing);addAll(additions)
    }
}

/** Per-feed index. A restored/replaced list (or cancelled result) rebuilds the index;
 * normal appends touch only incoming keys. No cap or removal of visible results. */
internal class PagedRowIndex<T,K>(private val key:(T)->K){
    private var indexed:java.lang.ref.WeakReference<List<T>>?=null
    private val seen=HashSet<K>()
    @Synchronized fun merge(existing:List<T>,incoming:List<T>):List<T>{
        if(incoming.isEmpty())return existing
        if(indexed?.get()!==existing){seen.clear();existing.forEach{seen.add(key(it))}}
        val additions=incoming.filter{seen.add(key(it))}
        val result=if(additions.isEmpty())existing else buildList(existing.size+additions.size){addAll(existing);addAll(additions)}
        indexed=java.lang.ref.WeakReference(result)
        return result
    }
    @Synchronized fun clear(){indexed=null;seen.clear()}
}

/** Each row is already encoded by the JSON library; this preserves exact escaped fields. */
internal fun joinEncodedRows(rows:List<String>):String=rows.joinToString(separator=",",prefix="[",postfix="]")
