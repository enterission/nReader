package no.mangareader.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

@Composable internal fun AppContent(onCredentialScreenChanged:(Boolean)->Unit,allowRestore:Boolean) {
    val context=LocalContext.current.applicationContext
    val store=remember{ApiCredentialStore(context)}
    val scope=rememberCoroutineScope()
    var client by remember{mutableStateOf<LiveApi?>(null)}
    var demo by remember{mutableStateOf(false)}
    var showCredentialForm by remember{mutableStateOf(false)}
    var key by remember{mutableStateOf("")}
    var contact by remember{mutableStateOf("")}
    var initialized by remember{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("")}
    var recovery by remember{mutableStateOf(false)}
    // A cold start with the optional app lock enabled waits for authentication.
    LaunchedEffect(allowRestore) {
        if(allowRestore && !initialized){
            when(val saved=store.load()){
                CredentialLoad.Missing->client=LiveApi()
                CredentialLoad.Unavailable->{
                    note="The saved API key could not be unlocked. You can enter a new key or forget the saved key."
                    recovery=true;client=LiveApi()
                }
                is CredentialLoad.Available->client=LiveApi(saved.credential.key,saved.credential.contact)
            }
            initialized=true
        }
    }
    fun resetSync(){context.getSharedPreferences("reader_live",Context.MODE_PRIVATE).edit().remove("sync_enabled").remove("sync_baseline").remove("sync_last").remove("sync_account").remove("sync_pending_removals").commit()}
    fun forget(){
        if(busy)return
        resetSync()
        busy=true;demo=false;key="";contact="";note=""
        scope.launch{
            try{
                recovery=!store.forget()
                note=if(recovery) "Could not confirm deletion of the saved key. Try again or clear this app's storage in Android settings (this removes all app data)." else ""
                client=LiveApi();showCredentialForm=recovery
            }finally{busy=false}
        }
    }
    // Back from the live home now exits normally; it must never forget a saved key.
    fun closeCredentialForm(){showCredentialForm=false;key="";contact="";if(!recovery)note=""}
    BackHandler(enabled=demo||busy||showCredentialForm){if(!busy){if(showCredentialForm)closeCredentialForm() else demo=false}}
    val api=client
    SideEffect { onCredentialScreenChanged(!initialized||busy||showCredentialForm) }
    if(!initialized||busy){
        Surface(color=BG,modifier=Modifier.fillMaxSize()){
            Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                CircularProgressIndicator()
                Text(if(!initialized)"Checking saved connection…" else "Updating saved connection…",color=MUTED,modifier=Modifier.padding(top=12.dp))
            }
        }
    } else if(!showCredentialForm && demo) ReaderApp(DemoSource,onConnectApi={showCredentialForm=true},onReturnLive={demo=false})
    else if(!showCredentialForm && api!=null) {
        androidx.compose.runtime.key(api){
            LiveReaderApp(api,disconnect={forget()},connect={showCredentialForm=true},offlineDemo={demo=true},connectionNote=note)
        }
    } else Surface(color=BG,modifier=Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(22.dp),verticalArrangement=Arrangement.Center) {
            Text("nReader",fontSize=30.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            ApiKeyInstructions()
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(key,{key=it.take(2048)},modifier=Modifier.fillMaxWidth(),label={Text("API key")},shape=VELVET_RADIUS,singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
            OutlinedTextField(contact,{contact=it.take(160)},modifier=Modifier.fillMaxWidth().padding(top=8.dp),label={Text("Contact URL for API (optional)")},shape=VELVET_RADIUS,singleLine=true)
            Text("Your key is encrypted on this device and used automatically next time. It is never uploaded to us.",color=MUTED,fontSize=12.sp,modifier=Modifier.padding(vertical=9.dp))
            if(note.isNotBlank())Text(note,color=ACCENT,style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(bottom=8.dp))
            VelvetAction("Connect",{
                if(!busy){
                    val submitted=key.trim();val submittedContact=contact
                    busy=true;note=""
                    scope.launch{
                        try{
                            if(store.save(submitted,submittedContact)){
                                resetSync()
                                client=LiveApi(submitted,submittedContact)
                                key="";contact="";recovery=false;showCredentialForm=false;demo=false
                            }else{
                                recovery=true
                                note="Could not securely save your key. Try again or forget the previous saved key. No unencrypted key will be stored."
                            }
                        }finally{busy=false}
                    }
                }
            },Modifier.fillMaxWidth(),primary=true,enabled=validApiKey(key.trim()))
            if(recovery)TextButton(onClick={forget()},modifier=Modifier.fillMaxWidth()){Text("Forget saved API key")}
            VelvetAction("Back",{closeCredentialForm()},Modifier.fillMaxWidth())
        }
    }
}

private fun recordJson(g:Gallery)=JSONObject().put("id",g.id).put("title",g.title).put("pages",g.pages).put("thumbnail",g.thumbnailPath).put("language",g.language)
private fun savedGallery(o:JSONObject,cdn:ApiCdn?)=Gallery(o.getString("id"),o.getString("title"),"",emptyList(),o.optInt("pages"),0,0,0,0,0,0,
    thumbnailUrl=cdn?.url(o.optString("thumbnail"),true),thumbnailPath=o.optString("thumbnail"),live=true,language=o.optString("language"))
