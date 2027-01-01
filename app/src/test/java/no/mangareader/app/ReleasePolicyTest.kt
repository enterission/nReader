package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

class ReleasePolicyTest {
    @Test fun onlyNewPublishedApkName() {
        assertTrue(ReleasePolicy.validApkAsset("nReader.apk","uploaded",1024L))
        for(name in listOf("MangaReader.apk","app-debug.apk","nreader.apk","nReader.apk.zip","../nReader.apk"))
            assertFalse(ReleasePolicy.validApkAsset(name,"uploaded",1024L))
        assertFalse(ReleasePolicy.validApkAsset("nReader.apk","new",1024L))
        assertFalse(ReleasePolicy.validApkAsset("nReader.apk","uploaded",0L))
    }
    @Test fun numericVersionsNotLexical() {
        assertTrue(ReleasePolicy.isNewer("0.9","v0.10"))
        assertTrue(ReleasePolicy.isNewer("0.11","v0.12"))
        assertTrue(ReleasePolicy.isNewer("0.11","v0.11.1"))
        assertTrue(ReleasePolicy.isNewer("0.11.2","v1.0"))
        assertFalse(ReleasePolicy.isNewer("0.11","v0.10"))
        assertFalse(ReleasePolicy.isNewer("0.11","v0.11.0"))
        assertFalse(ReleasePolicy.isNewer("0.11.1","v0.11"))
        assertFalse(ReleasePolicy.isNewer("0.11","v0.12-beta"))
        assertFalse(ReleasePolicy.isNewer("0.11","v0.999999999999999999"))
    }
    @Test fun stablePrefixMayUseEitherCaseWithoutRewritingTheTag(){
        for(tag in listOf("v0.44","V0.44","0.44")){
            assertTrue(ReleasePolicy.validTag(tag))
            assertTrue(ReleasePolicy.isNewer("0.43",tag))
            assertFalse(ReleasePolicy.isNewer("0.44",tag))
        }
        assertEquals("https://github.com/owner/repo/releases/tag/V0.44",ReleasePolicy.releaseUrl("owner/repo","V0.44"))
        assertFalse(ReleasePolicy.validTag("V0.44-beta"))
    }
    @Test fun onlyOfficialRepositoryAndSafeTags() {
        val repo = "Example-Owner/MangaReader"
        assertEquals("https://api.github.com/repos/$repo/releases/latest", ReleasePolicy.apiUrl(repo))
        assertEquals("https://github.com/$repo/releases/tag/v0.12", ReleasePolicy.releaseUrl(repo,"v0.12"))
        for (bad in listOf("", "https://github.com/$repo", "owner/../evil", "owner/..", "owner/repo?x=y",
            "owner/repo#bad","owner/repo@evil.com","owner/repo%2fother")) {
            assertNull(ReleasePolicy.apiUrl(bad))
        }
        for (bad in listOf("v0.12-rc1", "../v0.12", "v0.12#x", "v0.12/evil", "v0.12?x=y")) {
            assertNull(ReleasePolicy.releaseUrl(repo,bad))
        }
    }
    @Test fun boundedResponseAcceptsExactLimit() {
        assertEquals("test", ByteArrayInputStream("test".toByteArray()).readBoundedUtf8(4))
    }
    @Test(expected = IOException::class) fun responseOverLimitIsRejected() {
        ByteArrayInputStream("oversize".toByteArray()).readBoundedUtf8(4)
    }
    @Test fun confirmedNoticeSurvivesFailedOrCheckingRefresh(){
        val release=AppRelease("v0.36","Notes","https://github.com/owner/repo/releases/tag/v0.36",true)
        assertEquals(release,retainedRelease(null,UpdateResult.Available(release)))
        assertEquals(release,retainedRelease(release,UpdateResult.Checking))
        assertEquals(release,retainedRelease(release,UpdateResult.Failed("Offline")))
        assertNull(retainedRelease(release,UpdateResult.Latest))
        assertNull(retainedRelease(release,UpdateResult.Unconfigured))
    }
}
