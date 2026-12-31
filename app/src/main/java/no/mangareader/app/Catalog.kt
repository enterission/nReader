package no.mangareader.app

/** Provider-neutral catalog. A live provider must use a verified, authorized data interface. */
data class Gallery(
    val id: String,
    val title: String,
    val artist: String,
    val tags: List<String>,
    val pages: Int,
    val added: Int,
    val today: Int,
    val weekly: Int,
    val monthly: Int,
    val allTime: Int,
    val palette: Int,
    val thumbnailUrl: String? = null,
    val thumbnailPath: String = "",
    val coverUrl: String? = null,
    val pageUrls: List<String?> = emptyList(),
    val live: Boolean = false,
    val tagIds: Set<Long> = emptySet(),
    val language: String = "",
    val description: String = "",
    val group: String = "",
    val pageRatios: List<Float?> = emptyList()
)

enum class Feed(val label: String) {
    TODAY("Today"), WEEKLY("Weekly"), MONTHLY("Monthly"), ALL_TIME("All time"), LATEST("Latest");
    val tabLabel:String get()=when(this){WEEKLY->"Week";MONTHLY->"Month";else->label}
}

enum class FavoriteSort(val label:String){ RECENT("Recently added"), ALPHA("Alphabetical"), PAGES("Page count"), READ("Last read") }
fun sortFavorites(items:List<Gallery>,mode:FavoriteSort,history:List<String>):List<Gallery> {
    val lastRead=history.withIndex().associate{it.value to it.index}
    return when(mode){
        FavoriteSort.RECENT->items
        FavoriteSort.ALPHA->items.sortedBy{it.title.lowercase()}
        FavoriteSort.PAGES->items.sortedBy{it.pages}
        FavoriteSort.READ->items.sortedBy{lastRead[it.id]?:Int.MAX_VALUE}
    }
}

interface GallerySource {
    val name: String
    fun catalog(): List<Gallery>
}

object DemoSource : GallerySource {
    override val name = "Demo catalog"
    override fun catalog() = listOf(
        Gallery("01","The Last Lantern","A. Mori",listOf("adventure","fantasy","full color"),28,12,92,272,842,2410,0),
        Gallery("02","Midnight Station","N. Hayashi",listOf("mystery","urban","drama"),40,11,81,340,765,3430,1),
        Gallery("03","Beyond the Mountains","H. Sato",listOf("adventure","historical","fantasy"),54,9,77,191,890,4100,2),
        Gallery("04","Rain on Glass","M. Aki",listOf("slice of life","drama","romance"),22,10,64,192,903,1990,3),
        Gallery("05","Orbit 07","S. Kato",listOf("sci-fi","adventure","full color"),46,6,56,302,543,5590,4),
        Gallery("06","Notes from Kyoto","K. Ito",listOf("slice of life","historical","romance"),32,8,52,231,618,1700,5),
        Gallery("07","The Silver Compass","A. Mori",listOf("adventure","mystery","fantasy"),38,5,45,158,843,3200,2),
        Gallery("08","City of Paper","N. Hayashi",listOf("urban","drama","mystery"),36,4,39,151,623,2480,1),
        Gallery("09","Winter Garden","M. Aki",listOf("romance","slice of life"),30,3,35,112,341,989,3),
        Gallery("10","Blue Horizon","S. Kato",listOf("sci-fi","adventure","full color"),52,2,29,147,711,6200,4),
        Gallery("11","The Shifting Tide","H. Sato",listOf("historical","adventure","drama"),42,1,26,133,602,2600,0),
        Gallery("12","Small Hours","K. Ito",listOf("slice of life","urban"),19,0,19,90,302,810,5)
    ).mapIndexed { i, g -> g.copy(
        group=listOf("Lantern Studio","Paper Moon","Atlas Circle")[i%3],
        language=listOf("english","japanese","english","chinese")[i%4],
        description=listOf("A quiet adventure under the stars","A mystery at the edge of the city","An expedition across distant mountains","A personal story through changing seasons")[i%4],
        pages=when(i){10->128;11->240;else->g.pages}
    ) }
}

