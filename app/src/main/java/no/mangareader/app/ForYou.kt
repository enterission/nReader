package no.mangareader.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Local, bounded recommendations; no user profile is sent to a recommendation service. */
internal data class PersonalCandidate(val gallery:Gallery,val affinity:Int=0)
internal data class PersonalProfile(
    val tags:Map<String,Int>,val tagIds:Map<Long,Int>,val languages:Map<String,Int>,
    val saved:Set<String>,val blockedNames:Set<String>,val blockedIds:Set<Long>
)

private fun normalized(value:String)=value.trim().lowercase(java.util.Locale.ROOT)
private fun languageKeys(value:String)=value.split(',').map{normalized(it)}.filter{it in setOf("english","japanese","chinese")}.distinct()
internal fun personalProfile(stars:Set<String>,starIds:Set<Long>,favorites:List<Gallery>,recent:List<Gallery>,
    languages:Set<String>,blockedNames:Set<String>,blockedIds:Set<Long>):PersonalProfile {
    val names=mutableMapOf<String,Int>();val ids=mutableMapOf<Long,Int>();val lang=mutableMapOf<String,Int>()
    fun <T> add(map:MutableMap<T,Int>,key:T,weight:Int){map[key]=((map[key]?:0)+weight).coerceAtMost(30)}
    stars.map(::normalized).filter{it.isNotBlank()}.distinct().forEach{add(names,it,12)}
    starIds.filter{it>0}.forEach{add(ids,it,12)}
    fun learn(rows:List<Gallery>,weight:Int){
        rows.distinctBy{it.id}.forEach{g->
            g.tags.map(::normalized).filter{it.isNotBlank()}.distinct().take(256).forEach{add(names,it,weight)}
            g.tagIds.asSequence().filter{it>0}.take(256).forEach{add(ids,it,weight)}
            languageKeys(g.language).forEach{add(lang,it,weight)}
        }
    }
    learn(favorites.take(30),4);learn(recent.take(20),2)
    languages.map(::normalized).forEach{add(lang,it,16)}
    return PersonalProfile(names,ids,lang,favorites.map{it.id}.toSet(),blockedNames.map(::normalized).toSet(),blockedIds)
}
internal fun personalEligible(g:Gallery,profile:PersonalProfile,positions:Map<String,Int>):Boolean =
    g.pages>0 && g.id !in profile.saved && !g.completed(positions) &&
        g.tags.none{normalized(it) in profile.blockedNames} &&
        g.tagIds.none{it in profile.blockedIds} &&
        (!g.live || profile.blockedIds.isEmpty() || g.tagIds.isNotEmpty())

internal fun rankPersonal(candidates:List<PersonalCandidate>,profile:PersonalProfile,positions:Map<String,Int>,limit:Int=60):List<Gallery>{
    // Deduplicate with the strongest source affinity; prefer classified metadata over unknown.
    val merged=linkedMapOf<String,PersonalCandidate>()
    candidates.forEach{c->
        val old=merged[c.gallery.id]
        if(old==null)merged[c.gallery.id]=c
        else {
            val g=if(old.gallery.tagIds.isEmpty()&&c.gallery.tagIds.isNotEmpty())c.gallery else old.gallery
            merged[c.gallery.id]=PersonalCandidate(g.copy(tagIds=old.gallery.tagIds+c.gallery.tagIds,tags=(old.gallery.tags+c.gallery.tags).distinct()),maxOf(old.affinity,c.affinity))
        }
    }
    fun score(c:PersonalCandidate):Int {
        val g=c.gallery
        val tags=g.tags.map(::normalized).distinct().sumOf{profile.tags[it]?:0}
        val ids=g.tagIds.sumOf{profile.tagIds[it]?:0}
        val language=languageKeys(g.language).sumOf{profile.languages[it]?:0}
        return c.affinity+maxOf(tags,ids)+language
    }
    return merged.values.filter{personalEligible(it.gallery,profile,positions)}
        .sortedByDescending(::score).take(limit.coerceIn(0,60)).map{it.gallery}
}