private fun decodeRows(value:String):List<JSONObject> = try{val a=JSONArray(value);(0 until a.length()).map{a.getJSONObject(it)}}catch(_:Exception){emptyList()}
private fun encodeRows(rows:List<JSONObject>)=JSONArray().apply{rows.forEach{put(it)}}.toString()
private fun tagJson(t:ApiTag)=JSONObject().put("id",t.id).put("type",t.type).put("name",t.name).put("count",t.count)
private fun parseTag(o:JSONObject)=ApiTag(o.getLong("id"),o.getString("type"),o.getString("name"),o.optInt("count"))
private data class DetailSearchReturn(
    val detail:ApiDetail,val detailList:LazyListState,val tab:Destination,val searchReturn:Destination,
    val query:String,val submitted:String,val included:List<ApiTag>,val excluded:List<ApiTag>,
    val filters:CatalogFilters,val sort:Feed,val galleries:List<Gallery>,val page:Int,val totalPages:Int,
    val firstIndex:Int,val firstOffset:Int,val error:String
)
private data class TagUse(val tag:ApiTag,val count:Int)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable private fun LiveReaderApp(api:LiveApi,disconnect:()->Unit,connect:()->Unit,offlineDemo:()->Unit,connectionNote:String) {
    val settings=LocalReaderSettings.current
    val ctx=LocalContext.current
    val prefs=remember{ctx.getSharedPreferences("reader_live",Context.MODE_PRIVATE)}
    var tab by remember{mutableStateOf(Destination.HOME)}
    var focusSearch by remember{mutableStateOf(false)}
    var searchReturn by remember{mutableStateOf(Destination.HOME)}
    val homeGrid=rememberLazyGridState()
    val searchGrid=rememberLazyGridState()
    val favoritesGrid=rememberLazyGridState()
    val historyGrid=rememberLazyGridState()
    val tagsList=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val keyboard=LocalSoftwareKeyboardController.current
    val focusManager=LocalFocusManager.current
    var feed by remember{mutableStateOf(Feed.TODAY)}
    var query by remember{mutableStateOf("")}
    var sort by remember{mutableStateOf(Feed.LATEST)}
    var filters by remember{mutableStateOf(CatalogFilters())}
    var submitted by remember{mutableStateOf("")}
    var browseAll by remember{mutableStateOf(false)}
    var focusTagSearch by remember{mutableStateOf(false)}
    var tagDraft by remember{mutableStateOf("")}
    var tagSubmitted by remember{mutableStateOf("")}
    var tagSort by remember{mutableStateOf(TagSort.POPULAR)}
    var tagLetter by remember{mutableStateOf("All")}
    var tagPage by remember{mutableIntStateOf(1)}
    var tagTotalPages by remember{mutableIntStateOf(1)}
    var tagPrefixLimited by remember{mutableStateOf(false)}
    var tagInputReady by remember{mutableStateOf(false)}
    var included by remember{mutableStateOf(listOf<ApiTag>())}
    var excluded by remember{mutableStateOf(listOf<ApiTag>())}
    var builderSnapshot by remember{mutableStateOf<Pair<List<ApiTag>,List<ApiTag>>?>(null)}
    var builderTagView by remember{mutableStateOf<TagBrowserView?>(null)}
    fun restoreTagView(){builderTagView?.let{browseAll=it.browseAll;tagDraft=it.query;tagLetter=it.letter;tagSort=it.sort};builderTagView=null}
    var tags by remember{mutableStateOf(listOf<ApiTag>())}
    var showSettings by remember{mutableStateOf(false)}
    var blockedTags by remember{mutableStateOf(decodeRows(prefs.getString("blocked_tags","[]")!!).mapNotNull{runCatching{parseTag(it)}.getOrNull()})}
    var favoriteTags by remember{mutableStateOf(decodeRows(prefs.getString("tag_favorites","[]")!!).mapNotNull{runCatching{parseTag(it)}.getOrNull()})}
    var saved by remember{mutableStateOf(decodeRows(prefs.getString("favorites","[]")!!))}
    var syncEnabled by remember{mutableStateOf(api.hasApiKey&&prefs.getBoolean("sync_enabled",false))}
    var syncBusy by remember{mutableStateOf(false)}
    var syncNote by remember{mutableStateOf("")}
    var syncLast by remember{mutableStateOf(prefs.getLong("sync_last",0L))}
    var syncJob by remember{mutableStateOf<Job?>(null)}
    var favoriteSort by remember{mutableStateOf(runCatching{FavoriteSort.valueOf(prefs.getString("favorite_sort","RECENT")!!)}.getOrDefault(FavoriteSort.RECENT))}
    var history by remember{mutableStateOf(decodeRows(prefs.getString("history","[]")!!))}
    val positions=remember{mutableStateMapOf<String,Int>().apply {
        prefs.all.forEach{(name,value)->if(name.startsWith("position_")&&value is Int)put(name.removePrefix("position_"),value)}
    }}
    var cdn by remember{mutableStateOf<ApiCdn?>(null)}
    var languageNames by remember{mutableStateOf(mapOf<Long,String>())}
    fun Gallery.withLanguage()=if(language.isNotBlank())this else copy(language=tagIds.mapNotNull{languageNames[it]}.joinToString(", "))
    LaunchedEffect(api){
        try{languageNames=api.languageTags()}catch(e:CancellationException){throw e}catch(_:Exception){/* Optional metadata must not stop browsing. */}
    }
    var galleries by remember{mutableStateOf(listOf<Gallery>())}
    var homeGalleries by remember{mutableStateOf(listOf<Gallery>())}
    var homePage by remember{mutableIntStateOf(1)}
    var homeTotalPages by remember{mutableIntStateOf(1)}
    var homeRefresh by remember{mutableIntStateOf(0)}
    var homeLoading by remember{mutableStateOf(false)}
    var homeError by remember{mutableStateOf("")}
    var tagsLoading by remember{mutableStateOf(false)}
    var tagsError by remember{mutableStateOf("")}
    var tagsRefresh by remember{mutableIntStateOf(0)}
    var tagsRequested by remember{mutableStateOf(false)}
    var page by remember{mutableIntStateOf(1)}
    var totalPages by remember{mutableIntStateOf(1)}
    var refresh by remember{mutableIntStateOf(0)}
    var loading by remember{mutableStateOf(false)}
    var randomBusy by remember{mutableStateOf(false)}
    var randomJob by remember{mutableStateOf<Job?>(null)}
    var error by remember{mutableStateOf("")}
    var selectedId by remember{mutableStateOf<String?>(null)}
    var detail by remember{mutableStateOf<ApiDetail?>(null)}
    var detailError by remember{mutableStateOf("")}
    var reading by remember{mutableStateOf(false)}
    var pendingRead by remember{mutableStateOf(false)}
    var detailList by remember{mutableStateOf(LazyListState())}
    val detailReturns=remember{mutableStateListOf<DetailSearchReturn>()}
    var restoreSearchOnce by remember{mutableStateOf(false)}
    fun closeDetail(){selectedId=null;detail=null;pendingRead=false}