val languageOptions = listOf("all" to "All", "japanese" to "Japanese", "chinese" to "Chinese", "english" to "English")
val pagePresets = listOf(Triple(0,1000,"Any"),Triple(0,50,"0–50"),Triple(0,100,"0–100"),Triple(101,1000,"100+"))
fun toggleLanguage(selected:Set<String>, language:String, multiple:Boolean):Set<String> {
    if(language=="all")return emptySet()
    if(language !in languageOptions.map{it.first})return selected
    if(!multiple)return if(language in selected)emptySet() else setOf(language)
    val next=if(language in selected)selected-language else selected+language
    return if(next.size==3)emptySet() else next
}
enum class TagSort(val label:String,val apiValue:String){POPULAR("Popular","popular"),NAME("A–Z","name")}
internal enum class SavedTagView(val label:String){NONE("Tags"),FAVORITES("Favorite tags"),BLOCKED("Blocked tags")}
internal data class TagBrowserView(val browseAll:Boolean,val query:String,val letter:String,val sort:TagSort,val saved:SavedTagView=SavedTagView.NONE)
internal fun tagSectionInitial(name:String):String = name.trim().firstOrNull()?.uppercaseChar()?.takeIf{it in 'A'..'Z'}?.toString() ?: "#"
/** Group adjacent initials without reordering provider results (including non-Latin names). */
internal fun <T> tagSectionRuns(items:List<T>,name:(T)->String):List<Pair<String,List<T>>>{
    val sections=mutableListOf<Pair<String,MutableList<T>>>()
    items.forEach{item->
        val initial=tagSectionInitial(name(item))
        val last=sections.lastOrNull()
        if(last!=null&&last.first==initial)last.second.add(item)
        else sections.add(initial to mutableListOf(item))
    }
    return sections
}
val tagLetters=listOf("All")+('A'..'Z').map{it.toString()}
fun tagPrefix(query:String,letter:String):String=query.trim().ifBlank{if(letter=="All")"" else letter.lowercase()}.take(100)
fun matchesTagPrefix(name:String,query:String,letter:String):Boolean =
    name.startsWith(query.trim(),ignoreCase=true)&&(letter=="All"||name.startsWith(letter,ignoreCase=true))
fun sortDemoTags(counts:Map<String,Int>,query:String,letter:String,sort:TagSort):List<Map.Entry<String,Int>> =
    counts.entries.filter{matchesTagPrefix(it.key,query,letter)}.sortedWith(
        if(sort==TagSort.NAME)compareBy<Map.Entry<String,Int>>{it.key.lowercase()} else compareByDescending<Map.Entry<String,Int>>{it.value}.thenBy{it.key.lowercase()}
    )
enum class SearchMode(val label:String,val hint:String,val type:String?){ TITLE("Title","Search titles or tags…",null), TAGS("Tags","Search tags…","tag"), GROUP("Group","Search groups…","group"), ARTIST("Artist","Search artists…","artist") }
fun searchKeyword(mode:SearchMode,query:String):String {
    val q=query.trim()
    return if(q.isBlank()||mode.type==null)q else mode.type+":"+quoteSearchTerm(q)
}
fun quoteSearchTerm(value:String):String = "\""+value.replace("\\","\\\\").replace("\"","\\\"")+"\""
data class CatalogFilters(val languages:Set<String> = emptySet(),val min:Int=0,val max:Int=1000,val hideCompleted:Boolean=false){
    init { require(min in 0..1000 && max in min..1000) }
    val count:Int get()=listOf(languages.isNotEmpty(),min!=0||max!=1000,hideCompleted).count{it}
}
fun Gallery.completed(positions:Map<String,Int>)=pages>0 && (positions[id]?:-1)>=pages-1
fun Gallery.resumePage(positions:Map<String,Int>)=if(completed(positions))0 else (positions[id]?:0).coerceIn(0,(pages-1).coerceAtLeast(0))
private fun words(value:String)=Regex("[\\p{L}\\p{N}]+").findAll(java.text.Normalizer.normalize(value.lowercase(),java.text.Normalizer.Form.NFKC)).map{it.value}.toList()
fun queryWords(value:String)=Regex(""""[^"]+"|[^\s"]+""").findAll(value).map{it.value.trim('"')}.toList()
fun matchesTerm(text:String,term:String):Boolean{
    val hay=words(text);val needle=words(term)
    return needle.isEmpty() || hay.indices.any { i -> needle.indices.all { j -> hay.getOrNull(i+j)==needle[j] } }
}
fun List<Gallery>.searchCatalog(query:String,mode:SearchMode,filters:CatalogFilters,positions:Map<String,Int>,include:Set<String> = emptySet(),exclude:Set<String> = emptySet()):List<Gallery> =
    filtered("",include,exclude).filter { g ->
        queryWords(query).all { term ->
            when(mode){
                SearchMode.TITLE -> matchesTerm(g.title,term)||matchesTerm(g.description,term)
                SearchMode.TAGS -> g.tags.any{matchesTerm(it,term)}
                SearchMode.GROUP -> matchesTerm(g.group,term)
                SearchMode.ARTIST -> matchesTerm(g.artist,term)
            }
        } && (filters.languages.isEmpty()||g.language in filters.languages) && g.pages in filters.min..filters.max && (!filters.hideCompleted||!g.completed(positions))
    }