internal data class PersonalLoad(val rows:List<Gallery>,val note:String="")
/** At most four catalog/related requests per explicit opening; never run in the background.
 * Existing API caches, cancellation, guest pacing and server backoff are reused. */
internal suspend fun loadPersonal(
    api:LiveApi,base:List<Gallery>,favorites:List<Gallery>,recent:List<Gallery>,
    favoriteTags:List<ApiTag>,blockedTags:List<ApiTag>,preferredLanguages:Set<String>,positions:Map<String,Int>,
    languageNames:Map<Long,String>
):PersonalLoad {
    var resolvedLanguages=languageNames
    fun language(g:Gallery)=if(g.language.isNotBlank())g else g.copy(language=g.tagIds.mapNotNull{resolvedLanguages[it]}.joinToString(", "))
    val known=base.associateBy{it.id}
    fun enrich(g:Gallery)=language(if(g.tagIds.isEmpty())known[g.id]?.copy(language=g.language.ifBlank{known[g.id]?.language.orEmpty()})?:g else g)
    val stars=favoriteTags.filter{t->blockedTags.none{it.id==t.id}}
    val profile=personalProfile(emptySet(),stars.map{it.id}.toSet(),favorites.map(::enrich),recent.map(::enrich),
        preferredLanguages,emptySet(),blockedTags.map{it.id}.toSet())
    val candidates=base.map{PersonalCandidate(language(it))}.toMutableList()
    var budget=4;var failed=false;var stop=false
    suspend fun acquire(weight:Int,call:suspend ()->List<Gallery>){
        if(budget<=0||stop)return
        budget--
        try{val rows=call();currentCoroutineContext().ensureActive();candidates.addAll(rows.take(100).map{PersonalCandidate(language(it),weight)})}
        catch(e:CancellationException){throw e}
        catch(e:Exception){failed=true
            // A rate limit or access denial ends this batch; never bypass provider pacing.
            val msg=e.message.orEmpty()
            if(msg.contains("rate limit",true)||msg.contains("denied",true)||msg.contains("401")||msg.contains("403"))stop=true
        }
    }
    val blockedQuery=blockedTags.joinToString(" "){"-"+it.term()}
    stars.distinctBy{it.id}.take(2).forEach{tag->
        val query=listOf(tag.term(),blockedQuery).filter{it.isNotBlank()}.joinToString(" ")
        acquire(12){api.browse(Feed.TODAY,query,1).items}
    }
    val seeds=buildList<Pair<Gallery,Int>> {
        favorites.firstOrNull{it.tagIds.none{t->t in profile.blockedIds}}?.let{add(it to 8)}
        recent.firstOrNull{r->none{it.first.id==r.id}&&r.tagIds.none{t->t in profile.blockedIds}}?.let{add(it to 5)}
        if(size<2)favorites.firstOrNull{g->none{it.first.id==g.id}&&g.tagIds.none{t->t in profile.blockedIds}}?.let{add(it to 8)}
    }
    seeds.forEach{(g,weight)->acquire(weight){api.related(g.id)}}
    if(rankPersonal(candidates,profile,positions).isEmpty()&&!stop&&budget>0)
        acquire(0){api.browse(Feed.TODAY,blockedQuery,1).items}
    if(!stop&&resolvedLanguages.isEmpty()&&(preferredLanguages.isNotEmpty()||profile.languages.isNotEmpty())&&candidates.any{it.gallery.language.isBlank()}){
        try{resolvedLanguages=api.languageTags()}catch(e:CancellationException){throw e}catch(_:Exception){}
    }
    val finalProfile=personalProfile(emptySet(),stars.map{it.id}.toSet(),favorites.map(::enrich),recent.map(::enrich),preferredLanguages,emptySet(),blockedTags.map{it.id}.toSet())
    val rows=rankPersonal(candidates.map{it.copy(gallery=language(it.gallery))},finalProfile,positions)
    return PersonalLoad(rows,if(failed&&rows.isEmpty())"Could not load recommendations. Try again." else "")
}