    fun recordUsage(items:List<ApiTag>){}
    fun block(t:ApiTag){
        blockedTags=if(blockedTags.any{it.id==t.id})blockedTags.filter{it.id!=t.id}else blockedTags+t
        included=included.filter{it.id!=t.id};excluded=excluded.filter{it.id!=t.id}
        prefs.edit().putString("blocked_tags",encodeRows(blockedTags.map{tagJson(it)})).apply()
        homePage=1;page=1;homeRefresh++
    }
    fun clearHistory(){
        history=emptyList();positions.clear()
        val editor=prefs.edit().remove("history")
        prefs.all.keys.filter{it.startsWith("position_")}.forEach{editor.remove(it)}
        editor.apply()
    }
    fun star(t:ApiTag){
        favoriteTags=if(favoriteTags.any{it.id==t.id})favoriteTags.filter{it.id!=t.id}else favoriteTags+t
        prefs.edit().putString("tag_favorites",encodeRows(favoriteTags.map{tagJson(it)})).apply()
    }
    fun buildQuery():String{
        // The upstream schema documents keyword search, exact tag filters, language and numeric predicates.
        // It does not promise a title-only or order-independent server-side search.
        val term=query.trim()
        val extra=buildList {
            filters.languages.singleOrNull()?.let{add("language:"+it)}
            if(filters.min>0)add("pages:>="+filters.min)
            if(filters.max<1000)add("pages:<="+filters.max)
        }
        return (listOf(term)+included.map{it.term()}+excluded.map{"-"+it.term()}+extra).filter{it.isNotBlank()}.joinToString(" ")
    }
    fun openBuilder(){
        randomJob?.cancel();focusTagSearch=true
        builderSnapshot=included to excluded;builderTagView=TagBrowserView(browseAll,tagDraft,tagLetter,tagSort);browseAll=false;tagDraft="";tagLetter="All";tagPage=1;tagInputReady=false
        keyboard?.hide();focusManager.clearFocus();tab=Destination.TAGS;scope.launch{tagsList.scrollToItem(0)}
    }
    fun cancelBuilder(){
        builderSnapshot?.let{snap->included=snap.first.filter{t->blockedTags.none{it.id==t.id}};excluded=snap.second.filter{t->blockedTags.none{it.id==t.id}}}
        builderSnapshot=null;restoreTagView();tab=Destination.SEARCH
    }
    fun applySearch(){
        randomJob?.cancel();keyboard?.hide();focusManager.clearFocus()
        submitted=buildQuery()
        if(builderSnapshot!=null){builderSnapshot=null;restoreTagView()}else if(tab!=Destination.SEARCH)searchReturn=tab
        page=1;refresh++;tab=Destination.SEARCH;scope.launch{searchGrid.scrollToItem(0)}
    }
    fun submitUnified(){
        val id=galleryIdInput(query)
        if(id!=null){
            randomJob?.cancel();keyboard?.hide();focusManager.clearFocus();pendingRead=false;detailList=LazyListState();selectedId="net:$id"
        }else applySearch()
    }
    fun browseTag(t:ApiTag){
        if(blockedTags.any{it.id==t.id})return
        query="";included=listOf(t);excluded=emptyList();applySearch()
    }
    fun quick(t:ApiTag){
        if(blockedTags.any{it.id==t.id})return
        if(included.any{it.id==t.id})included=included.filter{it.id!=t.id}
        else { if(included.none{it.id==t.id})included=included+t;excluded=excluded.filter{it.id!=t.id};if(tab!=Destination.TAGS)recordUsage(listOf(t)) }
        if(tab!=Destination.TAGS)applySearch()
    }
    fun activate(t:Destination){
        randomJob?.cancel()
        if(t!=Destination.SEARCH)detailReturns.clear()
        if(t==Destination.SEARCH){applySearch();return}
        if(builderSnapshot!=null&&t!=Destination.TAGS)cancelBuilder()
        tab=t
    }
    fun closeSearch(){
        keyboard?.hide();focusManager.clearFocus();focusSearch=false
        if(detailReturns.isNotEmpty()){
            val previous=detailReturns.removeAt(detailReturns.lastIndex)
            randomJob?.cancel()
            tab=previous.tab;searchReturn=previous.searchReturn;query=previous.query;submitted=previous.submitted
            included=previous.included;excluded=previous.excluded;filters=previous.filters;sort=previous.sort
            galleries=previous.galleries;page=previous.page;totalPages=previous.totalPages;error=previous.error
            restoreSearchOnce=tab==Destination.SEARCH;refresh++
            detailList=previous.detailList;detail=previous.detail;selectedId=previous.detail.gallery.id;pendingRead=false
            scope.launch{searchGrid.scrollToItem(previous.firstIndex,previous.firstOffset)}
            return
        }
        activate(if(searchReturn==Destination.SEARCH)Destination.HOME else searchReturn)
    }
    fun favorite(g:Gallery){
        val removing=saved.any{it.optString("id")==g.id}
        saved=if(removing)saved.filter{it.optString("id")!=g.id}else listOf(recordJson(g))+saved
        val editor=prefs.edit().putString("favorites",encodeRows(saved))
        if(syncEnabled){
            val pending=prefs.getStringSet("sync_pending_removals",emptySet())!!.toMutableSet()
            if(removing&&prefs.getStringSet("sync_baseline",emptySet())!!.contains(g.id))pending.add(g.id)else pending.remove(g.id)
            editor.putStringSet("sync_pending_removals",pending)
        }
        editor.apply()
    }
    fun setSyncEnabled(enabled:Boolean){
        if(!api.hasApiKey||syncBusy)return
        syncEnabled=enabled;syncLast=0L;syncNote=""
        prefs.edit().putBoolean("sync_enabled",enabled).remove("sync_baseline").remove("sync_last").remove("sync_account").remove("sync_pending_removals").apply()
    }
    fun syncFavorites(){
        if(!api.hasApiKey||!syncEnabled||syncBusy)return
        syncBusy=true;syncNote="Reading account favorites…"
        syncJob=scope.launch{
            try{
                val local=saved.toList()
                val originalPrefs=prefs.getString("favorites","[]") ?: throw ApiException("Local favorites could not be read.")
                val raw=JSONArray(originalPrefs)
                require(raw.length()==local.size&&(0 until raw.length()).all{raw.getJSONObject(it).getString("id")==local[it].getString("id")})
                fun verifyUnchanged(){require(prefs.getBoolean("sync_enabled",false)&&prefs.getString("favorites","[]")==originalPrefs)}
                val account=api.favoriteAccountId()
                val previousAccount=prefs.getLong("sync_account",0L)
                if(previousAccount!=0L&&previousAccount!=account)throw ApiException("Account changed. Turn sync off and back on to merge safely.")
                val localIds=local.map{it.getString("id")}.toSet()
                require(localIds.size==local.size&&localIds.size<=10000&&localIds.all{syncGalleryId(it)!=null})
                val baseline=if(previousAccount==account)prefs.getStringSet("sync_baseline",null)?.toSet()else null
                require(baseline==null||baseline.all{syncGalleryId(it)!=null})
                val remote=api.favoriteSnapshot{page,pages->syncNote="Reading favorites · $page / $pages"}
                val plan=planFavoriteSync(localIds,remote.ids,baseline)
                // Only explicit heart toggles may authorize deletion on the remote account.
                val pending=prefs.getStringSet("sync_pending_removals",emptySet())!!.toSet()
                if(!pending.containsAll(plan.deleteRemote))throw ApiException("Local favorites changed outside sync. Turn sync off and back on to merge safely.")
                val imports=remote.galleries.filter{it.id in plan.download&&it.tagIds.none{id->blockedTags.any{it.id==id}}}.map{recordJson(it.withLanguage())}
                require(local.size+imports.size<=10000)
                verifyUnchanged()
                // Never delete local data merely because a gallery is missing from a list.
                val localRemovals=mutableSetOf<String>()
                val confirmedRemote=remote.ids.toMutableSet()
                for(id in plan.checkRemoteRemoval){
                    syncNote="Checking account changes…"
                    if(!api.checkFavorite(id))localRemovals.add(id)else confirmedRemote.add(id)
                }
                // Confirm real changes through the idempotent set/unset endpoints. No
                // changes to local storage until all network calls have succeeded.
                var done=0;val count=plan.upload.size+plan.deleteRemote.size
                for(id in plan.upload){
                    syncNote="Updating account favorites · ${done+1} / $count"
                    verifyUnchanged();api.setFavorite(id,true);confirmedRemote.add(id);done++
                }
                for(id in plan.deleteRemote){
                    syncNote="Updating account favorites · ${done+1} / $count"
                    verifyUnchanged();api.setFavorite(id,false);confirmedRemote.remove(id);done++
                }

                val merged=(imports+local.filter{it.getString("id") !in localRemovals}).distinctBy{it.getString("id")}
                require(merged.size<=10000)
                // Backup restore or connection reset invalidates a running sync. Settings
                // also blocks navigation/import while the user has a sync in progress.
                verifyUnchanged()
                val newBaseline=merged.map{it.getString("id")}.toSet().intersect(confirmedRemote)
                val now=System.currentTimeMillis()
                check(prefs.edit().putString("favorites",encodeRows(merged)).putStringSet("sync_baseline",newBaseline).putLong("sync_last",now).putLong("sync_account",account).remove("sync_pending_removals").commit())
                saved=merged;syncLast=now;syncNote="Favorites synchronized. ${imports.size} imported."
            }catch(e:CancellationException){
                syncNote="Sync cancelled. Local favorites kept; account changes may already have been applied. Sync again to reconcile."
                throw e
            }catch(e:Exception){
                syncNote=((e as? ApiException)?.message?:"Could not synchronize favorites.")+" Local list kept; retry to reconcile any account changes."
            }finally{syncBusy=false}
        }
    }
    fun savePosition(id:String,value:Int){if(settings.saveHistory){positions[id]=value;prefs.edit().putInt("position_"+id,value).apply()}}
    fun showDetail(g:Gallery,read:Boolean=false){randomJob?.cancel();pendingRead=read;detailList=LazyListState();selectedId=g.id}
    fun randomManga(){
        if(randomBusy||loading||tab!=Destination.SEARCH)return
        keyboard?.hide();focusManager.clearFocus()
        val q=(listOf(buildQuery())+blockedTags.map{"-"+it.term()}).filter{it.isNotBlank()}.joinToString(" ").ifBlank{"pages:>0"}
        val chosenSort=sort;val activeFilters=filters;val blocked=blockedTags.map{it.id}.toSet()
        randomBusy=true;error=""
        randomJob=scope.launch{
            try {
                val first=api.browse(chosenSort,q,1)
                fun eligible(result:ApiPage)=result.items.filter{g->g.tagIds.none{it in blocked}&&g.pages in activeFilters.min..activeFilters.max&&(!activeFilters.hideCompleted||!g.completed(positions))}
                var matches=emptyList<Gallery>();val visited=mutableSetOf<Int>()
                for(attempt in 0 until 4){
                    val p=kotlin.random.Random.nextInt(first.numPages.coerceAtLeast(1))+1
                    if(!visited.add(p))continue
                    matches=eligible(if(p==1)first else api.browse(chosenSort,q,p))
                    if(matches.isNotEmpty())break
                }
                val chosen=(if(matches.isEmpty())eligible(first)else matches).randomOrNull()
                if(chosen==null)error="No matching manga found in sampled pages. Refine filters or try again."
                else if(tab==Destination.SEARCH){pendingRead=false;detailList=LazyListState();selectedId=chosen.id}
            }catch(e:CancellationException){throw e}catch(e:Exception){error=(e as? ApiException)?.message?:"Could not find a random manga."}
            finally{randomBusy=false}
        }
    }
    fun begin(g:Gallery){if(g.pageUrls.isNotEmpty()){if(settings.saveHistory){val initial=g.resumePage(positions);history=(listOf(recordJson(g))+history.filter{it.optString("id")!=g.id}).take(100);prefs.edit().putString("history",encodeRows(history)).apply();savePosition(g.id,initial)};reading=true}}
    fun mark(g:Gallery,done:Boolean){
        if(!settings.saveHistory||g.pages<=0)return
        if(done){savePosition(g.id,g.pages-1);history=(listOf(recordJson(g))+history.filter{it.optString("id")!=g.id}).take(100)}
        else{positions.remove(g.id);prefs.edit().remove("position_"+g.id).apply();history=history.filter{it.optString("id")!=g.id}}
        prefs.edit().putString("history",encodeRows(history)).apply()
    }
    val favIds=saved.map{it.optString("id")}.toSet()

