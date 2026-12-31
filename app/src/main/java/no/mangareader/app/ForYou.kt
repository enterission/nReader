package no.mangareader.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Local, bounded recommendations; no user profile is sent to a recommendation service. */
internal data class PersonalCandidate(val gallery:Gallery,val affinity:Int=0,val discovery:Boolean=false)
internal data class PersonalProfile(
    val tags:Map<String,Int>,val tagIds:Map<Long,Int>,val languages:Map<String,Int>,
    val saved:Set<String>,val blockedNames:Set<String>,val blockedIds:Set<Long>
)

private fun normalized(value:String)=value.trim().lowercase(java.util.Locale.ROOT)
private val recommendationLanguages=setOf("english","japanese","chinese")
private fun languageKeys(value:String)=value.split(',').map{normalized(it)}.filter{it in recommendationLanguages}.distinct()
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

private fun mergePersonal(candidates:List<PersonalCandidate>):List<PersonalCandidate>{
    val merged=linkedMapOf<String,PersonalCandidate>()
    candidates.forEach{c->
        val old=merged[c.gallery.id]
        if(old==null)merged[c.gallery.id]=c
        else {
            val g=if(old.gallery.tagIds.isEmpty()&&c.gallery.tagIds.isNotEmpty())c.gallery else old.gallery
            merged[c.gallery.id]=PersonalCandidate(g.copy(tagIds=old.gallery.tagIds+c.gallery.tagIds,
                tags=(old.gallery.tags+c.gallery.tags).distinct()),maxOf(old.affinity,c.affinity),old.discovery||c.discovery)
        }
    }
    return merged.values.toList()
}
private fun personalAffinity(c:PersonalCandidate,profile:PersonalProfile):Int {
    val g=c.gallery
    val tags=g.tags.map(::normalized).distinct().sumOf{profile.tags[it]?:0}
    val ids=g.tagIds.sumOf{profile.tagIds[it]?:0}
    return c.affinity+maxOf(tags,ids)
}
private fun personalScore(c:PersonalCandidate,profile:PersonalProfile):Int {
    return personalAffinity(c,profile)+languageKeys(c.gallery.language).sumOf{profile.languages[it]?:0}
}
internal fun rankPersonal(candidates:List<PersonalCandidate>,profile:PersonalProfile,positions:Map<String,Int>,limit:Int=60):List<Gallery> =
    mergePersonal(candidates).filter{personalEligible(it.gallery,profile,positions)}
        .sortedByDescending{personalScore(it,profile)}.take(limit.coerceIn(0,60)).map{it.gallery}

internal fun personalLanguageMatches(g:Gallery,languages:Set<String>) =
    languages.isEmpty()||languageKeys(g.language).any{it in languages}

/** Reproducible within one batch, diverse across refreshes. Every selected item is removed
 * from the pool before choosing the next; prior rows and blocked metadata stay excluded. */
internal fun diversePersonal(candidates:List<PersonalCandidate>,profile:PersonalProfile,positions:Map<String,Int>,
    languages:Set<String>,already:Set<String>,recentlyShown:Set<String>,seed:Long,limit:Int=24):List<Gallery>{
    val pool=mergePersonal(candidates).filter{personalEligible(it.gallery,profile,positions)&&
        personalLanguageMatches(it.gallery,languages)&&it.gallery.id !in already&&
        (profile.tags.isEmpty()&&profile.tagIds.isEmpty()||personalAffinity(it,profile)>0)}
    return choosePersonal(pool,profile,recentlyShown,seed,limit)
}

