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