fun List<Gallery>.ranked(feed: Feed): List<Gallery> = sortedByDescending {
    when(feed) {
        Feed.TODAY -> it.today
        Feed.WEEKLY -> it.weekly
        Feed.MONTHLY -> it.monthly
        Feed.ALL_TIME -> it.allTime
        Feed.LATEST -> it.added
    }
}

/** Supports title/artist keywords, tag:fantasy and -tag:"full color". */
fun List<Gallery>.filtered(query: String, include: Set<String> = emptySet(), exclude: Set<String> = emptySet()): List<Gallery> {
    val tokens = Regex("""(?:-?tag:|artist:)?(?:"[^"]+"|[^\s"]+)""")
        .findAll(query.trim()).map { it.value }.toList()
    return filter { g ->
        val tags = g.tags.map { it.lowercase() }.toSet()
        include.all { it.lowercase() in tags } &&
            exclude.none { it.lowercase() in tags } &&
            tokens.all { raw ->
                val token = raw.lowercase()
                fun clean(s: String) = s.trim('"')
                when {
                    token.startsWith("-tag:") -> clean(token.removePrefix("-tag:")) !in tags
                    token.startsWith("tag:") -> clean(token.removePrefix("tag:")) in tags
                    token.startsWith("artist:") -> g.artist.contains(clean(token.removePrefix("artist:")), ignoreCase = true)
                    else -> listOf(g.title,g.artist,g.tags.joinToString(" ")).any { it.contains(clean(token), ignoreCase = true) }
                }
            }
    }
}

/** Tags explicitly written in a submitted search; excludes the optional leading minus. */
fun tagTerms(query: String): List<String> =
    Regex("""-?tag:(?:"[^"]+"|[^\s"]+)""").findAll(query.lowercase())
        .map { it.value.removePrefix("-").removePrefix("tag:").trim('"') }.distinct().toList()

// Lock delay applies only when returning to a living activity. Cold start is always locked.
internal val LOCK_DELAYS=listOf(5,15,30,60,300)
internal fun validLockDelay(seconds:Int)=seconds.takeIf{it in LOCK_DELAYS}?:5
internal fun lockAfterAbsence(stoppedAt:Long,now:Long,seconds:Int)=now<stoppedAt || now-stoppedAt>=validLockDelay(seconds)*1000L
internal fun galleryIdInput(query:String):String? = query.trim().takeIf{it.matches(Regex("[1-9][0-9]{0,18}"))&&it.toLongOrNull()!=null}
internal const val UNIFIED_SEARCH_HINT="Search titles, tags, artists or groups"
internal fun List<Gallery>.unifiedSearch(query:String,filters:CatalogFilters,positions:Map<String,Int>,include:Set<String>,exclude:Set<String>):List<Gallery> =
    filtered("",include,exclude).filter { g ->
        Regex("""(?:(?:artist|group|language|tag):)?(?:"[^"]+"|[^\s"]+)""").findAll(query).all { token ->
            val raw=token.value
            val kind=raw.substringBefore(':',"")
            val term=if(kind in listOf("artist","group","language","tag"))raw.substringAfter(':').trim('"') else raw.trim('"')
            when(kind){
                "artist"->g.artist.equals(term,true)
                "group"->g.group.equals(term,true)
                "language"->g.language.equals(term,true)
                "tag"->g.tags.any{it.equals(term,true)}
                else->listOf(g.title,g.description,g.artist,g.group).any{matchesTerm(it,term)}||g.tags.any{matchesTerm(it,term)}||g.id.trimStart('0')==term.trimStart('0')
            }
        } &&
        (filters.languages.isEmpty()||g.language in filters.languages) && g.pages in filters.min..filters.max && (!filters.hideCompleted||!g.completed(positions))
    }
internal fun languageFlag(language:String):String?=when(language.trim().lowercase()){
    "english"->"🇬🇧";"japanese"->"🇯🇵";"chinese"->"🇨🇳";else->null
}

/** Ignore absent, malformed or exceptionally large layout hints; the reader will use a safe placeholder. */
internal fun pageAspectRatio(width:Float,height:Float):Float? =
    if(width.isFinite()&&height.isFinite()&&width>0f&&height>0f)(width/height).takeIf{it.isFinite()&&it in .12f..8f} else null
