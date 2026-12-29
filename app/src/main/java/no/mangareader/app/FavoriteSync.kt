package no.mangareader.app

/** Baseline contains only IDs confirmed in BOTH libraries after a completed sync.
 * First sync is a union. Subsequent explicit local removals win; server removals
 * are checked individually before removing local metadata. */
internal data class FavoriteSyncPlan(
    val upload:Set<String>, val deleteRemote:Set<String>, val download:Set<String>, val checkRemoteRemoval:Set<String>
)
internal fun planFavoriteSync(local:Set<String>, remote:Set<String>, baseline:Set<String>?):FavoriteSyncPlan {
    if(baseline==null)return FavoriteSyncPlan(local-remote,emptySet(),remote-local,emptySet())
    val localRemoved=baseline-local
    return FavoriteSyncPlan((local-baseline)-remote,localRemoved.intersect(remote),
        (remote-local)-localRemoved,(baseline.intersect(local))-remote)
}
internal fun syncGalleryId(id:String):String? =
    id.takeIf{it.startsWith("net:")&&it.substringAfter(':').matches(Regex("[1-9][0-9]{0,18}"))&&it.substringAfter(':').toLongOrNull()!=null}?.substringAfter(':')