    LaunchedEffect(feed,homePage,homeRefresh,blockedTags){
        homeLoading=true;homeError=""
        if(homePage==1){homeGalleries=emptyList();homeTotalPages=1}
        try{
            val search=blockedTags.joinToString(" "){"-"+it.term()}
            val result=api.browse(feed,search,homePage)
            val visible=result.items.filter{g->g.tagIds.none{id->blockedTags.any{it.id==id}}}
            cdn=api.cdnConfig();homeGalleries=if(homePage==1)visible else (homeGalleries+visible).distinctBy{it.id}
            homeTotalPages=result.numPages
        }catch(e:CancellationException){throw e}catch(e:Exception){homeError=(e as? ApiException)?.message?: "Could not load catalog. Check your connection."}
        finally{homeLoading=false}
    }
    LaunchedEffect(tab==Destination.SEARCH,sort,submitted,page,refresh,blockedTags){
        if(tab!=Destination.SEARCH)return@LaunchedEffect
        if(restoreSearchOnce){restoreSearchOnce=false;loading=false;return@LaunchedEffect}
        loading=true;error=""
        if(page==1){galleries=emptyList();totalPages=1}
        try{
            val search=(listOf(submitted)+blockedTags.map{"-"+it.term()}).filter{it.isNotBlank()}.joinToString(" ")
            val result=api.browse(sort,search,page)
            val visible=result.items.filter{g->g.tagIds.none{id->blockedTags.any{it.id==id}}}
            cdn=api.cdnConfig();galleries=if(page==1)visible else (galleries+visible).distinctBy{it.id}
            totalPages=result.numPages
        }catch(e:CancellationException){throw e}catch(e:Exception){error=(e as? ApiException)?.message?: "Could not load catalog. Check your connection."}
        finally{loading=false}
    }
    // Debounced prefix search. Changing the draft invalidates in-flight results, but never fetches a page per keystroke.
    val showTagList=browseAll||tagDraft.isNotBlank()
    val desiredTagPrefix=tagPrefix(tagDraft,tagLetter)
    LaunchedEffect(tab==Destination.TAGS,showTagList,desiredTagPrefix,tagSort,tagLetter){
        if(tab!=Destination.TAGS||!showTagList){tagInputReady=false;return@LaunchedEffect}
        tagsRequested=true
        if(desiredTagPrefix!=tagSubmitted){
            tagInputReady=false
            if(desiredTagPrefix.isNotBlank())delay(350)
            tagSubmitted=desiredTagPrefix;tagPage=1;tagsRefresh++;tagInputReady=true
        }else{
            tagInputReady=true
        }
    }
    LaunchedEffect(tab==Destination.TAGS,showTagList,tagsRequested,tagInputReady,tagSubmitted,tagSort,tagPage,tagsRefresh){
        if(tab!=Destination.TAGS||!showTagList||!tagsRequested||!tagInputReady)return@LaunchedEffect
        tagsLoading=true;tagsError=""
        if(tagPage==1){tags=emptyList();tagTotalPages=1;tagPrefixLimited=false}
        try{
            val result=api.tags(tagSubmitted,tagSort,tagPage)
            tags=if(tagPage==1)result.items else (tags+result.items).distinctBy{it.id}
            tagTotalPages=result.numPages;tagPrefixLimited=result.prefixLimited
        }catch(e:CancellationException){throw e}catch(e:Exception){tagsError=(e as? ApiException)?.message?: "Could not load tags."}
        finally{tagsLoading=false}
    }
    LaunchedEffect(selectedId){
        val id=selectedId
        if(id!=null&&detail?.gallery?.id==id)return@LaunchedEffect
        detail=null;detailError=""
        if(id!=null){
            try{val result=api.detail(id);if(result.gallery.tagIds.any{tagId->blockedTags.any{it.id==tagId}}){detailError="This gallery is hidden by blocked tags.";pendingRead=false}else{detail=result;if(pendingRead){begin(result.gallery);pendingRead=false}}}catch(e:CancellationException){throw e}catch(e:Exception){detailError=(e as? ApiException)?.message?:"Could not load gallery."}
        }
    }
    fun closeTagBrowser(){browseAll=false;tagDraft="";tagLetter="All";tagPage=1;tagInputReady=false;keyboard?.hide();focusManager.clearFocus();scope.launch{tagsList.scrollToItem(0)}}
    BackHandler(enabled=reading||selectedId!=null||tab!=Destination.HOME){
        if(reading)reading=false else if(selectedId!=null){closeDetail()}else if(tab==Destination.TAGS&&builderSnapshot!=null)cancelBuilder()else if(tab==Destination.TAGS&&showTagList)closeTagBrowser()else if(tab==Destination.SEARCH)closeSearch()else activate(Destination.HOME)
    }
    if(showSettings){
        SettingsScreen({showSettings=false},{clearHistory()},disconnect=if(api.hasApiKey)disconnect else null,syncBusy=syncBusy,accountSync={
            if(api.hasApiKey)FavoriteSyncSettings(syncEnabled,syncBusy,syncNote,syncLast,{setSyncEnabled(it)},{syncFavorites()},{syncJob?.cancel()})
            else {
                Text("Favorites are saved on this device. Connect your own API key to synchronize with your account.",color=MUTED,style=MaterialTheme.typography.bodySmall)
                VelvetAction("Connect API key",connect,Modifier.fillMaxWidth(),primary=true)
            }
        },onConnectApi=connect,onOfflineDemo=offlineDemo,connectionNote=connectionNote);return
    }
    val d=detail
    if(selectedId!=null){
        if(d==null) {
            Scaffold(containerColor=BG,topBar={TopAppBar(title={Text("Gallery")},navigationIcon={IconButton(onClick={selectedId=null}){Icon(Icons.Filled.ArrowBack,"Back")}})}) {
                Box(Modifier.padding(it).fillMaxSize(),contentAlignment=Alignment.Center){
                    if(detailError.isNotBlank())Text(detailError,color=ACCENT,modifier=Modifier.padding(20.dp))else CircularProgressIndicator()
                }
            }
        }else if(reading)ReaderScreen(d.gallery,if(settings.saveHistory) d.gallery.resumePage(positions) else 0,{savePosition(d.gallery.id,it)},{reading=false})
        else DetailScreen(d.gallery,d.gallery.id in favIds,if(settings.saveHistory)positions[d.gallery.id]?:0 else 0,
            {closeDetail()},{favorite(d.gallery)},{begin(d.gallery)},{t->
                if(blockedTags.none{it.id==t.id}){
                    if(detailReturns.size>=12)detailReturns.removeAt(0)
                    detailReturns.add(DetailSearchReturn(d,detailList,tab,searchReturn,query,submitted,included,excluded,
                        filters,sort,galleries,page,totalPages,searchGrid.firstVisibleItemIndex,searchGrid.firstVisibleItemScrollOffset,error))
                    included=listOf(t);excluded=emptyList();query="";filters=CatalogFilters();recordUsage(listOf(t));closeDetail();applySearch()
                }
            },completed=d.gallery.completed(positions),metadata=d.tags,listState=detailList)
        return
    }
    Scaffold(containerColor=BG,topBar={
        EditorialHeader(tab,if(api.hasApiKey)"API key saved" else "Guest mode",{focusSearch=true;activate(Destination.SEARCH)},{closeSearch()},{showSettings=true},builderSnapshot!=null&&tab==Destination.TAGS,{cancelBuilder()},tagBrowserOpen=browseAll,onTagBrowserBack={closeTagBrowser()})
    },bottomBar={if(builderSnapshot==null)EditorialNavigation(tab){keyboard?.hide();focusManager.clearFocus();focusSearch=false;activate(it)}
    }){insets->
        Column(Modifier.padding(insets).fillMaxSize()){
            if(tab==Destination.HOME){
                EditorialFeeds(feed){feed=it;homePage=1;homeRefresh++;scope.launch{homeGrid.scrollToItem(0)}}
                Text(if(feed==Feed.LATEST)"Latest releases" else "Popular · "+feed.tabLabel,
                    modifier=Modifier.padding(start=10.dp,top=9.dp,bottom=9.dp),fontSize=11.sp,color=MUTED,fontWeight=FontWeight.Medium)
            }
            if(tab==Destination.SEARCH){
                Row(Modifier.fillMaxWidth().padding(end=10.dp),verticalAlignment=Alignment.CenterVertically){
                    EditorialSearchField(query,{query=it;randomJob?.cancel()},UNIFIED_SEARCH_HINT,{submitUnified()},autoFocus=focusSearch,showSubmit=true,onAutoFocusConsumed={focusSearch=false},modifier=Modifier.weight(1f),onClear={query="";applySearch()})
                    SearchFilterButton(filters,false,tagCount=included.size+excluded.size,onBuildTags={openBuilder()},onRandom={randomManga()},randomEnabled=!randomBusy&&!loading){filters=it;applySearch()}
                }
                SelectedTagsRow(included,excluded,{it.name},{t,positive->if(positive)included=included.filter{it.id!=t.id}else excluded=excluded.filter{it.id!=t.id};applySearch()})
                SearchRankingTabs(sort){sort=it;applySearch()}
                if(randomBusy)LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
            }
            val currentError=when(tab){Destination.HOME->homeError;Destination.SEARCH->error;Destination.TAGS->if(showTagList)tagsError else "";else->""}
            if(currentError.isNotBlank()){
                Surface(color=ACTIVE,shape=RoundedCornerShape(4.dp),modifier=Modifier.padding(14.dp).fillMaxWidth()){
                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text(currentError,color=ACCENT,fontSize=13.sp);VelvetAction("Retry",{
                        when(tab){Destination.HOME->homeRefresh++;Destination.SEARCH->refresh++;Destination.TAGS->tagsRefresh++;else->{}}
                    },compact=true)}
                }
            }
            when(tab){
                Destination.HOME,Destination.SEARCH-> {
                    val home=tab==Destination.HOME
                    val items=if(home)homeGalleries else galleries
                    val busy=if(home)homeLoading else loading
                    val currentPage=if(home)homePage else page
                    val lastPage=if(home)homeTotalPages else totalPages
                    val visible=if(home)items else items.filter{g->g.pages in filters.min..filters.max&&(!filters.hideCompleted||!g.completed(positions))}
                    val more:()->Unit={if(home){if(!homeLoading){homeLoading=true;homePage++}}else if(!loading){loading=true;page++}}
                    if(busy&&items.isEmpty())Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
                    else {
                        GalleryGrid(visible.map{it.withLanguage()},favIds,positions,{showDetail(it)},{favorite(it)},footer={
                            if(busy)Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
                            else if(currentError.isBlank()&&currentPage<lastPage)VelvetAction("Load more",more,Modifier.fillMaxWidth())
                        },onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},
                        onNearEnd=if(!busy&&currentError.isBlank()&&currentPage<lastPage&&visible.isNotEmpty())more else null,
                        gridState=if(home)homeGrid else searchGrid)
                    }
                }
                Destination.TAGS->{
                    val builder=builderSnapshot!=null
                    val matching=tags.filter{matchesTagPrefix(it.name,tagDraft,tagLetter)}
                    val visibleTags=if(tagSubmitted.isBlank())matching else if(tagSort==TagSort.NAME)matching.sortedBy{it.name.lowercase()} else matching.sortedWith(compareByDescending<ApiTag>{it.count}.thenBy{it.name.lowercase()})
                    val canLoad=showTagList&&tagInputReady&&!tagsLoading&&tagsError.isBlank()&&tagSubmitted.isBlank()&&tagPage<tagTotalPages
                    val loadMore:()->Unit={if(tagInputReady&&!tagsLoading&&tagsError.isBlank()&&tagSubmitted.isBlank()&&tagPage<tagTotalPages){tagsLoading=true;tagPage++}}
                    val nearEnd by rememberUpdatedState(loadMore)
                    LaunchedEffect(tagsList,visibleTags.size,canLoad){
                        if(canLoad&&visibleTags.isNotEmpty())snapshotFlow{(tagsList.layoutInfo.visibleItemsInfo.lastOrNull()?.index?:-1)>=visibleTags.size-3}.collect{if(it)nearEnd()}
                    }
                    // The input is fixed in the parent column; only the register scrolls.
                    EditorialSearchField(tagDraft,{next->
                        tagLetter="All";tagDraft=next;tagInputReady=tagPrefix(next,"All")==tagSubmitted
                        scope.launch{tagsList.scrollToItem(0)}
                    },"Find tags…",{
                        tagSubmitted=tagPrefix(tagDraft,tagLetter);tagPage=1;tagsRefresh++;tagInputReady=true;scope.launch{tagsList.scrollToItem(0)}
                    },autoFocus=focusTagSearch,onAutoFocusConsumed={focusTagSearch=false})
                    LazyColumn(Modifier.weight(1f),state=tagsList,contentPadding=PaddingValues(horizontal=10.dp,vertical=4.dp)){
                        item(key="tag-tools"){
                            Column{
                                if(builder)TagBuilderPanel(included,excluded,{it.name},{t,positive->if(positive)included=included.filter{it.id!=t.id}else excluded=excluded.filter{it.id!=t.id}})
                                if(!showTagList){
                                    BrowseAllTags(false){browseAll=true;scope.launch{tagsList.scrollToItem(0)}}
                                    TagManagementGroup{
                                        FavoriteTagWrap(favoriteTags.filter{t->blockedTags.none{it.id==t.id}},{it.name},{t->builder&&included.any{it.id==t.id}}){if(builder)quick(it) else browseTag(it)}
                                        if(!builder){HorizontalDivider(color=LINE);BlockedTagWrap(blockedTags,{it.name}){block(it)}}
                                    }
                                }
                                if(builder&&browseAll)BrowseAllTags(true){closeTagBrowser()}
                                if(builder)TagGuide()
                                if(showTagList){
                                    TagIndexControls(tagSort,tagLetter,{next->
                                        if(next!=tagSort){
                                            if(next==TagSort.POPULAR)tagLetter="All"
                                            tagInputReady=tagPrefix(tagDraft,tagLetter)==tagSubmitted
                                            tagSort=next;tagPage=1;tagsRefresh++;scope.launch{tagsList.scrollToItem(0)}
                                        }
                                    },{nextLetter->
                                        val nextDraft=if(nextLetter!="All")"" else tagDraft
                                        tagInputReady=tagPrefix(nextDraft,nextLetter)==tagSubmitted;tagLetter=nextLetter;tagDraft=nextDraft;tagPage=1;if(nextLetter!="All")browseAll=true
                                        scope.launch{tagsList.scrollToItem(0)}
                                    })
                                    if(tagPrefixLimited&&tagInputReady)Text("Up to 50 prefix matches. Type more to narrow your search.",fontSize=11.sp,color=MUTED,modifier=Modifier.padding(4.dp))
                                    if(tagInputReady&&visibleTags.isNotEmpty())TagRegisterHeading(builder)
                                }
                            }
                        }
                        if(showTagList&&(!tagInputReady||tagsLoading&&tags.isEmpty()))item{Text("Finding tags…",color=MUTED,modifier=Modifier.padding(12.dp))}
                        else if(showTagList) {
                            itemsIndexed(visibleTags,key={_,t->"tag-"+t.id}){index,t->
                                val initial=tagSectionInitial(t.name)
                                val section=if(tagSort==TagSort.NAME&&(index==0||tagSectionInitial(visibleTags[index-1].name)!=initial))initial else null
                                val blocked=blockedTags.any{it.id==t.id}
                                val starred=favoriteTags.any{it.id==t.id}
                                TagRegisterRow(t.name,t.count,blocked,builder,{browseTag(t)},section,kind=t.type.takeUnless{it=="tag"}){
                                    TagIconButton(if(starred)Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        if(starred)"Remove favorite tag "+t.name else "Favorite tag "+t.name,starred,GOLD,ACTIVE){star(t)}
                                    if(builder){
                                        TagSignButton(true,included.any{it.id==t.id},!blocked){included=if(included.any{it.id==t.id})included.filter{it.id!=t.id}else included+t;excluded=excluded.filter{it.id!=t.id}}
                                        TagSignButton(false,excluded.any{it.id==t.id}){excluded=if(excluded.any{it.id==t.id})excluded.filter{it.id!=t.id}else excluded+t;included=included.filter{it.id!=t.id}}
                                    }
                                    TagIconButton(Icons.Outlined.Block,if(blocked)"Unblock "+t.name else "Block "+t.name,blocked,ACCENT,ACTIVE){block(t)}
                                }
                            }
                            if(visibleTags.isEmpty()&&!tagsLoading) item{Text("No matching tags.",color=MUTED,modifier=Modifier.padding(16.dp))}
                            if(tagsLoading)item{Box(Modifier.fillMaxWidth().padding(8.dp),contentAlignment=Alignment.Center){CircularProgressIndicator()}}
                            else if(canLoad)item{VelvetAction("Load more",loadMore,Modifier.fillMaxWidth())}
                        }
                    }
                    if(builder)TagBuilderActions(included.size+excluded.size,{included=emptyList();excluded=emptyList()},{applySearch()})
                }
                Destination.FAVORITES->{
                    val ordered=saved.mapNotNull{runCatching{savedGallery(it,cdn)}.getOrNull()}
                    FavoriteSortBar(favoriteSort,ordered.size){favoriteSort=it;prefs.edit().putString("favorite_sort",it.name).apply();scope.launch{favoritesGrid.scrollToItem(0)}}
                    GalleryGrid(sortFavorites(ordered,favoriteSort,history.map{it.optString("id")}),favIds,positions,{showDetail(it)},{favorite(it)},"No favorites yet",onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},gridState=favoritesGrid)
                }
                Destination.HISTORY->GalleryGrid(history.mapNotNull{runCatching{savedGallery(it,cdn)}.getOrNull()},favIds,positions,{showDetail(it)},{favorite(it)},"No reading history yet",onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},gridState=historyGrid)
            }
        }
    }
}