/** Prepared candidates are unique, eligible, and in the same provider order. */
private fun choosePersonal(candidates:List<PersonalCandidate>,profile:PersonalProfile,recentlyShown:Set<String>,seed:Long,limit:Int):List<Gallery>{
    val random=kotlin.random.Random(seed)
    val pool=candidates.toMutableList()
    val result=mutableListOf<Gallery>()
    val exposure=mutableMapOf<String,Int>()
    fun computeInterests(c:PersonalCandidate):Set<String> =
        c.gallery.tagIds.filter{it in profile.tagIds}.map{"id:"+it}.toSet().ifEmpty{
            c.gallery.tags.map(::normalized).filter{it in profile.tags}.toSet()
        }
    val interestsById=pool.associate{it.gallery.id to computeInterests(it)}
    val scores=pool.associate{it.gallery.id to personalScore(it,profile)}
    fun interests(c:PersonalCandidate)=interestsById.getValue(c.gallery.id)
    fun score(c:PersonalCandidate)=scores.getValue(c.gallery.id)
    // 11 strongest, 6 diverse, 3 discovery slots out of every 20 (fallback if pool is small).
    val schedule=listOf(0,1,0,2,0,1,0,0,1,0,2,0,1,0,0,1,0,2,0,1)
    repeat(limit.coerceIn(0,60)){
        if(pool.isEmpty())return result
        val fresh=pool.filter{it.gallery.id !in recentlyShown}.ifEmpty{pool}
        val relevant=fresh.filter{score(it)>0}.ifEmpty{fresh}
        val bucket=schedule[it%schedule.size]
        val choices=when(bucket){
            2->relevant.filter{it.discovery}.ifEmpty{relevant}
            0->{val strongest=relevant.maxOf{score(it)};relevant.filter{score(it)>=strongest*0.60}.ifEmpty{relevant}}
            else->relevant
        }
        val weighted=choices.map{c->
            val keys=interests(c)
            val shown=keys.sumOf{key->exposure[key]?:0}
            val raw=score(c).coerceAtLeast(1).toDouble()
            val weight=when(bucket){
                1->kotlin.math.sqrt(raw)/(1.0+shown*0.8)
                2->kotlin.math.sqrt(raw)/(1.0+shown*0.15)
                else->raw/(1.0+shown*0.14)
            }
            c to weight.coerceAtLeast(0.01)
        }
        var ticket=random.nextDouble()*weighted.sumOf{it.second}
        val chosen=weighted.firstOrNull{(_,weight)->ticket-=weight;ticket<=0.0}?.first?:weighted.last().first
        pool.remove(chosen);result+=chosen.gallery
        interests(chosen).forEach{key->exposure[key]=(exposure[key]?:0)+1}
    }
    return result
}

internal data class PersonalLoad(val rows:List<Gallery>,val note:String="",val hasMore:Boolean=false)

/** Cursor belongs to one visible For you session. Only one caller loads it at a time.
 * Initial batch <=2 catalog/related calls; subsequent batches <=2. No auto-retry,
 * no background catalog calls. The existing LiveApi owns rate limiting and cache. */
