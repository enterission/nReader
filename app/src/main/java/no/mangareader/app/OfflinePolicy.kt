package no.mangareader.app

internal const val OFFLINE_GALLERY_LIMIT=1024L*1024*1024
internal const val OFFLINE_TOTAL_LIMIT=4L*OFFLINE_GALLERY_LIMIT
internal const val OFFLINE_FREE_RESERVE=100L*1024*1024
internal const val OFFLINE_MANIFEST_LIMIT=1024L*1024

internal fun offlineId(id:String):String?=id.takeIf{it.startsWith("net:")}?.removePrefix("net:")
    ?.takeIf{it.matches(Regex("[1-9][0-9]{0,18}"))&&it.toLongOrNull()!=null}
internal fun offlinePageName(index:Int):String{
    require(index in 0 until 10000)
    return "page-"+(index+1).toString().padStart(5,'0')+".img"
}
internal fun offlineBudget(bytes:Long,alreadyDownloaded:Long,available:Long):Long =
    minOf(OFFLINE_GALLERY_LIMIT-bytes,OFFLINE_TOTAL_LIMIT-alreadyDownloaded-bytes,available-OFFLINE_FREE_RESERVE).coerceAtLeast(0)

/** Only explicitly recognized staging directories are eligible for incomplete cleanup. */
internal fun isOfflinePartialName(name:String):Boolean = name.matches(Regex("[1-9][0-9]{0,18}\\.resume")) ||
    name.matches(Regex("[1-9][0-9]{0,18}-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.partial"))
