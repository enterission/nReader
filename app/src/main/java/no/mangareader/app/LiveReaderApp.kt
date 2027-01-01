package no.mangareader.app

import android.content.Context
import android.content.SharedPreferences
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
                CredentialLoad.Missing->client=LiveApi(context=context)
                CredentialLoad.Unavailable->{
                    note="The saved API key could not be unlocked. You can enter a new key or forget the saved key."
                    recovery=true;client=LiveApi(context=context)
                }
                is CredentialLoad.Available->client=LiveApi(saved.credential.key,saved.credential.contact,context)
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
                client=LiveApi(context=context);showCredentialForm=recovery
            }finally{busy=false}
        }
    }
    // Back from the live home now exits normally; it must never forget a saved key.
    fun closeCredentialForm(){showCredentialForm=false;key="";contact="";if(!recovery)note=""}
    BackHandler(enabled=demo||busy||showCredentialForm){if(!busy){if(showCredentialForm)closeCredentialForm() else demo=false}}
    val api=client
    val covers=remember(api,demo){CoverPreviews()}
    CompositionLocalProvider(LocalCoverPreviews provides covers){ SharedCoverShimmer {
    SideEffect { onCredentialScreenChanged(!initialized||busy||showCredentialForm) }
    if(!initialized){
        StartupSignature(LocalMediaActive.current)
    } else if(busy){
        Surface(color=BG,modifier=Modifier.fillMaxSize()){
            Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                CircularProgressIndicator()
                Text(if(!initialized)"Checking saved connection…" else "Updating saved connection…",color=MUTED,modifier=Modifier.padding(top=12.dp))
            }
        }
    } else if(!showCredentialForm&&!LocalLibraryExtras.current.storageReadable) LocalLibraryRecovery()
    else if(!showCredentialForm && demo) ReaderApp(DemoSource,onConnectApi={showCredentialForm=true},onReturnLive={demo=false})
    else if(!showCredentialForm && api!=null) {
        androidx.compose.runtime.key(api){
            val prefs=remember{context.getSharedPreferences("reader_live",Context.MODE_PRIVATE)}
            var initial by remember(prefs){mutableStateOf<Result<LiveStoredRows>?>(null)}
            LaunchedEffect(prefs){
                initial=withContext(Dispatchers.IO){runCatching{readLiveStoredRows(prefs)}}
            }
            val loaded=initial
            if(loaded==null){
                StartupSignature(LocalMediaActive.current)
            }else if(loaded.isFailure||!LocalLibraryExtras.current.storageReadable){
                LocalLibraryRecovery()
            }else{
                LiveReaderApp(api,disconnect={forget()},connect={showCredentialForm=true},offlineDemo={demo=true},connectionNote=note,networkEnabled=allowRestore&&LocalMediaActive.current,initial=loaded.getOrThrow())
            }
        }
    } else Surface(color=BG,modifier=Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()){
            CompactBackHeader("API connection",{closeCredentialForm()})
            Column(Modifier.weight(1f).fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=10.dp),
                verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Box(Modifier.size(44.dp).clip(VELVET_RADIUS).background(ACTIVE),contentAlignment=Alignment.Center){
                    Icon(Icons.Outlined.Key,null,tint=ACCENT)
                }
                Column(Modifier.weight(1f)){
                    Text("Connect your account",fontSize=20.sp,fontWeight=FontWeight.Bold)
                    Text("Connect your nhentai.net API key to sync favorites with your account. You can continue using nReader without connecting an account.",fontSize=12.sp,color=MUTED)
                }
            }
            OutlinedTextField(key,{key=it.take(2048)},modifier=Modifier.fillMaxWidth(),label={Text("Paste API key")},colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=ACCENT,unfocusedBorderColor=VELVET_BORDER,focusedContainerColor=PANEL,unfocusedContainerColor=PANEL),shape=VELVET_RADIUS,singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
            Text("Your key is encrypted on this device and used automatically next time. It is never uploaded to us.",color=MUTED,fontSize=12.sp,modifier=Modifier.padding(vertical=2.dp))
            if(note.isNotBlank())Text(note,color=ACCENT,style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(bottom=8.dp))
            VelvetAction("Connect API key",{
                if(!busy){
                    val submitted=key.trim();val submittedContact=contact
                    busy=true;note=""
                    scope.launch{
                        try{
                            if(store.save(submitted,submittedContact)){
                                resetSync()
                                client=LiveApi(submitted,submittedContact,context)
                                key="";contact="";recovery=false;showCredentialForm=false;demo=false
                            }else{
                                recovery=true
                                note="Could not securely save your key. Try again or forget the previous saved key. No unencrypted key will be stored."
                            }
                        }finally{busy=false}
                    }
                }
            },Modifier.fillMaxWidth(),primary=true,enabled=validApiKey(key.trim()))
            var instructionsOpen by remember{mutableStateOf(true)}
            HorizontalDivider(color=LINE)
            Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clickable{instructionsOpen=!instructionsOpen},verticalAlignment=Alignment.CenterVertically){
                Text("How to connect",fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                Icon(if(instructionsOpen)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null,tint=MUTED)
            }
            if(instructionsOpen)ApiKeyInstructions()
            if(recovery)TextButton(onClick={forget()},modifier=Modifier.fillMaxWidth()){Text("Forget saved API key")}
            var advancedOpen by remember{mutableStateOf(false)}
            HorizontalDivider(color=LINE)
            Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clickable{advancedOpen=!advancedOpen},verticalAlignment=Alignment.CenterVertically){
                Text("Advanced",color=MUTED,fontSize=12.sp,modifier=Modifier.weight(1f))
                Icon(if(advancedOpen)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null,tint=MUTED)
            }
            if(advancedOpen)OutlinedTextField(contact,{contact=it.take(160)},modifier=Modifier.fillMaxWidth(),label={Text("Contact URL for API (optional)")},
                colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=ACCENT,unfocusedBorderColor=VELVET_BORDER),shape=VELVET_RADIUS,singleLine=true)
            }
        }
    }
    }
    }
}

internal const val MAX_SAVED_TAG_IDS=2048
/** Saved row with its original JSON (including unknown fields) and parsed metadata. The
 * register still uses the exact same JSON array and synchronous preference ordering. */
private data class SavedLiveRow(val gallery:Gallery,val json:String){
    val id:String get()=gallery.id
    fun withCdn(cdn:ApiCdn?)=if(cdn==null)gallery else gallery.copy(thumbnailUrl=cdn.url(gallery.thumbnailPath,true))
}
private fun savedTagIds(o:JSONObject):Set<Long>{
    val a=o.optJSONArray("tag_ids")?:return emptySet()
    if(a.length()>MAX_SAVED_TAG_IDS)return emptySet()
    val ids=(0 until a.length()).map{a.optLong(it,-1)}
    return if(ids.any{it<=0})emptySet()else ids.toSet()
}
private fun parseSavedRow(o:JSONObject):SavedLiveRow{
    val id=o.getString("id");require(syncGalleryId(id)!=null);o.getInt("pages")
    val g=Gallery(id,o.getString("title"),"",emptyList(),o.optInt("pages"),0,0,0,0,0,0,
        thumbnailPath=o.optString("thumbnail"),live=true,language=o.optString("language"),tagIds=savedTagIds(o))
    return SavedLiveRow(g,o.toString())
}
private fun recordRow(g:Gallery)=parseSavedRow(JSONObject().put("id",g.id).put("title",g.title).put("pages",g.pages).put("thumbnail",g.thumbnailPath).put("language",g.language)
    .put("tag_ids",JSONArray(g.tagIds.takeIf{it.size<=MAX_SAVED_TAG_IDS}?.filter{it>0}?:emptyList<Long>())))
private fun encodeSavedRows(rows:List<SavedLiveRow>)=joinEncodedRows(rows.map{it.json})
private data class LiveStoredRows(val favorites:List<SavedLiveRow>,val history:List<SavedLiveRow>,
    val starred:List<ApiTag>,val blocked:List<ApiTag>,val positions:Map<String,Int>)
