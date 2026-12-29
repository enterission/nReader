package no.mangareader.app
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking

class LiveApiTest {
    @Test fun guestAuthenticationAndAccountGating(){
        assertFalse(LiveApi().hasApiKey)
        assertTrue(LiveApi("fictional-test-key").hasApiKey)
        assertNull(apiAuthorization(null,true))
        assertNull(apiAuthorization(null,false))
        assertNull(apiAuthorization("fictional-test-key",false))
        assertEquals("Key fictional-test-key",apiAuthorization("fictional-test-key",true))
        val guest=LiveApi()
        runBlocking {
            val actions:List<suspend ()->Unit> = listOf(
                { guest.favoriteAccountId(); Unit },
                { guest.favoriteSnapshot{_,_->}; Unit },
                { guest.checkFavorite("net:42"); Unit },
                { guest.setFavorite("net:42",true) },
                { guest.setFavorite("net:42",false) }
            )
            for(action in actions){
                val error=runCatching{action()}.exceptionOrNull()
                assertTrue(error is ApiException)
                assertTrue(error?.message.orEmpty().contains("Connect your own API key"))
            }
        }
    }
    @Test fun pathsAreUsedAsReturned(){
        val cdn=ApiCdn(listOf("https://images.example.invalid/"),listOf("thumbs.example.invalid"))
        assertEquals("https://images.example.invalid/media/exact-01.webp",cdn.url("/media/exact-01.webp",false))
        assertEquals("https://thumbs.example.invalid/media/thumb.webp",cdn.url("media/thumb.webp",true))
        assertNull(cdn.url("https://example.invalid/other",true))
        assertNull(cdn.url("../not-returned",false))
    }
    @Test fun unsafeMediaPathsAndHostsAreRejected(){
        val cdn=ApiCdn(listOf("https://images.example.invalid"),emptyList())
        for(path in listOf("//evil.example/a","%2e%2e/a","a/%252e%252e/b","a%2fb","a%5cb","a?token=x","a#x","a/./b","a\\b"))
            assertNull(path,cdn.url(path,false))
        for(host in listOf("http://images.example.invalid","https://user@images.example.invalid","https://127.0.0.1","https://localhost","https://test.local","https://images.example.invalid:444"))
            assertNull(host, ApiCdn(listOf(host),emptyList()).url("/media/001.webp",false))
    }
    @Test fun credentialHeaderValidation(){
        assertTrue(validApiKey("example-only-key"))
        for(key in listOf("", "bad key", "test\r\nextra", "test\u0000", "x".repeat(2049)))
            assertFalse(validApiKey(key))
        assertEquals("exampletest",safeContact("example\r\ntest"))
    }
    @Test fun typedSearchTerm(){
        assertEquals("tag:\"full color\"",ApiTag(1,"tag","full color",5).term())
        assertEquals("artist:\"A. Mori\"",ApiTag(2,"artist","A. Mori",1).term())
    }
    @Test fun todayUsesPaginatedRanking(){
        val (path,params)=catalogRequest(Feed.TODAY,"",2)
        assertEquals("/api/v2/search",path)
        assertEquals("popular-today",params["sort"])
        assertEquals("2",params["page"])
        assertEquals("pages:>0",params["query"])
        assertEquals("/api/v2/galleries",catalogRequest(Feed.LATEST,"",1).first)
    }
}
