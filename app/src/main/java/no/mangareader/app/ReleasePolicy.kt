package no.mangareader.app

/** Only numeric stable release tags and the build-time official repository are trusted. */
internal object ReleasePolicy {
    const val APK_ASSET_NAME="nReader.apk"
    fun validApkAsset(name:String,state:String,size:Long)=name==APK_ASSET_NAME&&state=="uploaded"&&size>0L
    private val tagPattern = Regex("[vV]?(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})(?:\\.(0|[1-9][0-9]{0,8}))?")
    private val repoPattern = Regex("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}")
    fun validRepository(repo: String) = repoPattern.matches(repo) && repo.substringAfter('/') !in listOf(".", "..")

    private fun parts(tag: String): List<Int>? {
        val match = tagPattern.matchEntire(tag) ?: return null
        return (1..3).map { match.groupValues[it].ifEmpty { "0" }.toInt() }
    }

    fun isNewer(installed: String, tag: String): Boolean {
        val current = parts(installed) ?: return false
        val candidate = parts(tag) ?: return false
        for (i in current.indices) if (candidate[i] != current[i]) return candidate[i] > current[i]
        return false
    }

    fun validTag(tag: String) = parts(tag) != null

    fun apiUrl(repo: String): String? =
        if (validRepository(repo)) "https://api.github.com/repos/$repo/releases/latest" else null

    fun releaseUrl(repo: String, tag: String): String? =
        if (validRepository(repo) && validTag(tag)) "https://github.com/$repo/releases/tag/$tag" else null
}
