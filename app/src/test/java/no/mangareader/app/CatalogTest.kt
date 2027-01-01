package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    @Test fun tagRegisterInitials(){
        assertEquals("A",tagSectionInitial("adventure"))
        assertEquals("F",tagSectionInitial(" Fantasy"))
        assertEquals("#",tagSectionInitial("42"))
        assertEquals("#",tagSectionInitial(""))
    }

    @Test fun stickyTagSectionsPreserveOrderAndKeepHeadersStable(){
        val values=listOf("42","adventure","artbook","blue","猫","fantasy","冬")
        val groups=tagSectionRuns(values){it}
        assertEquals(listOf("#","A","B","#","F","#"),groups.map{it.first})
        assertEquals(values,groups.flatMap{it.second})
        assertEquals(listOf("adventure","artbook"),groups[1].second)
        assertTrue(tagSectionRuns(emptyList<String>()){it}.isEmpty())
        val loaded=listOf("adventure","blue")
        val appended=tagSectionRuns(loaded+"blue sky"){it}
        assertEquals(loaded,appended.map{it.second.first()})
        assertEquals(listOf("blue","blue sky"),appended.last().second)
    }

    private val catalog = DemoSource.catalog()
    @Test fun tagIndexSortAndPrefix() {
        val counts=mapOf("fantasy" to 3,"adventure" to 5,"action" to 1)
        assertEquals(listOf("adventure","fantasy","action"),sortDemoTags(counts,"","All",TagSort.POPULAR).map{it.key})
        assertEquals(listOf("action","adventure","fantasy"),sortDemoTags(counts,"","All",TagSort.NAME).map{it.key})
        assertEquals(listOf("action","adventure"),sortDemoTags(counts,"","A",TagSort.NAME).map{it.key})
        assertEquals("a",tagPrefix("","A"))
        assertEquals("fan",tagPrefix(" fan ","All"))
        assertTrue(matchesTagPrefix("Fantasy","fan","F"))
        assertFalse(matchesTagPrefix("Fantasy","fan","A"))
    }
    @Test fun artistAndGroupSearch() {
        assertEquals(listOf("01","07"),catalog.searchCatalog("Mori",SearchMode.ARTIST,CatalogFilters(),emptyMap()).map{it.id})
        assertEquals(listOf("01","04","07","10"),catalog.searchCatalog("Lantern Studio",SearchMode.GROUP,CatalogFilters(),emptyMap()).map{it.id})
        assertEquals(listOf("01"),catalog.searchCatalog("Mori",SearchMode.ARTIST,CatalogFilters(),emptyMap(),setOf("fantasy"),setOf("mystery")).map{it.id})
        assertEquals("artist:\"A. Mori\"",searchKeyword(SearchMode.ARTIST," A. Mori "))
        assertEquals("group:\"Lantern Studio\"",searchKeyword(SearchMode.GROUP,"Lantern Studio"))
        assertEquals("tag:\"full color\"",searchKeyword(SearchMode.TAGS,"full color"))
    }
    @Test fun favoriteSortModes(){
        val saved=listOf(catalog[1],catalog[0],catalog[6])
        assertEquals(saved,sortFavorites(saved,FavoriteSort.RECENT,emptyList()))
        assertEquals(saved.sortedBy{it.title.lowercase()},sortFavorites(saved,FavoriteSort.ALPHA,emptyList()))
        assertEquals(saved.sortedBy{it.pages},sortFavorites(saved,FavoriteSort.PAGES,emptyList()))
        assertEquals(listOf("07","01","02"),sortFavorites(saved,FavoriteSort.READ,listOf("07","01")).map{it.id})
    }
    @Test fun feedLabelsMatchApprovedRankingTabs() {
        assertEquals(listOf("Today","Weekly","Monthly","All time","Latest"),Feed.entries.map{it.tabLabel})
        assertEquals("Weekly",Feed.WEEKLY.label)
    }
    @Test fun rankingChangesWithPeriod() {
        assertEquals("01",catalog.ranked(Feed.TODAY).first().id)
        assertEquals("02",catalog.ranked(Feed.WEEKLY).first().id)
        assertEquals("04",catalog.ranked(Feed.MONTHLY).first().id)
        assertEquals("10",catalog.ranked(Feed.ALL_TIME).first().id)
    }
    @Test fun explicitTagTerms() {
        assertEquals(listOf("fantasy","full color"),tagTerms("tag:Fantasy -tag:\"full color\" rain tag:fantasy"))
    }
    @Test fun tagsAndExclusions() {
        assertTrue(catalog.filtered("tag:fantasy -tag:\"full color\"").map { it.id }.toSet() == setOf("03","07"))
        assertTrue(catalog.filtered("rain").map { it.id } == listOf("04"))
        assertTrue(catalog.filtered("", setOf("adventure"), setOf("fantasy")).none { "fantasy" in it.tags })
    }

    @Test fun titleSearchIsOrderIndependentAndWholeWord() {
        val f=CatalogFilters()
        assertEquals(listOf("03"),catalog.searchCatalog("mountains beyond",SearchMode.TITLE,f,emptyMap()).map{it.id})
        assertEquals(listOf("03"),catalog.searchCatalog("beyond mountains",SearchMode.TITLE,f,emptyMap()).map{it.id})
        assertTrue(catalog.searchCatalog("mountain beyond",SearchMode.TITLE,f,emptyMap()).isEmpty())
        assertEquals(listOf("01","05","09"),catalog.searchCatalog("quiet stars",SearchMode.TITLE,f,emptyMap()).map{it.id})
    }
    @Test fun tagModeRangeLanguageAndCompleted() {
        assertEquals(listOf("02","07","08"),catalog.searchCatalog("mystery",SearchMode.TAGS,CatalogFilters(),emptyMap()).map{it.id})
        assertEquals(listOf("11","12"),catalog.searchCatalog("",SearchMode.TITLE,CatalogFilters(min=101),emptyMap()).map{it.id})
        assertEquals(listOf("04","08","12"),catalog.searchCatalog("",SearchMode.TITLE,CatalogFilters(languages=setOf("chinese")),emptyMap()).map{it.id})
        assertEquals(11,catalog.searchCatalog("",SearchMode.TITLE,CatalogFilters(hideCompleted=true),mapOf("01" to 27)).size)
    }
    @Test fun compactPresetAndLanguageSelection() {
        assertEquals(listOf("Any","0–50","0–100","100+"),pagePresets.map{it.third})
        val selected=toggleLanguage(toggleLanguage(emptySet(),"english",true),"japanese",true)
        assertEquals(setOf("english","japanese"),selected)
        assertEquals(9,catalog.searchCatalog("",SearchMode.TITLE,CatalogFilters(languages=selected),emptyMap()).size)
        assertTrue(toggleLanguage(selected,"all",true).isEmpty())
        assertEquals(setOf("japanese"),toggleLanguage(setOf("english"),"japanese",false))
        assertEquals(1,CatalogFilters(languages=selected).count)
    }
    @Test fun readingProgressResumesOrRestarts() {
        val first=catalog.first()
        assertFalse(first.completed(emptyMap()))
        assertEquals(0,first.resumePage(emptyMap()))
        assertEquals(8,first.resumePage(mapOf("01" to 8)))
        assertTrue(first.completed(mapOf("01" to 27)))
        assertEquals(0,first.resumePage(mapOf("01" to 27)))
    }
    @Test fun unifiedSearchAndGalleryId(){
        val f=CatalogFilters()
        assertEquals(listOf("01","07"),catalog.unifiedSearch("Mori adventure",f,emptyMap(),emptySet(),emptySet()).map{it.id})
        assertEquals(listOf("01","04","07","10"),catalog.unifiedSearch("Lantern Studio",f,emptyMap(),emptySet(),emptySet()).map{it.id})
        assertEquals("123456",galleryIdInput(" 123456 "))
        assertNull(galleryIdInput("123456 tag"))
        assertNull(galleryIdInput("9223372036854775808"))
        assertEquals("🇯🇵",languageFlag("Japanese"))
        assertNull(languageFlag("unknown"))
    }
    @Test fun autoLockGracePeriod(){
        assertFalse(lockAfterAbsence(100L,5099L,5))
        assertTrue(lockAfterAbsence(100L,5100L,5))
        assertFalse(lockAfterAbsence(500L,29999L,30))
        assertTrue(lockAfterAbsence(500L,30500L,30))
        assertEquals(5,validLockDelay(999))
        assertEquals(0,validLockDelay(0))
        assertTrue(lockAfterAbsence(100L,100L,0))
        assertTrue(lockAfterAbsence(1000L,900L,5))
    }
}