internal class PersonalFeedSession(
    private val api:LiveApi,base:List<Gallery>,favorites:List<Gallery>,recent:List<Gallery>,
    favoriteTags:List<ApiTag>,blockedTags:List<ApiTag>,private val languages:Set<String>,
    private val positions:Map<String,Int>,languageNames:Map<Long,String>,
    private val recentlyShown:Set<String>,private val seed:Long,private val hiddenIds:Set<String> = emptySet(),refreshRequested:Boolean=false
){
    private data class Source(val feed:Feed,val query:String,val weight:Int,val discovery:Boolean,var page:Int=1,var end:Boolean=false,var emptyPages:Int=0,var triedFirst:Boolean=page==1)
    private var resolvedLanguages=languageNames
    private val random=kotlin.random.Random(seed)
    private val known=base.associateBy{it.id}
    private fun language(g:Gallery):Gallery{
        if(g.language.isNotBlank()||resolvedLanguages.isEmpty())return g
        val language=g.tagIds.mapNotNull{resolvedLanguages[it]}.joinToString(", ")
        return if(language.isEmpty())g else g.copy(language=language)
    }
    private fun enrich(g:Gallery)=language(if(g.tagIds.isEmpty())known[g.id]?.copy(language=g.language.ifBlank{known[g.id]?.language.orEmpty()})?:g else g)
    private val stars=favoriteTags.filter{t->blockedTags.none{it.id==t.id}}.distinctBy{it.id}
    private val profile=personalProfile(stars.map{it.name}.toSet(),stars.map{it.id}.toSet(),favorites.asSequence().filterNot{it.id in hiddenIds}.take(30).map(::enrich).toList(),recent.asSequence().filterNot{it.id in hiddenIds}.take(20).map(::enrich).toList(),
        languages,blockedTags.map{it.name}.toSet(),blockedTags.map{it.id}.toSet()).let{it.copy(saved=it.saved+hiddenIds+favorites.map{g->g.id})}
    fun explanation(g:Gallery):String=personalExplanation(g,stars,profile)
    private val pool=mutableListOf<PersonalCandidate>().apply{addAll(base.take(240).map{PersonalCandidate(language(it))})}
    private val seen=linkedSetOf<String>()
    private val sources=mutableListOf<Source>()
    private val seeds=(favorites.shuffled(random).take(12)+recent.shuffled(random).take(8))
        .distinctBy{it.id}.filter{it.id !in hiddenIds&&it.tagIds.none{t->t in profile.blockedIds}&&it.tags.none{t->normalized(t) in profile.blockedNames}}.shuffled(random)
    private var seedIndex=0
    private var cursor=0
    private var batch=0L
    private var metadataAttempted=false
    private var exhausted=false
    private var mixNext=false
    private var freshCatalogPending=refreshRequested
    init {
        val blockedQuery=blockedTags.joinToString(" "){"-"+it.term()}
        val langQuery=languages.singleOrNull()?.let{"language:"+it}.orEmpty()
        // Rotate starred terms and add a recent query for each; do not always use the first two.
        val terms=stars.shuffled(random).take(12).map{it.term()}.distinct()
        val queries=if(terms.isEmpty())listOf("") else terms
        fun query(term:String)=listOf(term,blockedQuery,langQuery).filter{it.isNotBlank()}.joinToString(" ")
        queries.forEach{term->
            sources+=Source(Feed.TODAY,query(term),if(term.isNotBlank())12 else 0,false,page=if(recentlyShown.isNotEmpty())2 else 1)
            sources+=Source(Feed.LATEST,query(term),if(term.isNotBlank())10 else 0,true)
        }
    }
    private suspend fun takeRows(limit:Int=24):List<Gallery>{
        // Only immutable snapshots cross dispatchers; cursor/seen state changes on the owner thread.
        val available=(1200-seen.size).coerceAtLeast(0)
        if(available==0)return emptyList()
        val snapshot=pool.toList()
        val emitted=seen.toSet()
        val (eligible,rows)=withContext(Dispatchers.Default){
            val merged=mergePersonal(snapshot.map{it.copy(gallery=language(it.gallery))}).filter{personalEligible(it.gallery,profile,positions)&&
                personalLanguageMatches(it.gallery,languages)&&
                (profile.tags.isEmpty()&&profile.tagIds.isEmpty()||personalAffinity(it,profile)>0)}.take(1200)
            merged to choosePersonal(merged.filter{it.gallery.id !in emitted},profile,recentlyShown,seed+batch*7919,minOf(limit,available))
        }
        currentCoroutineContext().ensureActive()
        seen.addAll(rows.map{it.id})
        pool.clear();pool.addAll(eligible.filterNot{it.gallery.id in seen})
        return rows
    }
    suspend fun next(initial:Boolean=false):PersonalLoad{
        if(exhausted||seen.size>=1200)return PersonalLoad(emptyList())
        batch++
        var budget=2
        var note=""
        if(languages.isNotEmpty()&&resolvedLanguages.isEmpty()&&!metadataAttempted){
            metadataAttempted=true;budget--
            try{resolvedLanguages=api.languageTags()}catch(e:CancellationException){throw e}
            catch(e:Exception){metadataAttempted=false;return PersonalLoad(emptyList(),(e as? ApiException)?.message?:"Could not load languages.",true)}
        }
        // A buffered batch costs no network; opening/refresh still obtains a small fresh mix.
        if((!initial&&!mixNext)||(initial&&recentlyShown.isEmpty()&&pool.isNotEmpty())){
            val ready=takeRows(if(initial)12 else 24)
            if(ready.isNotEmpty())return PersonalLoad(ready,hasMore=pool.isNotEmpty()||sources.any{!it.end}||seedIndex<seeds.size)
        }
        // If the first response was published early, mix the next source before draining the buffer.
        if(mixNext){budget=minOf(budget,1);mixNext=false}
        // Initial mix contains both popular and recent, then related. Later rotate sources.
        while(budget>0){
            currentCoroutineContext().ensureActive()
            val related=seedIndex<seeds.size && (!initial&&batch%3L==0L)
            if(related){
                val g=seeds[seedIndex]
                try{val rows=api.related(g.id);currentCoroutineContext().ensureActive();seedIndex++;pool.addAll(rows.take(100).map{PersonalCandidate(language(it),8)})}
                catch(e:CancellationException){throw e}
                catch(e:Exception){note=(e as? ApiException)?.message?:"Could not load more recommendations.";break}
            }else{
                val available=sources.indices.filter{!sources[it].end}
                if(available.isEmpty()){
                    if(seedIndex>=seeds.size)break
                    val g=seeds[seedIndex]
                    try{val rows=api.related(g.id);currentCoroutineContext().ensureActive();seedIndex++;pool.addAll(rows.take(100).map{PersonalCandidate(language(it),8)})}
                    catch(e:CancellationException){throw e}
                    catch(e:Exception){note=(e as? ApiException)?.message?:"Could not load more recommendations.";break}
                }else{
                    val index=(0 until sources.size).map{(cursor+it)%sources.size}.first{it in available}
                    val source=sources[index]
                    try{
                        if(freshCatalogPending){api.invalidateCatalog(source.feed,source.query,source.page);freshCatalogPending=false}
                        val result=api.browse(source.feed,source.query,source.page)
                        currentCoroutineContext().ensureActive()
                        val buffered=pool.mapTo(hashSetOf()){it.gallery.id}
                        val novel=result.items.any{it.id !in seen&&it.id !in buffered&&personalEligible(it,profile,positions)}
                        source.emptyPages=if(novel)0 else source.emptyPages+1
                        pool.addAll(result.items.take(100).map{PersonalCandidate(language(it),source.weight,source.discovery)})
                        val end=source.page>=result.numPages||result.items.isEmpty()||source.emptyPages>=2
                        if(end&&!source.triedFirst){source.page=1;source.triedFirst=true;source.emptyPages=0}
                        else {source.end=end;source.page++}
                        cursor=(index+1)%sources.size
                    }catch(e:CancellationException){throw e}
                    catch(e:Exception){note=(e as? ApiException)?.message?:"Could not load more recommendations.";break}
                }
            }
            budget--
            // On initial entry/refresh, publish a useful first page without waiting for
            // another serialized guest request. A small/duplicate-only pool still gets the second source.
            if(initial&&pool.asSequence().filter{it.gallery.id !in recentlyShown&&personalEligible(it.gallery,profile,positions)&&personalLanguageMatches(it.gallery,languages)&&(profile.tags.isEmpty()&&profile.tagIds.isEmpty()||personalAffinity(it,profile)>0)}.map{it.gallery.id}.distinct().take(6).count()>=6){
                val ready=takeRows(12)
                if(ready.isNotEmpty()){mixNext=true;return PersonalLoad(ready,note,pool.isNotEmpty()||sources.any{!it.end}||seedIndex<seeds.size)}
            }
        }
        val rows=takeRows()
        // Bound in-memory session while allowing new pages to append well beyond the old 60 limit.
        exhausted=seen.size>=1200||(!sources.any{!it.end}&&seedIndex>=seeds.size&&rows.isEmpty())
        return PersonalLoad(rows,note,!exhausted&&(pool.isNotEmpty()||sources.any{!it.end}||seedIndex<seeds.size))
    }
}


/** Describe only metadata actually confirmed by the ranking profile. No network call. */
internal fun personalExplanation(g:Gallery,stars:List<ApiTag>,profile:PersonalProfile):String{
    val matched=stars.filter{it.id in g.tagIds&&it.id !in profile.blockedIds}.distinctBy{it.id}.take(3)
    if(matched.isNotEmpty())return "Matches your saved preferences: "+matched.joinToString(", "){it.name+" ("+it.type+")"}+"."
    if(g.tagIds.any{it in profile.tagIds}||(!g.live&&g.tags.any{normalized(it) in profile.tags}))
        return "Matches interests learned from your saved preferences or reading history."
    if(languageKeys(g.language).any{it in profile.languages})return "Matches a language in your recommendation profile."
    return "Selected from the recommendation mix. No exact saved preference was confirmed for this title."
}
