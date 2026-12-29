package no.mangareader.app

/** Block wins over a favorite, including after restoring older saved data.
 * Preserve original order and identity of all unrelated tags. */
internal data class TagPreferences<T>(val favorites:List<T>,val blocked:List<T>)

internal fun <T,K> cleanFavoriteTags(favorites:List<T>,blocked:List<T>,key:(T)->K):List<T>{
    val blockedKeys=blocked.map(key).toSet()
    return favorites.filterNot{key(it) in blockedKeys}.distinctBy(key)
}

internal fun <T,K> changeFavoriteTag(favorites:List<T>,blocked:List<T>,tag:T,key:(T)->K):List<T>{
    val clean=cleanFavoriteTags(favorites,blocked,key)
    val id=key(tag)
    if(blocked.any{key(it)==id})return clean
    return if(clean.any{key(it)==id})clean.filterNot{key(it)==id}else clean+tag
}

internal fun <T,K> changeBlockedTag(favorites:List<T>,blocked:List<T>,tag:T,key:(T)->K):TagPreferences<T>{
    val id=key(tag)
    val wasBlocked=blocked.any{key(it)==id}
    // Normalize before unblock, so a legacy conflicting favorite cannot reappear.
    val clean=cleanFavoriteTags(favorites,blocked,key)
    val next=if(wasBlocked)blocked.filterNot{key(it)==id}else blocked+tag
    return TagPreferences(cleanFavoriteTags(clean,next,key),next)
}