private fun readLiveStoredRows(prefs:SharedPreferences):LiveStoredRows{
    fun rows(key:String):List<JSONObject>{
        val a=JSONArray(prefs.getString(key,"[]")?:error("Local register unavailable"))
        return (0 until a.length()).map{a.getJSONObject(it)}
    }
    fun galleries(key:String)=rows(key).map(::parseSavedRow)
    fun tags(key:String)=rows(key).map(::parseTag).also{list->require(list.all{it.id>0&&it.type.matches(Regex("[a-zA-Z_]+"))&&it.name.isNotBlank()})}
    val positions=prefs.all.mapNotNull{(name,value)->if(name.startsWith("position_")&&value is Int)name.removePrefix("position_") to value else null}.toMap()
    return LiveStoredRows(galleries("favorites"),galleries("history"),tags("tag_favorites"),tags("blocked_tags"),positions)
}
@Composable private fun LocalLibraryRecovery(){
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp)){
        Text("Local library unavailable",fontSize=20.sp,fontWeight=FontWeight.SemiBold)
        Text("A private library register could not be read. Your existing data has not been replaced. Restore a known good backup to recover it.",color=MUTED,modifier=Modifier.padding(vertical=10.dp))
        BackupSettings()
    }
}
private fun encodeRows(rows:List<JSONObject>)=JSONArray().apply{rows.forEach{put(it)}}.toString()
private fun tagJson(t:ApiTag)=JSONObject().put("id",t.id).put("type",t.type).put("name",t.name).put("count",t.count)
private fun parseTag(o:JSONObject)=ApiTag(o.getLong("id"),o.getString("type"),o.getString("name"),o.optInt("count"))
private data class RelatedReturn(val detail:ApiDetail,val scroll:LazyListState)
private data class DetailSearchReturn(
    val detail:ApiDetail,val detailList:LazyListState,val tab:Destination,val searchReturn:Destination,
    val query:String,val submitted:String,val included:List<ApiTag>,val excluded:List<ApiTag>,
    val filters:CatalogFilters,val sort:Feed,val galleries:List<Gallery>,val page:Int,val totalPages:Int,
    val firstIndex:Int,val firstOffset:Int,val error:String,val related:List<RelatedReturn>,val advanced:Boolean
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable private fun LiveReaderApp(api:LiveApi,disconnect:()->Unit,connect:()->Unit,offlineDemo:()->Unit,connectionNote:String,networkEnabled:Boolean,initial:LiveStoredRows) {
    val settings=LocalReaderSettings.current
    val extras=LocalLibraryExtras.current
    val ctx=LocalContext.current
    val prefs=remember{ctx.getSharedPreferences("reader_live",Context.MODE_PRIVATE)}
    var tab by remember{mutableStateOf(Destination.HOME)}
    var focusSearch by remember{mutableStateOf(false)}
    var searchReturn by remember{mutableStateOf(Destination.HOME)}
    val homeMerge=remember{PagedRowIndex<Gallery,String>{it.id}}
    val searchMerge=remember{PagedRowIndex<Gallery,String>{it.id}}
    val personalMerge=remember{PagedRowIndex<Gallery,String>{it.id}}
    val tagMerge=remember{PagedRowIndex<ApiTag,Long>{it.id}}
    val homeGrid=rememberLazyGridState()
    val latestGrid=rememberLazyGridState()
    val latestMerge=remember{PagedRowIndex<Gallery,String>{it.id}}
    val personalGrid=rememberLazyGridState()
    var personalOpen by remember{mutableStateOf(false)}
    var personalGeneration by remember{mutableIntStateOf(0)}
    var personalRequest by remember{mutableIntStateOf(0)}
    var personalLoaded by remember{mutableIntStateOf(-1)}
    var personalSession by remember{mutableStateOf<PersonalFeedSession?>(null)}
    var personalSessionKey by remember{mutableStateOf<List<Any>?>(null)}
    var personalRows by remember{mutableStateOf(listOf<Gallery>())}
    var personalReasons by remember{mutableStateOf(emptyMap<String,String>())}
    var personalBusy by remember{mutableStateOf(false)}
    var personalMore by remember{mutableStateOf(false)}
    var personalAutoMore by remember{mutableStateOf(false)}
    var personalNote by remember{mutableStateOf("")}
    var personalLanguages by remember{mutableStateOf(emptySet<String>())}
    var previouslySuggested by remember{mutableStateOf(emptyList<String>())}
    var forcePersonalRefresh by remember{mutableStateOf(false)}
    fun invalidateHistoryRecommendations(){
        personalMerge.clear();personalSession=null;personalSessionKey=null
        personalRows=emptyList();personalReasons=emptyMap();previouslySuggested=emptyList()
        personalGeneration++;personalRequest=0;personalLoaded=-1
        personalMore=false;personalAutoMore=false;personalNote="";personalBusy=personalOpen;forcePersonalRefresh=false
    }
    var observedHistoryMode by remember{mutableStateOf(settings.saveHistory)}
    LaunchedEffect(settings.saveHistory){
        if(observedHistoryMode!=settings.saveHistory){observedHistoryMode=settings.saveHistory;invalidateHistoryRecommendations()}
    }
    fun openPersonal(refresh:Boolean=true,clear:Boolean=false,fresh:Boolean=false){
        forcePersonalRefresh=fresh
        if(refresh)previouslySuggested=(personalRows.map{it.id}+previouslySuggested).distinct().take(240)
        personalMerge.clear();personalOpen=true;personalGeneration++;personalRequest=0;personalLoaded=-1;personalSession=null
        personalNote="";personalMore=false;personalAutoMore=false;personalBusy=true
        if(clear){personalRows=emptyList();personalReasons=emptyMap()}
    }

    val searchGrid=rememberLazyGridState()
    val favoritesGrid=rememberLazyGridState()
    val historyGrid=rememberLazyGridState()
    val tagsList=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val offline=remember(ctx.applicationContext){OfflineDownloads(ctx.applicationContext)}
    val downloadsGrid=rememberLazyGridState()
    var librarySection by remember{mutableStateOf(LibrarySection.FAVORITES)}
    var collectionId by remember{mutableStateOf<String?>(null)}
    val showDownloads=librarySection==LibrarySection.DOWNLOADS
    var offlineScanRequested by remember{mutableStateOf(false)}
    var offlineReady by remember{mutableStateOf(false)}
    var offlineScanned by remember{mutableStateOf(false)}
    var scannedCompletion by remember{mutableLongStateOf(-1L)}
    var downloads by remember{mutableStateOf(listOf<OfflineEntry>())}
    val transferState by OfflineTransfer.summary.collectAsState(initial=OfflineTransfer.currentSummary())
    val downloadId=transferState.activeId
    var offlineNote by remember{mutableStateOf("")}
    var offlineNoteId by remember{mutableStateOf<String?>(null)}
    var confirmDownload by remember{mutableStateOf<ApiDetail?>(null)}
    var confirmDelete by remember{mutableStateOf<OfflineEntry?>(null)}
    var permissionRequest by remember{mutableStateOf<ApiDetail?>(null)}
    var deleting by remember{mutableStateOf(false)}
    // Backgrounding/locking the UI must not cancel a user-authorized foreground-service job.
    LaunchedEffect(networkEnabled,offlineScanRequested,transferState.completion){
        if(!networkEnabled){confirmDownload=null;confirmDelete=null;return@LaunchedEffect}
        if(!offlineScanRequested&&transferState.completion==0L)return@LaunchedEffect
        if(offlineReady&&scannedCompletion==transferState.completion)return@LaunchedEffect
        try{
            val completion=transferState.completion
            val entry=transferState.completedEntry
            downloads=if(offlineReady&&completion==scannedCompletion+1&&entry!=null){
                // Service already validated and published this completed entry. A missed
                // completion or initial launch still uses a full validated scan.
                (listOf(entry.asIndex())+downloads.filterNot{it.detail.gallery.id==entry.detail.gallery.id}).sortedByDescending{it.completedAt}
            }else offline.scan()
            offlineReady=true;offlineScanned=true;scannedCompletion=completion
        }
        catch(e:CancellationException){throw e}
        catch(_:Exception){offlineReady=false;offlineScanned=true;offlineNote="Private download storage is unavailable."}
    }
    LaunchedEffect(transferState.token,transferState.note){
        if(transferState.id!=null){offlineNote=transferState.note;offlineNoteId=transferState.id}
    }
    fun startDownload(d:ApiDetail){
        if(!networkEnabled||!offlineReady||downloadId!=null||deleting||downloads.any{it.detail.gallery.id==d.gallery.id})return
        offlineNote="";offlineNoteId=d.gallery.id
        OfflineTransfer.start(ctx,d)
    }
    val notificationPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){
        permissionRequest?.let{candidate->permissionRequest=null;startDownload(candidate)}
    }
    fun requestDownload(d:ApiDetail){
        val noticePrefs=ctx.getSharedPreferences("reader_download_options",Context.MODE_PRIVATE)
        if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(ctx,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&
            !noticePrefs.getBoolean("notification_requested",false)){
            noticePrefs.edit().putBoolean("notification_requested",true).apply()
            permissionRequest=d
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }else startDownload(d)
    }
    val keyboard=LocalSoftwareKeyboardController.current
    val focusManager=LocalFocusManager.current
    var feed by remember{mutableStateOf(Feed.TODAY)}
    var homeLanguages by remember{mutableStateOf(emptySet<String>())}
    var query by remember{mutableStateOf("")}
    var sort by remember{mutableStateOf(Feed.LATEST)}
    var filters by remember{mutableStateOf(CatalogFilters())}
    var submitted by remember{mutableStateOf("")}
    var browseAll by remember{mutableStateOf(false)}
    var savedTagView by remember{mutableStateOf(SavedTagView.NONE)}
    var savedCreatorKind by remember{mutableStateOf<String?>(null)}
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
    var advancedSearch by remember{mutableStateOf(false)}
    var builderSnapshot by remember{mutableStateOf<Pair<List<ApiTag>,List<ApiTag>>?>(null)}
    var builderFiltersSnapshot by remember{mutableStateOf<CatalogFilters?>(null)}
    var builderTagView by remember{mutableStateOf<TagBrowserView?>(null)}
    var builderOrigin by remember{mutableStateOf(Destination.SEARCH)}
    var trendingFeed by remember{mutableStateOf(Feed.TODAY)}
    fun restoreTagView(){builderTagView?.let{browseAll=it.browseAll;tagDraft=it.query;tagLetter=it.letter;tagSort=it.sort;savedTagView=it.saved};builderTagView=null}
    var tags by remember{mutableStateOf(listOf<ApiTag>())}
    var showSettings by remember{mutableStateOf(false)}
    var blockedTags by remember{mutableStateOf(initial.blocked)}
    val storedFavoriteTags=initial.starred
    var favoriteTags by remember{mutableStateOf(cleanFavoriteTags(storedFavoriteTags,blockedTags){it.id})}
    val blockedIds=remember(blockedTags){blockedTags.map{it.id}.toSet()}
    LaunchedEffect(Unit){if(storedFavoriteTags!=favoriteTags)prefs.edit().putString("tag_favorites",encodeRows(favoriteTags.map{tagJson(it)})).apply()}
    var saved by remember{mutableStateOf(initial.favorites)}
    var syncEnabled by remember{mutableStateOf(api.hasApiKey&&prefs.getBoolean("sync_enabled",false))}
    var syncBusy by remember{mutableStateOf(false)}
    var syncNote by remember{mutableStateOf("")}
    var syncLast by remember{mutableStateOf(prefs.getLong("sync_last",0L))}
    var syncJob by remember{mutableStateOf<Job?>(null)}
    var favoriteSort by remember{mutableStateOf(runCatching{FavoriteSort.valueOf(prefs.getString("favorite_sort","RECENT")!!)}.getOrDefault(FavoriteSort.RECENT))}
    var history by remember{mutableStateOf(initial.history)}
    val positions=remember{mutableStateMapOf<String,Int>().apply {
        putAll(initial.positions)
    }}
    var cdn by remember{mutableStateOf<ApiCdn?>(null)}
    var languageNames by remember{mutableStateOf(mapOf<Long,String>())}
    fun Gallery.withLanguage():Gallery{
        if(language.isNotBlank()||languageNames.isEmpty())return this
        val resolved=tagIds.mapNotNull{languageNames[it]}.joinToString(", ")
        return if(resolved.isEmpty())this else copy(language=resolved)
    }
    var galleries by remember{mutableStateOf(listOf<Gallery>())}
    var homeGalleries by remember{mutableStateOf(listOf<Gallery>())}
    var homeLoadedKey by remember{mutableStateOf<Pair<Feed,String>?>(null)}
    var homeDisplayedKey by remember{mutableStateOf<Pair<Feed,String>?>(null)}
    var searchLoadedKey by remember{mutableStateOf<Pair<Feed,String>?>(null)}
    var searchArmed by remember{mutableStateOf(false)}
    var homeLoadedPage by remember{mutableIntStateOf(0)}
    var homeLoadedRefresh by remember{mutableIntStateOf(-1)}
    var homeInactiveAt by remember{mutableLongStateOf(0L)}
    val homePreviewCache=remember{SessionCache<Pair<Feed,String>,ApiPage>(5,90_000L)}
    var searchLoadedPage by remember{mutableIntStateOf(0)}
    var searchLoadedRefresh by remember{mutableIntStateOf(-1)}
    var homePage by remember{mutableIntStateOf(1)}
    var homeTotalPages by remember{mutableIntStateOf(1)}
    var homeRefresh by remember{mutableIntStateOf(0)}
    var homeLoading by remember{mutableStateOf(false)}
    var firstHomeResolved by remember{mutableStateOf(false)}
    var homeAutoMore by remember{mutableStateOf(true)}
    var searchAutoMore by remember{mutableStateOf(true)}
    var homeError by remember{mutableStateOf("")}
    // Latest is an independent Tags destination. Opening it cannot replace Home rows or position.
    var latestRows by remember{mutableStateOf(listOf<Gallery>())}
    var latestDisplayedQuery by remember{mutableStateOf<String?>(null)}
    var latestLoadedQuery by remember{mutableStateOf<String?>(null)}
    var latestPage by remember{mutableIntStateOf(1)}
    var latestLoadedPage by remember{mutableIntStateOf(0)}
    var latestTotalPages by remember{mutableIntStateOf(1)}
    var latestRefresh by remember{mutableIntStateOf(0)}
    var latestLoadedRefresh by remember{mutableIntStateOf(-1)}
    var latestInactiveAt by remember{mutableLongStateOf(0L)}
    var latestLoading by remember{mutableStateOf(false)}
    var latestAutoMore by remember{mutableStateOf(true)}
    var latestError by remember{mutableStateOf("")}
    var tagsLoading by remember{mutableStateOf(false)}
    var tagsError by remember{mutableStateOf("")}
    var tagsRefresh by remember{mutableIntStateOf(0)}
    var tagsRequested by remember{mutableStateOf(false)}
    var loadedTagsKey by remember{mutableStateOf<List<Any>?>(null)}
    var tagErrorKey by remember{mutableStateOf<List<Any>?>(null)}
    var tagRowsKey by remember{mutableStateOf<Pair<String,TagSort>?>(null)}
    var page by remember{mutableIntStateOf(1)}
    var totalPages by remember{mutableIntStateOf(1)}
    var refresh by remember{mutableIntStateOf(0)}
    var loading by remember{mutableStateOf(false)}
    var randomBusy by remember{mutableStateOf(false)}
    var randomJob by remember{mutableStateOf<Job?>(null)}
    var error by remember{mutableStateOf("")}
    var selectedId by remember{mutableStateOf<String?>(null)}
    var detail by remember{mutableStateOf<ApiDetail?>(null)}
    var selectedThumbnail by remember{mutableStateOf<String?>(null)}
    var previewGallery by remember{mutableStateOf<Gallery?>(null)}
    var detailRetry by remember{mutableIntStateOf(0)}
    var detailError by remember{mutableStateOf("")}
    var reading by remember{mutableStateOf(false)}
    var readingGallery by remember{mutableStateOf<Gallery?>(null)}
    var pendingRead by remember{mutableStateOf(false)}
    var pendingBookmark by remember{mutableStateOf<Int?>(null)}
    var readerStart by remember{mutableIntStateOf(0)}
    var detailList by remember{mutableStateOf(LazyListState())}
    val detailReturns=remember{mutableStateListOf<DetailSearchReturn>()}
    var restoreSearchOnce by remember{mutableStateOf(false)}
    val relatedReturns=remember{mutableStateListOf<RelatedReturn>()}
    // No whole-download scan on cold Home. The lightweight validated index is built
    // when a library, Details or Settings needs it; selected titles remain independently
    // available offline through findCompleted, even before that index resolves.
    LaunchedEffect(networkEnabled,tab,selectedId!=null,showSettings){
        if(!networkEnabled||offlineScanRequested)return@LaunchedEffect
        if(selectedId!=null||showSettings||tab==Destination.FAVORITES||tab==Destination.HISTORY)
            offlineScanRequested=true
    }
    LaunchedEffect(networkEnabled){
        if(networkEnabled){api.pruneExpiredCaches();homePreviewCache.evictExpired()}
    }
    val downloadIndex=remember(downloads){downloads.associateBy{it.detail.gallery.id}}
    fun localDetail(id:String?)=id?.let{downloadIndex[it]?.detail}
    fun hiddenOffline(g:Gallery)=!galleryAllowed(g,extras.hiddenIds,blockedIds)
    fun clearDetail(){selectedId=null;detail=null;readingGallery=null;pendingRead=false;pendingBookmark=null;selectedThumbnail=null;previewGallery=null;detailError=""}
    fun removeDownload(entry:OfflineEntry){
        if(deleting||downloadId!=null)return
        deleting=true
        val id=entry.detail.gallery.id
        scope.launch{
            try{
                offline.remove(id)
                downloads=downloads.filterNot{it.detail.gallery.id==id}
                relatedReturns.clear();detailReturns.clear()
                if(selectedId==id){reading=false;clearDetail()}
                offlineNote="Download removed.";offlineNoteId=id
            }catch(e:CancellationException){throw e}
            catch(_:Exception){offlineNote="Could not remove download.";offlineNoteId=id}
            finally{deleting=false}
        }
    }
    fun closeDetail(){
        while(relatedReturns.isNotEmpty()){
            val previous=relatedReturns.removeAt(relatedReturns.lastIndex)
            if(hiddenOffline(previous.detail.gallery))continue
            detail=previous.detail;detailList=previous.scroll;selectedId=previous.detail.gallery.id
            previewGallery=previous.detail.gallery;selectedThumbnail=previous.detail.gallery.thumbnailUrl;pendingRead=false;detailError=""
            return
        }
        clearDetail()
    }

    fun block(t:ApiTag){
        val next=changeBlockedTag(favoriteTags,blockedTags,t){it.id}
        blockedTags=next.blocked;favoriteTags=next.favorites
        included=included.filter{it.id!=t.id};excluded=excluded.filter{it.id!=t.id}
        prefs.edit().putString("blocked_tags",encodeRows(blockedTags.map{tagJson(it)}))
            .putString("tag_favorites",encodeRows(favoriteTags.map{tagJson(it)})).apply()
        homePage=1;page=1;homeRefresh++
        // Profile invalidation and visible eligibility are handled by the personal feed effect.
    }
    fun clearHistory(){
        history=emptyList();positions.clear()
        invalidateHistoryRecommendations()
    }
    fun star(t:ApiTag){
        favoriteTags=changeFavoriteTag(favoriteTags,blockedTags,t){it.id}
        prefs.edit().putString("tag_favorites",encodeRows(favoriteTags.map{tagJson(it)})).apply()
    }
    fun buildQuery(activeFilters:CatalogFilters=filters,ignoreTags:Boolean=false):String{
        // The upstream schema documents keyword search, exact tag filters, language and numeric predicates.
        // It does not promise a title-only or order-independent server-side search.
        val term=query.trim()
        val extra=buildList {
            activeFilters.languages.singleOrNull()?.let{add("language:"+it)}
            if(activeFilters.min>0)add("pages:>="+activeFilters.min)
            if(activeFilters.max<1000)add("pages:<="+activeFilters.max)
        }
        return (listOf(term)+(if(ignoreTags)emptyList()else included).filter{activeFilters.languages.isEmpty()||it.type!="language"}.map{it.term()}+(if(ignoreTags)emptyList()else excluded).map{"-"+it.term()}+extra).filter{it.isNotBlank()}.joinToString(" ")
    }
    fun openBuilder(draft:CatalogFilters=filters,resetTags:Boolean=false){builderOrigin=tab;
        randomJob?.cancel();focusTagSearch=true
        builderSnapshot=included to excluded;builderFiltersSnapshot=filters
        if(resetTags){included=emptyList();excluded=emptyList()}
        if(draft.languages!=filters.languages){
            included=included.filter{it.type!="language"};excluded=excluded.filterNot{it.type=="language"&&it.name.lowercase() in draft.languages}
        }
        filters=draft;builderTagView=TagBrowserView(browseAll,tagDraft,tagLetter,tagSort,savedTagView);savedTagView=SavedTagView.NONE;browseAll=false;tagDraft="";tagLetter="All";tagPage=1;tagInputReady=false
        keyboard?.hide();focusManager.clearFocus();tab=Destination.TAGS;scope.launch{tagsList.scrollToItem(0)}
    }
    fun cancelBuilder(){
        builderSnapshot?.let{snap->included=snap.first.filter{t->t.id !in blockedIds};excluded=snap.second.filter{t->t.id !in blockedIds}}
        builderFiltersSnapshot?.let{filters=it};builderFiltersSnapshot=null;builderSnapshot=null;restoreTagView();tab=builderOrigin
    }
    fun applySearch(){
        randomJob?.cancel();keyboard?.hide();focusManager.clearFocus()
        val next=buildQuery()
        val same=searchArmed&&submitted==next&&searchLoadedKey?.first==sort&&searchLoadedPage>0
        searchArmed=true;submitted=next
        if(builderSnapshot!=null){advancedSearch=true;builderFiltersSnapshot=null;builderSnapshot=null;restoreTagView();if(builderOrigin==Destination.TAGS)searchReturn=Destination.TAGS}else if(tab!=Destination.SEARCH)searchReturn=tab
        tab=Destination.SEARCH
        if(!same){page=1;refresh++;galleries=emptyList();totalPages=1;loading=true;scope.launch{searchGrid.scrollToItem(0)}}
    }
    fun submitUnified(){
        val id=galleryIdInput(query)
        if(id!=null){
            randomJob?.cancel();keyboard?.hide();focusManager.clearFocus();pendingRead=false;pendingBookmark=null;detailList=LazyListState();selectedThumbnail=null;previewGallery=null;selectedId="net:$id"
        }else applySearch()
    }
    fun browseTag(t:ApiTag){
        if(t.id in blockedIds)return
        advancedSearch=false;query="";excluded=emptyList()
        if(t.type=="language"&&t.name.lowercase() in languageOptions.map{it.first}){
            included=emptyList();filters=filters.copy(languages=setOf(t.name.lowercase()))
        }else included=listOf(t)
        applySearch()
    }
    fun quick(t:ApiTag){
        if(t.id in blockedIds)return
        if(included.any{it.id==t.id})included=included.filter{it.id!=t.id}
        else { if(included.none{it.id==t.id})included=included+t;excluded=excluded.filter{it.id!=t.id} }
        if(tab!=Destination.TAGS)applySearch()
    }
    fun activate(t:Destination){
        if(t==Destination.FAVORITES&&tab==Destination.FAVORITES){savedCreatorKind=null;return}
        if(t==Destination.HOME&&tab==Destination.HOME){if(personalOpen)personalOpen=false else scope.launch{homeGrid.scrollToItem(0)};return}
        randomJob?.cancel()
        if(t!=Destination.SEARCH){detailReturns.clear();relatedReturns.clear()}
        if(t==Destination.SEARCH){if(tab!=Destination.SEARCH)searchReturn=tab;tab=Destination.SEARCH;return}
        if(builderSnapshot!=null&&t!=Destination.TAGS)cancelBuilder()
        tab=t
    }
    fun closeSearch(){
        keyboard?.hide();focusManager.clearFocus();focusSearch=false
        if(detailReturns.isNotEmpty()){
            val previous=detailReturns.removeAt(detailReturns.lastIndex)
            randomJob?.cancel()
            tab=previous.tab;searchReturn=previous.searchReturn;query=previous.query;submitted=previous.submitted;advancedSearch=previous.advanced
            included=previous.included;excluded=previous.excluded;filters=previous.filters;sort=previous.sort
            galleries=previous.galleries;page=previous.page;totalPages=previous.totalPages;error=previous.error
            searchLoadedKey=previous.sort to (listOf(previous.submitted)+blockedTags.map{"-"+it.term()}).filter{it.isNotBlank()}.joinToString(" ")
            restoreSearchOnce=tab==Destination.SEARCH;searchArmed=tab==Destination.SEARCH||searchArmed;searchLoadedPage=previous.page;refresh++;searchLoadedRefresh=refresh
            detailList=previous.detailList;detail=previous.detail;previewGallery=previous.detail.gallery;selectedId=previous.detail.gallery.id;pendingRead=false;relatedReturns.clear();relatedReturns.addAll(previous.related)
            if(hiddenOffline(previous.detail.gallery))closeDetail()
            scope.launch{searchGrid.scrollToItem(previous.firstIndex,previous.firstOffset)}
            return
        }
        activate(if(searchReturn==Destination.SEARCH)Destination.HOME else searchReturn)
    }
    fun favorite(g:Gallery){
        val removing=saved.any{it.id==g.id}
        saved=if(removing)saved.filter{it.id!=g.id}else listOf(recordRow(g))+saved
        val editor=prefs.edit().putString("favorites",encodeSavedRows(saved))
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
                val localIds=withContext(Dispatchers.Default){
                    val raw=JSONArray(originalPrefs)
                    require(raw.length()==local.size&&(0 until raw.length()).all{raw.getJSONObject(it).getString("id")==local[it].id})
                    local.map{it.id}.toSet()
                }
                fun verifyUnchanged(){require(prefs.getBoolean("sync_enabled",false)&&prefs.getString("favorites","[]")==originalPrefs)}
                val account=api.favoriteAccountId()
                val previousAccount=prefs.getLong("sync_account",0L)
                if(previousAccount!=0L&&previousAccount!=account)throw ApiException("Account changed. Turn sync off and back on to merge safely.")
                require(localIds.size==local.size&&localIds.size<=10000&&localIds.all{syncGalleryId(it)!=null})
                val baseline=if(previousAccount==account)prefs.getStringSet("sync_baseline",null)?.toSet()else null
                require(baseline==null||baseline.all{syncGalleryId(it)!=null})
                val remote=api.favoriteSnapshot{page,pages->syncNote="Reading favorites · $page / $pages"}
                val plan=planFavoriteSync(localIds,remote.ids,baseline)
                // Only explicit heart toggles may authorize deletion on the remote account.
                val pending=prefs.getStringSet("sync_pending_removals",emptySet())!!.toSet()
                if(!pending.containsAll(plan.deleteRemote))throw ApiException("Local favorites changed outside sync. Turn sync off and back on to merge safely.")
                val blockedSnapshot=blockedIds;val languageSnapshot=languageNames
                val imports=withContext(Dispatchers.Default){remote.galleries.filter{it.id in plan.download&&it.tagIds.none{it in blockedSnapshot}}.map{g->
                    recordRow(if(g.language.isNotBlank())g else g.copy(language=g.tagIds.mapNotNull{languageSnapshot[it]}.joinToString(", ")))
                }}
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

                val (merged,encoded)=withContext(Dispatchers.Default){
                    val rows=(imports+local.filter{it.id !in localRemovals}).distinctBy{it.id}
                    require(rows.size<=10000)
                    rows to encodeSavedRows(rows)
                }
                // Backup restore or connection reset invalidates a running sync. Settings
                // also blocks navigation/import while the user has a sync in progress.
                verifyUnchanged()
                val newBaseline=merged.map{it.id}.toSet().intersect(confirmedRemote)
                val now=System.currentTimeMillis()
                check(prefs.edit().putString("favorites",encoded).putStringSet("sync_baseline",newBaseline).putLong("sync_last",now).putLong("sync_account",account).remove("sync_pending_removals").commit())
                saved=merged;syncLast=now;syncNote="Favorites synchronized. ${imports.size} imported."
            }catch(e:CancellationException){
                syncNote="Sync cancelled. Local favorites kept; account changes may already have been applied. Sync again to reconcile."
                throw e
            }catch(e:Exception){
                syncNote=((e as? ApiException)?.message?:"Could not synchronize favorites.")+" Local list kept; retry to reconcile any account changes."
            }finally{syncBusy=false}
        }
    }
    fun savePosition(id:String,value:Int){if(settings.saveHistory&&positions[id]!=value){positions[id]=value;prefs.edit().putInt("position_"+id,value).apply()}}
    fun showDetail(g:Gallery,read:Boolean=false,bookmark:Int?=null){
        if(extras.isHidden(g.id)||g.tagIds.any{it in blockedIds})return
        randomJob?.cancel();pendingRead=read;pendingBookmark=bookmark;detailList=LazyListState();selectedThumbnail=g.thumbnailUrl;previewGallery=g;selectedId=g.id
        // Do not require a network round trip for a completed local copy.
        localDetail(g.id)?.let{if(hiddenOffline(it.gallery)){previewGallery=null;detail=null}else selectedThumbnail=it.gallery.thumbnailUrl}
    }
    fun randomManga(activeFilters:CatalogFilters,resetTags:Boolean=false){
        if(randomBusy||loading||tab!=Destination.SEARCH||!networkEnabled)return
        keyboard?.hide();focusManager.clearFocus()
        val q=(listOf(buildQuery(activeFilters,ignoreTags=resetTags))+blockedTags.map{"-"+it.term()}).filter{it.isNotBlank()}.joinToString(" ").ifBlank{"pages:>0"}
        val chosenSort=sort;val blocked=blockedTags.map{it.id}.toSet()
        val knownTotal=if(searchLoadedKey==(chosenSort to q)&&searchLoadedPage>0)totalPages else null
        randomBusy=true;error=""
        randomJob=scope.launch{
            try {
                val first=if(knownTotal==null)api.browse(chosenSort,q,1) else null
                val total=(knownTotal?:first!!.numPages).coerceAtLeast(1)
                fun eligible(result:ApiPage)=result.items.filter{g->galleryAllowed(g,extras.hiddenIds,blocked)&&g.pages in activeFilters.min..activeFilters.max&&(!activeFilters.hideCompleted||!g.completed(positions))}
                var matches=emptyList<Gallery>();val visited=mutableSetOf<Int>()
                // A bounded, distinct sample; reuse known totals/cache and stop at the first eligible page.
                repeat(minOf(3,total)){
                    if(matches.isNotEmpty())return@repeat
                    var p=kotlin.random.Random.nextInt(total)+1
                    while(!visited.add(p))p=if(p==total)1 else p+1
                    matches=eligible(if(p==1&&first!=null)first else api.browse(chosenSort,q,p))
                }
                val chosen=(if(matches.isEmpty()&&first!=null)eligible(first)else matches).randomOrNull()
                if(chosen==null)error="No matching hentai found in sampled pages. Refine filters or try again."
                else if(tab==Destination.SEARCH){pendingRead=false;pendingBookmark=null;detailList=LazyListState();selectedThumbnail=chosen.thumbnailUrl;previewGallery=chosen;selectedId=chosen.id}
            }catch(e:CancellationException){throw e}catch(e:Exception){error=(e as? ApiException)?.message?:"Could not find a random hentai."}
            finally{randomBusy=false}
        }
    }
    fun begin(g:Gallery,restart:Boolean=false,bookmark:Int?=null){if(g.pageUrls.isNotEmpty()&&!hiddenOffline(g)){val initial=(bookmark?:if(restart||!settings.saveHistory)0 else g.resumePage(positions)).coerceIn(0,g.pages.coerceAtLeast(1)-1);readerStart=initial;if(settings.saveHistory){history=(listOf(recordRow(g))+history.filter{it.id!=g.id}).take(100);prefs.edit().putString("history",encodeSavedRows(history)).apply();savePosition(g.id,initial)};readingGallery=g;reading=true}}
    fun mark(g:Gallery,done:Boolean){
        if(!settings.saveHistory||g.pages<=0)return
        if(done){savePosition(g.id,g.pages-1);history=(listOf(recordRow(g))+history.filter{it.id!=g.id}).take(100)}
        else{positions.remove(g.id);prefs.edit().remove("position_"+g.id).apply();history=history.filter{it.id!=g.id}}
        prefs.edit().putString("history",encodeSavedRows(history)).apply()
    }
    fun removeHistory(g:Gallery){
        history=history.filter{it.id!=g.id};positions.remove(g.id)
        prefs.edit().putString("history",encodeSavedRows(history)).remove("position_"+g.id).apply()
        invalidateHistoryRecommendations()
    }
    val favIds=remember(saved){saved.map{it.id}.toSet()}

    // Profile identity is local and immutable; retain a session only while its inputs match.
    val personalProfileKey=remember(saved,history,favoriteTags,blockedTags,extras.hiddenIds,personalLanguages,settings.saveHistory){
        listOf(saved,if(settings.saveHistory)history.take(20)else emptyList<SavedLiveRow>(),favoriteTags,blockedTags,extras.hiddenIds,personalLanguages,settings.saveHistory)
    }
    fun nextPersonal(){
        if(personalBusy||!personalMore)return
        if(personalSessionKey!=personalProfileKey){openPersonal(refresh=false,clear=false);return}
        personalBusy=true;personalNote="";personalRequest++
    }
    fun enterPersonal(){
        if(personalSession!=null&&personalSessionKey==personalProfileKey&&personalRows.isNotEmpty())personalOpen=true
        else {openPersonal(refresh=false,clear=false);scope.launch{personalGrid.scrollToItem(0)}}
    }
    val homeQuery=homeCatalogQuery(homeLanguages,blockedTags)
    val homeRequestKey=feed to homeQuery
    val foregroundHome=networkEnabled&&tab==Destination.HOME&&selectedId==null&&!showSettings&&!personalOpen
    val foregroundLatest=networkEnabled&&tab==Destination.LATEST&&selectedId==null&&!showSettings
    val foregroundPersonal=networkEnabled&&tab==Destination.HOME&&selectedId==null&&!showSettings&&personalOpen
    LaunchedEffect(foregroundPersonal,personalGeneration,personalRequest,settings.saveHistory){
        if(!foregroundPersonal){personalBusy=false;return@LaunchedEffect}
        if(personalLoaded==personalRequest)return@LaunchedEffect
        personalBusy=true;personalNote=""
        try{
            val initial=personalSession==null
            val session=personalSession?:run{
                val keySnapshot=personalProfileKey
                val savedSnapshot=saved;val historySnapshot=if(settings.saveHistory)history.take(20)else emptyList()
                val known=(homeGalleries.asSequence()+galleries.asSequence()).distinctBy{it.id}.take(240).toList()
                val starsSnapshot=favoriteTags;val blockedSnapshot=blockedTags;val languagesSnapshot=personalLanguages
                val positionsSnapshot=if(settings.saveHistory)positions.toMap()else emptyMap()
                val metadataSnapshot=languageNames;val previousSnapshot=previouslySuggested.toSet();val hiddenSnapshot=extras.hiddenIds;val freshSnapshot=forcePersonalRefresh
                val created=withContext(Dispatchers.Default){
                    val favoriteRows=savedSnapshot.map{it.gallery}
                    val recentRows=historySnapshot.map{it.gallery}
                    PersonalFeedSession(api,known,favoriteRows,recentRows,starsSnapshot,blockedSnapshot,languagesSnapshot,
                        positionsSnapshot,metadataSnapshot,previousSnapshot,System.nanoTime(),hiddenIds=hiddenSnapshot,refreshRequested=freshSnapshot)
                }
                currentCoroutineContext().ensureActive()
                personalSessionKey=keySnapshot;personalSession=created;created
            }
            val result=session.next(initial=initial)
            currentCoroutineContext().ensureActive()
            personalRows=if(personalRequest==0&&!(result.rows.isEmpty()&&result.note.isNotBlank()))result.rows else personalMerge.merge(personalRows,result.rows)
            val displayedIds=personalRows.mapTo(hashSetOf()){it.id}
            personalReasons=(personalReasons+result.rows.associate{it.id to session.explanation(it)}).filterKeys{it in displayedIds}
            personalNote=result.note;personalMore=result.hasMore;personalAutoMore=result.rows.isNotEmpty();personalLoaded=personalRequest
        }catch(e:CancellationException){throw e}
        catch(_:Exception){personalNote="Could not load recommendations. Try again.";personalMore=true;personalLoaded=personalRequest}
        finally{personalBusy=false}
    }
    val foregroundSearch=networkEnabled&&tab==Destination.SEARCH&&selectedId==null&&!showSettings
    val foregroundTags=networkEnabled&&tab==Destination.TAGS&&selectedId==null&&!showSettings
    val trendingQuery=remember(blockedTags){homeCatalogQuery(emptySet(),blockedTags)}
    val trendHidden=extras.hiddenIds
    val trendForeground=foregroundTags&&savedTagView==SavedTagView.TRENDING&&builderSnapshot==null
    var trendRetry by remember{mutableIntStateOf(0)}
    // At most three compact results; never show another period or an old filter set.
    // Retain the last result during a revalidation; the repository still governs request/cache TTL.
    val trendResults=remember(api,trendingQuery,trendHidden,blockedIds){mutableStateMapOf<Feed,TrendingResult<ApiTag>>()}
    val trendResult=trendResults[trendingFeed]
    var trendBusy by remember(trendingFeed,trendingQuery,trendHidden,blockedIds){mutableStateOf(false)}
    var trendError by remember(trendingFeed,trendingQuery,trendHidden,blockedIds){mutableStateOf("")}
    LaunchedEffect(trendForeground,trendingFeed,trendingQuery,trendHidden,blockedIds,trendRetry){
        if(!trendForeground)return@LaunchedEffect
        val requestedFeed=trendingFeed
        trendBusy=true;trendError=""
        try{
            val result=api.trendingTags(requestedFeed,trendingQuery,trendHidden,blockedIds){rank->homePreviewCache.get(rank to trendingQuery)}
            currentCoroutineContext().ensureActive()
            trendResults[requestedFeed]=result
        }catch(e:CancellationException){throw e}
        catch(e:Exception){trendError=(e as? ApiException)?.message?:"Could not load trending tags. Try again."}
        finally{trendBusy=false}
    }
    LaunchedEffect(networkEnabled){if(!networkEnabled)randomJob?.cancel()}
    // Optional metadata must yield to an active search, dialog, another feed, or detail.
    LaunchedEffect(foregroundHome,foregroundSearch,foregroundPersonal,foregroundLatest,latestLoading,latestRows.isNotEmpty(),personalBusy,personalRows.isNotEmpty(),homeLoading,loading,homeGalleries.isNotEmpty(),galleries.isNotEmpty(),refresh,homeRefresh,randomBusy){
        if(((foregroundLatest&&!latestLoading&&latestRows.isNotEmpty())||(foregroundHome&&!homeLoading&&homeGalleries.isNotEmpty())||(foregroundSearch&&!loading&&galleries.isNotEmpty()&&!randomBusy)||(foregroundPersonal&&!personalBusy&&personalRows.isNotEmpty()))&&languageNames.isEmpty()){
            delay(1600)
            try{languageNames=api.languageTags()}catch(e:CancellationException){throw e}catch(_:Exception){}
        }
    }
    // Saved rows render independently of a successful home catalog.
    LaunchedEffect(networkEnabled,tab,cdn==null,showDownloads){
        if(networkEnabled&&cdn==null&&((tab==Destination.FAVORITES&&!showDownloads)||tab==Destination.HISTORY)){
            try{cdn=api.cdnConfig()}catch(e:CancellationException){throw e}catch(_:Exception){}
        }
    }
    LaunchedEffect(foregroundHome,homeRequestKey,homePage,homeRefresh){
        if(!foregroundHome){if(homeInactiveAt==0L)homeInactiveAt=android.os.SystemClock.elapsedRealtime();homeLoading=false;return@LaunchedEffect}
        val requestedPage=homePage
        val requestKey=homeRequestKey
        val now=android.os.SystemClock.elapsedRealtime()
        val same=homeDisplayedKey==requestKey&&homeLoadedKey==requestKey&&homeLoadedPage==requestedPage&&homeLoadedRefresh==homeRefresh
        val away=homeInactiveAt.takeIf{it>0L}?.let{now-it}?:0L
        homeInactiveAt=0L
        if(same&&away<90_000L){homeLoading=false;return@LaunchedEffect}
        homeLoading=true;homeError=""
        if(homeDisplayedKey!=requestKey){
            homeMerge.clear()
            val buffered=homePreviewCache.get(requestKey)
            homeGalleries=buffered?.items.orEmpty();homeTotalPages=buffered?.numPages?:1;homeDisplayedKey=requestKey
        }
        // Refresh only the first page after a long absence; keep the already loaded tail
        // and stable item keys. Short lock/unlock does not request or reset anything.
        val revalidate=same&&requestedPage>1
        val fetchPage=if(revalidate)1 else requestedPage
        try{
            val result=api.browse(requestKey.first,requestKey.second,fetchPage)
            val before=homeGalleries;val blocked=blockedIds
            val (visible,merged)=withContext(Dispatchers.Default){
                val fresh=result.items.filter{g->galleryAllowed(g,emptySet(),blocked)}
                fresh to when{
                    revalidate->homeMerge.merge(fresh,before)
                    requestedPage==1->fresh
                    else->homeMerge.merge(before,fresh)
                }
            }
            val resolvedCdn=result.provider?:api.cdnConfig()
            currentCoroutineContext().ensureActive()
            cdn=resolvedCdn;homeGalleries=merged;homeAutoMore=requestedPage==1||revalidate||merged.size>before.size
            if(fetchPage==1)homePreviewCache.put(requestKey,ApiPage(visible,result.numPages,resolvedCdn))
            homeLoadedKey=requestKey;homeLoadedPage=requestedPage;homeLoadedRefresh=homeRefresh
            homeTotalPages=result.numPages;firstHomeResolved=true
        }catch(e:CancellationException){throw e}catch(e:Exception){homeError=(e as? ApiException)?.message?: "Could not load catalog. Check your connection.";firstHomeResolved=true}
        finally{homeLoading=false}
    }
    LaunchedEffect(foregroundLatest,homeQuery,latestPage,latestRefresh){
        if(!foregroundLatest){
            if(latestInactiveAt==0L)latestInactiveAt=android.os.SystemClock.elapsedRealtime()
            latestLoading=false;return@LaunchedEffect
        }
        val queryKey=homeQuery
        if(latestDisplayedQuery!=queryKey){
            latestMerge.clear();latestRows=emptyList();latestTotalPages=1;latestDisplayedQuery=queryKey;latestLoadedQuery=null;latestLoadedPage=0;latestError=""
            if(latestPage!=1){latestPage=1;return@LaunchedEffect}
        }
        val requestedPage=latestPage
        val same=latestLoadedQuery==queryKey&&latestLoadedPage==requestedPage&&latestLoadedRefresh==latestRefresh
        val now=android.os.SystemClock.elapsedRealtime()
        val away=latestInactiveAt.takeIf{it>0L}?.let{now-it}?:0L
        latestInactiveAt=0L
        if(same&&away<90_000L){latestLoading=false;return@LaunchedEffect}
        latestLoading=true;latestError=""
        val revalidate=same&&requestedPage>1
        try{
            val result=api.browse(Feed.LATEST,queryKey,if(revalidate)1 else requestedPage)
            val before=latestRows;val blocked=blockedIds
            val merged=withContext(Dispatchers.Default){
                val fresh=result.items.filter{g->galleryAllowed(g,emptySet(),blocked)}
                when{revalidate->latestMerge.merge(fresh,before);requestedPage==1->fresh;else->latestMerge.merge(before,fresh)}
            }
            val resolvedCdn=result.provider?:api.cdnConfig()
            currentCoroutineContext().ensureActive()
            cdn=resolvedCdn;latestRows=merged;latestAutoMore=requestedPage==1||revalidate||merged.size>before.size
            latestLoadedQuery=queryKey;latestLoadedPage=requestedPage;latestLoadedRefresh=latestRefresh;latestTotalPages=result.numPages
        }catch(e:CancellationException){throw e}catch(e:Exception){latestError=(e as? ApiException)?.message?:"Could not load catalog. Check your connection."}
        finally{latestLoading=false}
    }
    LaunchedEffect(foregroundSearch,searchArmed,sort,submitted,page,refresh,blockedTags){
        if(!foregroundSearch||!searchArmed){loading=false;return@LaunchedEffect}
        if(restoreSearchOnce){restoreSearchOnce=false;loading=false;return@LaunchedEffect}
        loading=true;error=""
        val requestedPage=page
        val requestedSort=sort
        val search=(listOf(submitted)+blockedTags.map{"-"+it.term()}).filter{it.isNotBlank()}.joinToString(" ")
        val requestKey=requestedSort to search
        if(searchLoadedKey==requestKey&&searchLoadedPage==requestedPage&&searchLoadedRefresh==refresh){loading=false;return@LaunchedEffect}
        if(requestedPage==1&&searchLoadedKey!=requestKey){searchMerge.clear();galleries=emptyList();totalPages=1}
        try{
            val result=api.browse(requestedSort,search,requestedPage)
            val before=galleries;val blocked=blockedIds
            val merged=withContext(Dispatchers.Default){
                val visible=result.items.filter{g->galleryAllowed(g,emptySet(),blocked)}
                if(requestedPage==1)visible else searchMerge.merge(before,visible)
            }
            val resolvedCdn=result.provider?:api.cdnConfig()
            currentCoroutineContext().ensureActive()
            cdn=resolvedCdn;galleries=merged;searchAutoMore=requestedPage==1||merged.size>before.size
            searchLoadedKey=requestKey;searchLoadedPage=requestedPage;searchLoadedRefresh=refresh;totalPages=result.numPages
        }catch(e:CancellationException){throw e}catch(e:Exception){error=(e as? ApiException)?.message?: "Could not load catalog. Check your connection."}
        finally{loading=false}
    }
    // Debounced prefix search. Changing the draft invalidates in-flight results, but never fetches a page per keystroke.
    val showTagList=savedTagView==SavedTagView.NONE&&(browseAll||tagDraft.isNotBlank())
    val desiredTagPrefix=tagPrefix(tagDraft,tagLetter)
    val currentTagRequest=listOf(desiredTagPrefix,tagSort,tagPage,tagsRefresh)
    val currentTagFailure=tagErrorKey==currentTagRequest&&tagsError.isNotBlank()
    LaunchedEffect(foregroundTags,showTagList,desiredTagPrefix,tagSort,tagLetter){
        if(!foregroundTags||!showTagList){tagInputReady=false;return@LaunchedEffect}
        tagsRequested=true
        if(desiredTagPrefix!=tagSubmitted){
            tagInputReady=false
            if(desiredTagPrefix.isNotBlank())delay(350)
            tagSubmitted=desiredTagPrefix;tagPage=1;tagsRefresh++;tagInputReady=true
        }else{
            tagInputReady=true
        }
    }
    LaunchedEffect(foregroundTags,showTagList,tagsRequested,tagInputReady,tagSubmitted,desiredTagPrefix,tagSort,tagPage,tagsRefresh){
        if(!foregroundTags||!showTagList||!tagsRequested||!tagInputReady||desiredTagPrefix!=tagSubmitted){tagsLoading=false;return@LaunchedEffect}
        val requestKey=listOf(tagSubmitted,tagSort,tagPage,tagsRefresh)
        if(loadedTagsKey==requestKey&&tagRowsKey==(tagSubmitted to tagSort)){tagsLoading=false;return@LaunchedEffect}
        tagsLoading=true;tagsError="";tagErrorKey=null
        val rowsKey=tagSubmitted to tagSort
        if(tagPage==1&&tagRowsKey!=rowsKey){
            tagMerge.clear()
            loadedTagsKey=null
            val cached=api.cachedTags(tagSubmitted,tagSort)
            tags=cached?.items.orEmpty();tagRowsKey=rowsKey
            tagTotalPages=cached?.numPages?:1;tagPrefixLimited=cached?.prefixLimited?:false
        }
        try{
            val result=api.tags(tagSubmitted,tagSort,tagPage)
            currentCoroutineContext().ensureActive()
            tagRowsKey=rowsKey
            tags=if(tagPage==1)result.items else tagMerge.merge(tags,result.items)
            tagTotalPages=result.numPages;tagPrefixLimited=result.prefixLimited;loadedTagsKey=requestKey
        }catch(e:CancellationException){throw e}catch(e:Exception){tagErrorKey=requestKey;tagsError=(e as? ApiException)?.message?: "Could not load tags."}
        finally{tagsLoading=false}
    }
    LaunchedEffect(selectedId,detailRetry,networkEnabled,extras.hiddenIds,blockedIds,selectedId?.let{downloadIndex.containsKey(it)}==true,reading){
        if(!networkEnabled)return@LaunchedEffect
        val id=selectedId
        if(id!=null&&extras.isHidden(id)){detail=null;previewGallery=null;detailError="This title is hidden.";pendingRead=false;pendingBookmark=null;return@LaunchedEffect}
        if(id!=null){
            // A compact index entry contains no page URLs. Resolve complete validated
            // data for this selected id only; do not interrupt a currently open reader.
            if(reading&&detail?.gallery?.id==id)return@LaunchedEffect
            val loadedLocal=detail?.takeIf{it.gallery.id==id&&it.gallery.pageUrls.firstOrNull()?.startsWith("file:")==true}
            val local=loadedLocal?:if(!offlineScanned||!offlineReady||downloadIndex.containsKey(id))try{offline.findCompleted(id)?.detail}catch(e:CancellationException){throw e}catch(_:Exception){null}else null
            if(local!=null){
                detailError=""
                if(hiddenOffline(local.gallery)){detail=null;previewGallery=null;detailError="This gallery is hidden by blocked tags.";pendingRead=false}
                else{detail=local;if(pendingRead){begin(local.gallery,bookmark=pendingBookmark);pendingRead=false;pendingBookmark=null}}
                return@LaunchedEffect
            }
        }
        if(id!=null&&detail?.gallery?.id==id){if(hiddenOffline(detail!!.gallery)){detail=null;previewGallery=null;detailError="This gallery is hidden by blocked tags.";pendingRead=false;pendingBookmark=null};return@LaunchedEffect}
        detail=null;detailError=""
        if(id!=null){
            try{val response=api.detail(id);currentCoroutineContext().ensureActive();val result=if(selectedThumbnail!=null)response.copy(gallery=response.gallery.copy(thumbnailUrl=selectedThumbnail))else response;if(hiddenOffline(result.gallery)){detailError="This gallery is hidden by blocked tags.";pendingRead=false}else{detail=result;if(pendingRead){begin(result.gallery,bookmark=pendingBookmark);pendingRead=false;pendingBookmark=null}}}catch(e:CancellationException){throw e}catch(e:Exception){detailError=(e as? ApiException)?.message?:"Could not load gallery."}
        }
    }
    fun openSavedTagView(view:SavedTagView){savedTagView=view;browseAll=false;tagDraft="";tagLetter="All";tagInputReady=false;keyboard?.hide();focusManager.clearFocus();scope.launch{tagsList.scrollToItem(0)}}
    fun closeTagBrowser(){savedTagView=SavedTagView.NONE;browseAll=false;tagDraft="";tagLetter="All";tagPage=1;tagInputReady=false;keyboard?.hide();focusManager.clearFocus();scope.launch{tagsList.scrollToItem(0)}}
    BackHandler(enabled=reading||selectedId!=null||tab!=Destination.HOME||personalOpen){
        if(reading){reading=false;readingGallery=null} else if(selectedId!=null){closeDetail()}else if(tab==Destination.TAGS&&builderSnapshot!=null)cancelBuilder()else if(tab==Destination.TAGS&&(showTagList||savedTagView!=SavedTagView.NONE))closeTagBrowser()else if(tab==Destination.LATEST)activate(Destination.TAGS)else if(tab==Destination.SEARCH)closeSearch()else if(tab==Destination.FAVORITES&&savedCreatorKind!=null)savedCreatorKind=null else if(tab==Destination.FAVORITES&&librarySection==LibrarySection.COLLECTIONS&&collectionId!=null)collectionId=null else if(tab==Destination.FAVORITES&&librarySection!=LibrarySection.FAVORITES)librarySection=LibrarySection.FAVORITES else if(tab==Destination.HOME&&personalOpen)personalOpen=false else activate(Destination.HOME)
    }
    confirmDownload?.let{candidate->
        VelvetConfirmation(onDismissRequest={confirmDownload=null},
            title={Text("Download for offline reading?")},
            text={Text("Save ${candidate.gallery.pages} pages privately on this device. Download only material you have permission to save. Downloads can continue with the screen off. If interrupted, tap Download again to resume. Uninstalling removes downloaded files.")},
            confirmButton={ConfirmAction("Download",{confirmDownload=null;requestDownload(candidate)})},
            dismissButton={TextButton(onClick={confirmDownload=null}){Text("Cancel")}})
    }
    confirmDelete?.let{entry->
        VelvetConfirmation(onDismissRequest={confirmDelete=null},destructive=true,
            title={Text("Delete download?")},text={Text("Remove ${storageLabel(entry.bytes)} from this device? Favorites and reading progress are kept.")},
            confirmButton={ConfirmAction("Delete",{confirmDelete=null;removeDownload(entry)},destructive=true)},
            dismissButton={TextButton(onClick={confirmDelete=null}){Text("Cancel")}})
    }
    if(showSettings){
        SettingsScreen({showSettings=false},{clearHistory()},disconnect=if(api.hasApiKey)disconnect else null,syncBusy=syncBusy,accountSync={
            if(api.hasApiKey)FavoriteSyncSettings(syncEnabled,syncBusy,syncNote,syncLast,{setSyncEnabled(it)},{syncFavorites()},{syncJob?.cancel()})

        },onConnectApi=connect,onOfflineDemo=offlineDemo,connectionNote=connectionNote,counterLive=true,
            counterGallery={entry->
                val blocked=blockedTags.map{it.id}.toSet()
                if(extras.isHidden(entry.id)||entry.tags.any{it in blocked}||(blocked.isNotEmpty()&&entry.tags.isEmpty())||
                    entry.names.any{name->blockedTags.any{it.name.equals(name,true)}})null
                else (localDetail(entry.id)?.gallery?:entry.gallery(cdn)).takeUnless{hiddenOffline(it)}
            },onCounterOpen={g->showSettings=false;showDetail(g)},onManageDownloads={showSettings=false;librarySection=LibrarySection.DOWNLOADS;activate(Destination.FAVORITES)},readingStats=if(settings.saveHistory)readingSummary(history.map{it.gallery},positions)else 0 to 0);return
    }
    // Existing initial catalogue request runs while the signature is visible.
    // Cancellation on lock/background is not a completed load; success, empty or error is.
    if(!firstHomeResolved&&tab==Destination.HOME&&selectedId==null&&!showSettings){
        StartupSignature(LocalMediaActive.current)
        return
    }
    val d=detail?.takeIf{it.gallery.id==selectedId&&!hiddenOffline(it.gallery)}
    val localSelected=d?.takeIf{it.gallery.pageUrls.firstOrNull()?.startsWith("file:")==true}
    if(selectedId!=null){
        if(d==null) {
            val preview=previewGallery?.takeIf{it.id==selectedId&&!hiddenOffline(it)&&detailError!="This gallery is hidden by blocked tags."}
            if(preview!=null){
                DetailScreen(preview.copy(coverUrl=null,pageUrls=emptyList()),preview.id in favIds,positions[preview.id]?:0,{closeDetail()},{},{},{},
                    metadata=emptyList(),listState=detailList,loading=detailError.isBlank(),failure=detailError,retry={detailRetry++},hasProgress=settings.saveHistory&&positions.containsKey(preview.id))
            }else if(detailError.isBlank())DetailLoadingScreen{closeDetail()}
            else Column(Modifier.fillMaxSize().background(BG)) {
                CompactBackHeader("Details",{closeDetail()})
                Column(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                    Text(detailError,color=ACCENT)
                    if(detailError!="This gallery is hidden by blocked tags."&&detailError!="This title is hidden.")TextButton(onClick={detailRetry++}){Text("Retry")}
                }
            }
        }else if(reading)ReaderScreen(readingGallery?.takeIf{it.id==d.gallery.id&&!hiddenOffline(it)}?:d.gallery,readerStart,{savePosition(d.gallery.id,it)},{reading=false;readingGallery=null},d.gallery.id in favIds,{favorite(d.gallery)})
        else DetailScreen(d.gallery,d.gallery.id in favIds,if(settings.saveHistory)positions[d.gallery.id]?:0 else 0,
            {closeDetail()},{favorite(d.gallery)},{begin(d.gallery)},{t->
                if(t.id !in blockedIds){
                    if(detailReturns.size>=12)detailReturns.removeAt(0)
                    detailReturns.add(DetailSearchReturn(d,detailList,tab,searchReturn,query,submitted,included,excluded,
                        filters,sort,galleries,page,totalPages,searchGrid.firstVisibleItemIndex,searchGrid.firstVisibleItemScrollOffset,error,relatedReturns.toList(),advancedSearch))
                    filters=CatalogFilters();relatedReturns.clear();clearDetail();browseTag(t)
                }
            },completed=d.gallery.completed(positions),metadata=d.tags,listState=detailList,creatorStarred=favoriteTags.map{it.id}.toSet(),creatorBlocked=blockedIds,onCreatorStar={star(it)},hasProgress=settings.saveHistory&&positions.containsKey(d.gallery.id),restart={begin(d.gallery,true)},onBookmarkRead={index->begin(d.gallery,bookmark=index)},onHide={if(extras.hide(d.gallery)){reading=false;closeDetail()}},onMark={done->mark(d.gallery,done)},
                relatedContent={
                    LiveRelatedSection(d.gallery.id,detailList,networkEnabled,api,blockedTags.map{it.id}.toSet(),languageNames,favIds,positions,{next->
                        if(relatedReturns.size>=12)relatedReturns.removeAt(0)
                        relatedReturns.add(RelatedReturn(d,detailList));showDetail(next)
                    },{favorite(it)})
                },
                downloadAction={
                    val entry=downloadIndex[d.gallery.id]
                    val active=downloadId==d.gallery.id
                    DownloadControl(entry!=null,active,(active||(networkEnabled&&offlineReady&&!deleting&&downloadId==null))){
                        when{active->OfflineTransfer.cancel();entry!=null->confirmDelete=entry;else->confirmDownload=d}
                    }
                },
                downloadStatus={
                    TransferDownloadStatus(d.gallery.id,
                        if(offlineNoteId==d.gallery.id)offlineNote else if(localSelected!=null)"Downloaded · Available offline" else "",{OfflineTransfer.cancel()})
                })
        return
    }
    Scaffold(containerColor=BG,topBar={
        if(tab==Destination.FAVORITES&&savedCreatorKind!=null){
            CompactBackHeader(if(savedCreatorKind=="artist")"Favorite artists" else "Favorite groups",{savedCreatorKind=null})
        }else if(tab==Destination.SEARCH){
            Surface(color=BG,modifier=Modifier.fillMaxWidth().statusBarsPadding()){
                Column(Modifier.fillMaxWidth()){
                Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically){
                    IconButton(onClick={closeSearch()},modifier=Modifier.size(44.dp)){Icon(Icons.Outlined.Close,"Close search")}
                    EditorialSearchField(query,{query=it;randomJob?.cancel()},UNIFIED_SEARCH_HINT,{submitUnified()},autoFocus=focusSearch,showSubmit=true,onAutoFocusConsumed={focusSearch=false},modifier=Modifier.weight(1f),onClear={query="";applySearch()},catalogSearch=true)
                    GalleryCycleButton(boxed=true)
                    SearchFilterButton(filters,false,tagCount=included.size+excluded.size,onBuildTags={draft,reset->openBuilder(draft,reset)},onRandom={draft,reset->randomManga(draft,reset)},randomEnabled=!randomBusy&&!loading){next,reset->
                        if(reset){included=emptyList();excluded=emptyList();advancedSearch=false}
                        if(next.languages!=filters.languages){included=included.filter{it.type!="language"};excluded=excluded.filterNot{it.type=="language"&&it.name.lowercase() in next.languages}}
                        filters=next;applySearch()
                    }
                }
                SearchResultsControls(sort,filters.languages,{if(sort!=it){sort=it;applySearch()}},{next->
                    if(filters.languages!=next||included.any{it.type=="language"}){
                        included=included.filter{it.type!="language"};excluded=excluded.filterNot{it.type=="language"&&it.name.lowercase() in next};filters=filters.copy(languages=next);applySearch()
                    }
                })
                SelectedTagsRow(included,excluded,{it.name},{t,positive->if(positive)included=included.filter{it.id!=t.id}else excluded=excluded.filter{it.id!=t.id};applySearch()},onEdit=if(advancedSearch)({openBuilder()})else null,onReset=if(filters.count+included.size+excluded.size>0)({filters=CatalogFilters();included=emptyList();excluded=emptyList();advancedSearch=false;applySearch()})else null)
                if(randomBusy)LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
                }
            }
        }else EditorialHeader(tab,if(tab==Destination.LATEST)"Latest releases" else if(personalOpen)"For you" else "Popular",{focusSearch=true;activate(Destination.SEARCH)},{closeSearch()},{showSettings=true},builderSnapshot!=null&&tab==Destination.TAGS,{cancelBuilder()},tagBrowserOpen=browseAll||savedTagView!=SavedTagView.NONE,onTagBrowserBack={closeTagBrowser()},tagBrowserTitle=when(savedTagView){SavedTagView.NONE->"Browse tags";SavedTagView.FAVORITES->"Favorite tags";else->savedTagView.label},onLatestBack={activate(Destination.TAGS)},favoriteGalleryVisible=tab==Destination.FAVORITES&&libraryHeaderShowsGallery(librarySection,librarySection==LibrarySection.COLLECTIONS&&extras.data.collections.any{it.live&&it.id==collectionId}))
    },bottomBar={if(builderSnapshot==null)EditorialNavigation(tab){keyboard?.hide();focusManager.clearFocus();focusSearch=false
        if(it==Destination.HOME&&personalOpen){personalOpen=false;if(tab!=Destination.HOME)activate(it)}
        else activate(it)}
    }){insets->
        Column(Modifier.padding(insets).fillMaxSize()){
            if(tab==Destination.HOME||tab==Destination.LATEST){
                if(tab==Destination.HOME)HomeFeeds(feed,personalOpen,{next->
                    personalOpen=false;if(feed!=next){feed=next;homePage=1;homeRefresh++;scope.launch{homeGrid.scrollToItem(0)}}
                },{if(!personalOpen)enterPersonal()})
                Box(Modifier.padding(horizontal=8.dp)){
                    if(tab==Destination.HOME&&personalOpen)HomeLanguageBar(personalLanguages,!personalBusy){next->
                        if(personalLanguages!=next&&!personalBusy){personalLanguages=next;openPersonal(clear=true);scope.launch{personalGrid.scrollToItem(0)}}
                    }
                    else HomeLanguageBar(homeLanguages){next->
                        if(next!=homeLanguages){
                            homeLanguages=next;homePage=1;homeRefresh++;latestPage=1;latestRefresh++
                            scope.launch{homeGrid.scrollToItem(0);latestGrid.scrollToItem(0)}
                        }
                    }
                }
            }
            val currentError=when(tab){Destination.HOME->if(personalOpen)personalNote else homeError;Destination.LATEST->if(latestDisplayedQuery==homeQuery)latestError else "";Destination.SEARCH->error;Destination.TAGS->if(showTagList&&currentTagFailure)tagsError else "";else->""}
            if(currentError.isNotBlank()){
                Surface(color=PANEL,shape=VELVET_RADIUS,modifier=Modifier.padding(horizontal=8.dp,vertical=4.dp).fillMaxWidth()){
                    Row(Modifier.padding(horizontal=9.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){Text(currentError,color=INK,fontSize=12.sp,modifier=Modifier.weight(1f));TextButton(onClick={
                        // Failed responses are never cached. Keep successful, bounded cached pages on Retry.
                        when(tab){Destination.HOME->if(personalOpen){if(personalMore)nextPersonal() else {openPersonal();scope.launch{personalGrid.scrollToItem(0)}}}else homeRefresh++;Destination.LATEST->latestRefresh++;Destination.SEARCH->{if(searchArmed)refresh++else error=""};Destination.TAGS->tagsRefresh++;else->{}}
                    }){Text("Retry")}}
                }
            }
            when(tab){
                Destination.HOME,Destination.LATEST,Destination.SEARCH-> {
                    val latest=tab==Destination.LATEST
                    val home=tab==Destination.HOME||latest
                    if(tab==Destination.HOME&&personalOpen){
                        val withLanguage=remember(personalRows,languageNames){personalRows.map{it.withLanguage()}}
                        val visible by remember(withLanguage,favIds,blockedIds,extras.hiddenIds,personalLanguages,settings.saveHistory){derivedStateOf{withLanguage.filter{g->g.id !in favIds&&(!settings.saveHistory||!g.completed(positions))&&galleryAllowed(g,extras.hiddenIds,blockedIds)&&personalLanguageMatches(g,personalLanguages)}}}
                        Box(Modifier.weight(1f).fillMaxWidth()){
                        if(personalBusy&&visible.isEmpty())Box(Modifier.fillMaxSize().padding(bottom=64.dp)){GallerySkeleton(layoutInHeader=true)}
                        else GalleryGrid(visible,favIds,positions,{showDetail(it)},{favorite(it)},
                            "No new recommendations yet",footer={
                                if(personalBusy)Box(Modifier.fillMaxWidth().padding(8.dp),contentAlignment=Alignment.Center){CircularProgressIndicator(Modifier.size(24.dp))}
                                else if(personalMore&&personalNote.isBlank())VelvetAction("Load more",{nextPersonal()},Modifier.fillMaxWidth())
                            },onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},
                            onNearEnd=if(!personalBusy&&personalMore&&personalAutoMore&&personalNote.isBlank()&&visible.isNotEmpty())({nextPersonal()})else null,gridState=personalGrid,layoutInHeader=true,paginationEnabled=true,hiddenAlreadyFiltered=true,recommendationReason={g->personalReasons[g.id]?:"Recommendation details are not available for this item."},bottomPadding=72.dp)
                        PersonalRefreshButton(personalBusy,{if(!personalBusy){openPersonal(fresh=true);scope.launch{personalGrid.scrollToItem(0)}}},Modifier.align(Alignment.BottomCenter))
                        }
                    }else{
                    val items=if(latest)latestRows.takeIf{latestDisplayedQuery==homeQuery}.orEmpty() else if(home)homeGalleries.takeIf{homeDisplayedKey==homeRequestKey}.orEmpty() else galleries
                    val busy=if(latest)latestLoading else if(home)homeLoading else loading
                    val pendingInitial=if(latest)latestLoadedQuery!=homeQuery||latestLoadedRefresh!=latestRefresh else if(home)homeLoadedKey!=homeRequestKey||homeLoadedRefresh!=homeRefresh
                        else searchLoadedKey!=(sort to (listOf(submitted)+blockedTags.map{"-"+it.term()}).filter{it.isNotBlank()}.joinToString(" "))||searchLoadedRefresh!=refresh
                    val currentPage=if(latest)latestPage else if(home)homePage else page
                    val lastPage=if(latest)latestTotalPages else if(home)homeTotalPages else totalPages
                    val visible by remember(home,items,filters,blockedIds,extras.hiddenIds){derivedStateOf{
                        items.filter{g->galleryAllowed(g,extras.hiddenIds,blockedIds)&&(home||(g.pages in filters.min..filters.max&&(!filters.hideCompleted||!g.completed(positions))))}
                    }}
                    val withFlags=remember(visible,languageNames,home,homeLanguages){
                        buildList(visible.size){for(g in visible){
                            val resolved=g.withLanguage()
                            val flagged=if(home&&resolved.language.isBlank()&&homeLanguages.size==1)resolved.copy(language=homeLanguages.first())else resolved
                            if(!home||personalLanguageMatches(flagged,homeLanguages))add(flagged)
                        }}
                    }
                    val more:()->Unit={if(latest){if(!latestLoading){latestLoading=true;latestPage++}}else if(home){if(!homeLoading){homeLoading=true;homePage++}}else if(!loading){loading=true;page++}}
                    if(!home&&!searchArmed)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("Enter a search or choose filters",color=MUTED,fontSize=13.sp)}
                    else if(items.isEmpty()&&currentError.isBlank()&&(busy||pendingInitial&&networkEnabled))GallerySkeleton(layoutInHeader=true)
                    else {
                        if(!home&&busy&&items.isNotEmpty()&&currentPage==1)LinearProgressIndicator(Modifier.fillMaxWidth())
                        GalleryGrid(withFlags,favIds,positions,{showDetail(it)},{favorite(it)},footer={
                            if(busy)Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
                            else if(currentError.isBlank()&&currentPage<lastPage)VelvetAction("Load more",more,Modifier.fillMaxWidth())
                        },onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},
                        onNearEnd=if(!busy&&currentError.isBlank()&&currentPage<lastPage&&visible.isNotEmpty()&&(if(latest)latestAutoMore else if(home)homeAutoMore else searchAutoMore))more else null,
                        gridState=if(latest)latestGrid else if(home)homeGrid else searchGrid,layoutInHeader=true,paginationEnabled=true,hiddenAlreadyFiltered=true)
                    }
                    }
                }
                Destination.TAGS->{
                    if(savedTagView==SavedTagView.TRENDING&&builderSnapshot==null){
                        TrendingTagsScreen(trendingFeed,{trendingFeed=it},trendResult,trendBusy||(trendForeground&&trendResult==null&&trendError.isBlank()),trendError,{trendRetry++},
                            {it.name},{it.id.toString()},{t->if(t.id !in blockedIds){sort=trendingFeed;filters=CatalogFilters();browseTag(t)}})
                    }else{
                    val builder=builderSnapshot!=null
                    val localSaved=!builder&&savedTagView!=SavedTagView.NONE
                    val availableFavorites=remember(favoriteTags,blockedIds){favoriteTags.filter{t->t.id !in blockedIds}}
                    val localTags=if(savedTagView==SavedTagView.FAVORITES)availableFavorites.filter{
                        it.type !in setOf("artist","group")
                    } else blockedTags
                    val visibleTags=remember(tags,tagDraft,tagLetter,tagSubmitted,tagSort,localSaved,localTags,tagRowsKey){
                        if(localSaved)localTags.filter{it.name.contains(tagDraft.trim(),ignoreCase=true)}.distinctBy{it.id}.sortedBy{it.name.lowercase()}
                        else {
                        val matching=if(tagRowsKey==(desiredTagPrefix to tagSort))tags.filter{matchesTagPrefix(it.name,tagDraft,tagLetter)} else emptyList()
                        if(tagSubmitted.isBlank())matching else if(tagSort==TagSort.NAME)matching.sortedBy{it.name.lowercase()} else matching.sortedWith(compareByDescending<ApiTag>{it.count}.thenBy{it.name.lowercase()})
                        }
                    }
                    val tagPending=tagRegisterPending(showTagList&&foregroundTags,tagInputReady,tagsLoading,loadedTagsKey==currentTagRequest,currentTagFailure)
                    val canLoad=showTagList&&tagInputReady&&!tagPending&&!currentTagFailure&&tagSubmitted.isBlank()&&tagPage<tagTotalPages
                    val loadMore:()->Unit={if(tagInputReady&&!tagsLoading&&tagsError.isBlank()&&tagSubmitted.isBlank()&&tagPage<tagTotalPages){tagsLoading=true;tagPage++}}
                    val nearEnd by rememberUpdatedState(loadMore)
                    // Sticky letter headers add list items; detect the last actual tag keys instead of raw indices.
                    val tailKeys=remember(visibleTags){visibleTags.takeLast(3).map{"tag-"+it.id}.toSet()}
                    LaunchedEffect(tagsList,tailKeys,canLoad){
                        if(canLoad&&tailKeys.isNotEmpty())snapshotFlow{tagsList.layoutInfo.visibleItemsInfo.any{val key=it.key;key is String&&key in tailKeys}}.collect{if(it)nearEnd()}
                    }
                    // The input is fixed in the parent column; only the register scrolls.
                    EditorialSearchField(tagDraft,{next->
                        tagLetter="All";tagDraft=next;tagInputReady=tagPrefix(next,"All")==tagSubmitted
                        scope.launch{tagsList.scrollToItem(0)}
                    },if(localSaved)if(savedTagView==SavedTagView.FAVORITES)"Search favorite tags…" else "Search blocked tags…" else "Find tags…",{
                        if(!localSaved){tagSubmitted=tagPrefix(tagDraft,tagLetter);tagPage=1;tagsRefresh++;tagInputReady=true};scope.launch{tagsList.scrollToItem(0)}
                    },autoFocus=focusTagSearch,onAutoFocusConsumed={focusTagSearch=false})
                    if(!builder&&!showTagList&&!localSaved){
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal=10.dp)){
                            val landingHeight=maxHeight
                            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min=landingHeight),verticalArrangement=Arrangement.Top){
                                TagOverviewMenus(landingHeight,
                            {browseAll=true;scope.launch{tagsList.scrollToItem(0)}},{openSavedTagView(SavedTagView.TRENDING)},{openSavedTagView(SavedTagView.FAVORITES)},{openSavedTagView(SavedTagView.BLOCKED)},{openBuilder()},{activate(Destination.LATEST)})
                            }
                        }
                    }else LazyColumn(Modifier.weight(1f),state=tagsList,contentPadding=PaddingValues(horizontal=10.dp,vertical=4.dp)){
                        item(key="tag-tools"){
                            Column{
                                if(builder)TagBuilderPanel(included,excluded,{it.name},{t,positive->if(positive)included=included.filter{it.id!=t.id}else excluded=excluded.filter{it.id!=t.id}})
                                if(!showTagList&&!localSaved){
                                    if(builder){
                                        BrowseAllTags(false){browseAll=true;scope.launch{tagsList.scrollToItem(0)}}
                                        FavoriteTagWrap(availableFavorites,{it.name},{t->included.any{it.id==t.id}}){quick(it)}
                                    }else TagOverviewMenus(420.dp,
                                        {browseAll=true;scope.launch{tagsList.scrollToItem(0)}},
                                        {openSavedTagView(SavedTagView.TRENDING)},{openSavedTagView(SavedTagView.FAVORITES)},{openSavedTagView(SavedTagView.BLOCKED)},{openBuilder()},{activate(Destination.LATEST)})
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
                                }
                            }
                        }
                        if(showTagList&&showInitialSkeleton(tagPending,visibleTags.isNotEmpty(),currentTagFailure))item(key="tag-loading"){TagLoadingRows(builder=builder)}
                        else if(showTagList||localSaved) {
                            tagRegisterItems(visibleTags,if(localSaved)TagSort.POPULAR else tagSort,{it.name},{t->"tag-"+t.id}){t->
                                val blocked=t.id in blockedIds
                                val starred=favoriteTags.any{it.id==t.id}
                                val isIncluded=included.any{it.id==t.id}
                                val isExcluded=excluded.any{it.id==t.id}
                                TagRegisterRow(t.name,t.count,blocked,builder,{
                                    if(builder&&!blocked){
                                        included=if(isIncluded)included.filter{it.id!=t.id}else included+t
                                        excluded=excluded.filter{it.id!=t.id}
                                        if(!isIncluded)closeTagBrowser()
                                    }else if(!builder)browseTag(t)
                                },kind=t.type.takeUnless{it=="tag"},included=isIncluded,excluded=isExcluded,compactSaved=localSaved){
                                    if(builder){
                                        TagSignButton(false,isExcluded,!blocked){
                                            excluded=if(isExcluded)excluded.filter{it.id!=t.id}else excluded+t
                                            included=included.filter{it.id!=t.id}
                                            if(!isExcluded)closeTagBrowser()
                                        }
                                        Box(Modifier.width(1.dp).height(24.dp).background(LINE))
                                    }
                                    if(!localSaved||!blocked)TagIconButton(if(starred)Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        if(blocked)"Blocked tag cannot be favorited" else if(starred)"Remove favorite tag "+t.name else "Favorite tag "+t.name,starred,GOLD,ACTIVE,enabled=!blocked){star(t)}
                                    if(localSaved&&blocked)TextButton(onClick={block(t)}){Text("Unblock",fontSize=11.sp)} else if(!builder&&!localSaved)TagOptionsMenu(t.name,blocked){block(t)}
                                }
                            }
                            if(visibleTags.isEmpty()&&(localSaved||(!tagPending&&!currentTagFailure&&loadedTagsKey==currentTagRequest))) item{Text(if(localSaved&&tagDraft.isBlank())"No saved tags yet." else "No matching tags.",color=MUTED,modifier=Modifier.padding(16.dp))}
                            if(!localSaved&&tagPending&&visibleTags.isNotEmpty())item{LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))}
                            else if(canLoad)item{VelvetAction("Load more",loadMore,Modifier.fillMaxWidth())}
                        }
                    }
                    if(builder)TagBuilderActions(included.size+excluded.size,{included=emptyList();excluded=emptyList()},{applySearch()})
                    }
                }
                Destination.FAVORITES->{
                    val kind=savedCreatorKind
                    if(kind!=null){
                        SavedCreatorRegister(kind,favoriteTags,blockedIds,onBrowse={t->filters=CatalogFilters();browseTag(t)},onUnstar={star(it)})
                    }else{
                    LibrarySections(librarySection){librarySection=it;if(it!=LibrarySection.COLLECTIONS)collectionId=null}
                    if(librarySection==LibrarySection.COLLECTIONS){
                        CollectionLibrary(true,collectionId,{collectionId=it},
                            {entry->(localDetail(entry.id)?.gallery?:entry.gallery(cdn)).takeUnless{hiddenOffline(it)}},
                            favIds,positions,{showDetail(it)},{favorite(it)},{showDetail(it,true)},{g,done->mark(g,done)},
                            canShow={entry->localDetail(entry.id)?.gallery?.let{g->!hiddenOffline(g)}?:galleryIdentityAllowed(entry.id,true,entry.tagIds,extras.hiddenIds,blockedIds)})
                    }else if(librarySection==LibrarySection.BOOKMARKS){
                        BookmarkLibrary(true,{entry->(localDetail(entry.id)?.gallery?:entry.gallery(cdn)).takeUnless{hiddenOffline(it)}},{g,index->showDetail(g,true,index)})
                    }else if(showDownloads){
                        val visible=downloads.filterNot{hiddenOffline(it.detail.gallery)}
                        val hidden=downloads.filter{hiddenOffline(it.detail.gallery)}
                        OfflineStorageTotal(downloads)
                        TransferDownloadStatus(null,offlineNote,{OfflineTransfer.cancel()},showCancel=true)
                        if(!offlineReady&&offlineNote.isBlank())Text("Checking private downloads…",color=MUTED,modifier=Modifier.padding(8.dp))
                        GalleryGrid(visible.map{it.detail.gallery},favIds,positions,{showDetail(it)},{favorite(it)},"No visible downloads yet",
                            footer={if(hidden.isNotEmpty())OfflineHiddenDownloads(hidden){if(!deleting&&downloadId==null)confirmDelete=it}},
                            onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},gridState=downloadsGrid,layoutInHeader=true,
                            onDeleteDownload={g->if(!deleting&&downloadId==null)confirmDelete=downloadIndex[g.id]})
                    }else{
                        FavoriteCreatorButtons(favoriteTags.count{it.type=="artist"},favoriteTags.count{it.type=="group"}){savedCreatorKind=it}
                        val ordered=remember(saved,cdn,downloads,blockedTags,extras.hiddenIds){saved.mapNotNull{row->
                            val local=localDetail(row.id)
                            if(local!=null)local.gallery.takeUnless{hiddenOffline(it)} else row.withCdn(cdn).takeUnless{hiddenOffline(it)}
                        }}
                        FavoriteSortBar(favoriteSort,ordered.size){favoriteSort=it;prefs.edit().putString("favorite_sort",it.name).apply();scope.launch{favoritesGrid.scrollToItem(0)}}
                        val sorted=remember(ordered,favoriteSort,history){sortFavorites(ordered,favoriteSort,history.map{it.id})}
                        GalleryGrid(sorted,favIds,positions,{showDetail(it)},{favorite(it)},"No favorites yet",onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},gridState=favoritesGrid,layoutInHeader=true)
                    }
                    }
                }
                Destination.HISTORY->GalleryGrid(remember(history,cdn,downloads,blockedTags,extras.hiddenIds){history.mapNotNull{row->
                    val local=localDetail(row.id)
                    if(local!=null)local.gallery.takeUnless{hiddenOffline(it)} else row.withCdn(cdn).takeUnless{hiddenOffline(it)}
                }},favIds,positions,{showDetail(it)},{favorite(it)},"No reading history yet",onRead={showDetail(it,true)},onMark={g,done->mark(g,done)},gridState=historyGrid,layoutInHeader=true,onRemoveHistory={removeHistory(it)})
            }
        }
    }
}

