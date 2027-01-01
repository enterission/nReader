package no.mangareader.app

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.LazyGridState
import android.view.WindowManager
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clipToBounds
import android.graphics.drawable.BitmapDrawable
import kotlinx.coroutines.Job
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import coil.request.ImageRequest
import coil.request.CachePolicy
import coil.size.Precision
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collect

internal val BG = Color(0xFF110F15)
internal val PANEL = Color(0xFF1E1925)
internal val ACTIVE = Color(0xFF3B2339)
internal val ACCENT = Color(0xFFD88BB5)
internal val MUTED = Color(0xFF94889E)
internal val GOLD = Color(0xFFF5BA68)
private val PALETTES = listOf(
    listOf(Color(0xFF742B43),Color(0xFF221927)),
    listOf(Color(0xFF335D78),Color(0xFF151E31)),
    listOf(Color(0xFF3D665A),Color(0xFF152923)),
    listOf(Color(0xFF875B68),Color(0xFF352636)),
    listOf(Color(0xFF455696),Color(0xFF211C38)),
    listOf(Color(0xFF896841),Color(0xFF34261D))
)
internal enum class Destination(val label:String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    SEARCH("Search", Icons.Outlined.Search),
    TAGS("Tags", Icons.Outlined.Label),
    FAVORITES("Favorites", Icons.Outlined.FavoriteBorder),
    HISTORY("History", Icons.Outlined.History),
    LATEST("Latest releases", Icons.Outlined.History)
}

class MainActivity : FragmentActivity() {
    internal var readerVolumeAction:((Int)->Unit)?=null
    private val consumedVolumeKeys=mutableSetOf<Int>()
    override fun onKeyDown(keyCode:Int,event:KeyEvent):Boolean {
        if(keyCode==KeyEvent.KEYCODE_VOLUME_UP||keyCode==KeyEvent.KEYCODE_VOLUME_DOWN){
            val action=readerVolumeAction
            if(event.repeatCount==0)consumedVolumeKeys.remove(keyCode)
            if(action!=null&&hasWindowFocus()){
                consumedVolumeKeys.add(keyCode)
                if(event.repeatCount==0)action(if(keyCode==KeyEvent.KEYCODE_VOLUME_DOWN)1 else -1)
                return true
            }
            if(keyCode in consumedVolumeKeys)return true
        }
        return super.onKeyDown(keyCode,event)
    }
    override fun onKeyUp(keyCode:Int,event:KeyEvent):Boolean {
        if(consumedVolumeKeys.remove(keyCode))return true
        return super.onKeyUp(keyCode,event)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Protect credential restoration before the first frame.
        // AppEntry retains the flag on that screen and according to the user's privacy options.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if(android.os.Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(!getSharedPreferences("reader_settings",Context.MODE_PRIVATE).getBoolean("hide_app_previews",true))
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = ACCENT, onPrimary = BG, primaryContainer=ACTIVE, onPrimaryContainer=ACCENT,
                secondary=ACCENT, onSecondary=BG, secondaryContainer=ACTIVE, onSecondaryContainer=ACCENT,
                background = BG, surface = BG, surfaceVariant = PANEL,
                onSurface = INK, onSurfaceVariant = MUTED, outline=LINE, outlineVariant=LINE, surfaceContainer=PANEL, surfaceContainerHigh=PANEL
            ),shapes=Shapes(extraSmall=RoundedCornerShape(3.dp),small=RoundedCornerShape(4.dp),medium=RoundedCornerShape(5.dp),large=RoundedCornerShape(7.dp),extraLarge=RoundedCornerShape(9.dp))) { AppEntry() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable internal fun ReaderApp(source: GallerySource,onConnectApi: (()->Unit)?=null,onReturnLive:(()->Unit)?=null) {
    val settings=LocalReaderSettings.current
    val extras=LocalLibraryExtras.current
    var demoLibrary by remember{mutableStateOf(LibrarySection.FAVORITES)}
    var demoCollectionId by remember{mutableStateOf<String?>(null)}
    var demoHomeLanguages by remember{mutableStateOf(emptySet<String>())}
    var readerStart by remember{mutableIntStateOf(0)}
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("reader_library", Context.MODE_PRIVATE) }
    val catalog = remember(source) { source.catalog() }
    val allTags = remember(catalog) { catalog.flatMap { it.tags }.distinct().sorted() }
    val tagCounts=remember(catalog){catalog.flatMap{it.tags}.groupingBy{it}.eachCount()}
    var browseAll by remember{mutableStateOf(false)}
    var savedTagView by remember{mutableStateOf(SavedTagView.NONE)}
    var focusTagSearch by remember{mutableStateOf(false)}
    var tagDraft by remember{mutableStateOf("")}
    var tagSort by remember{mutableStateOf(TagSort.POPULAR)}
    var tagLetter by remember{mutableStateOf("All")}
    var blockedTags by remember { mutableStateOf(prefs.getStringSet("blocked_tags",emptySet())!!.toSet()) }
    var showSettings by remember { mutableStateOf(false) }
    val storedFavoriteTags=remember{prefs.getStringSet("favorite_tags",emptySet())!!.toSet()}
    var favoriteTags by remember{mutableStateOf(cleanFavoriteTags(storedFavoriteTags.toList(),blockedTags.toList()){it}.toSet())}
    LaunchedEffect(Unit){if(storedFavoriteTags!=favoriteTags)prefs.edit().putStringSet("favorite_tags",favoriteTags).apply()}
    var destination by remember { mutableStateOf(Destination.HOME) }
    var focusSearch by remember { mutableStateOf(false) }
    var searchReturn by remember { mutableStateOf(Destination.HOME) }
    val homeGrid=rememberLazyGridState()
    val latestGrid=rememberLazyGridState()
    val personalGrid=rememberLazyGridState()
    var personalOpen by remember{mutableStateOf(false)}
    var personalRows by remember{mutableStateOf(listOf<Gallery>())}
    var personalLanguages by remember{mutableStateOf(emptySet<String>())}
    var demoShown by remember{mutableStateOf(emptySet<String>())}
    var personalNeedsReload by remember{mutableStateOf(false)}
    fun invalidateHistoryRecommendations(){personalRows=emptyList();demoShown=emptySet();personalNeedsReload=true}
    var observedHistoryMode by remember{mutableStateOf(settings.saveHistory)}
    LaunchedEffect(settings.saveHistory){
        if(observedHistoryMode!=settings.saveHistory){observedHistoryMode=settings.saveHistory;invalidateHistoryRecommendations()}
    }
    val searchGrid=rememberLazyGridState()
    val favoritesGrid=rememberLazyGridState()
    val historyGrid=rememberLazyGridState()
    val tagsList=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val keyboard=LocalSoftwareKeyboardController.current
    val focusManager=LocalFocusManager.current
    var feed by remember { mutableStateOf(Feed.TODAY) }
    var query by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(CatalogFilters()) }
    var sort by remember { mutableStateOf(Feed.LATEST) }
    var include by remember { mutableStateOf(setOf<String>()) }
    var exclude by remember { mutableStateOf(setOf<String>()) }
    var advancedSearch by remember{mutableStateOf(false)}
    var builderSnapshot by remember{mutableStateOf<Pair<Set<String>,Set<String>>?>(null)}
    var builderFiltersSnapshot by remember{mutableStateOf<CatalogFilters?>(null)}
    var builderTagView by remember{mutableStateOf<TagBrowserView?>(null)}
    var builderOrigin by remember{mutableStateOf(Destination.SEARCH)}
    var trendingFeed by remember{mutableStateOf(Feed.TODAY)}
    fun restoreTagView(){builderTagView?.let{browseAll=it.browseAll;tagDraft=it.query;tagLetter=it.letter;tagSort=it.sort;savedTagView=it.saved};builderTagView=null}
    fun openBuilder(draft:CatalogFilters=filters,resetTags:Boolean=false){builderOrigin=destination;builderSnapshot=include to exclude;builderFiltersSnapshot=filters;if(resetTags){include=emptySet();exclude=emptySet()};filters=draft;builderTagView=TagBrowserView(browseAll,tagDraft,tagLetter,tagSort,savedTagView);savedTagView=SavedTagView.NONE;browseAll=false;focusTagSearch=true;tagDraft="";tagLetter="All";destination=Destination.TAGS;keyboard?.hide();focusManager.clearFocus();scope.launch{tagsList.scrollToItem(0)}}
    fun cancelBuilder(){builderSnapshot?.let{include=it.first-blockedTags;exclude=it.second-blockedTags};builderFiltersSnapshot?.let{filters=it};builderFiltersSnapshot=null;builderSnapshot=null;restoreTagView();destination=builderOrigin}

    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())!!.toSet()) }
    var favoriteOrder by remember{mutableStateOf(prefs.getString("favorite_order","")!!.split(",").filter{it.isNotBlank()})}
    var favoriteSort by remember{mutableStateOf(runCatching{FavoriteSort.valueOf(prefs.getString("favorite_sort","RECENT")!!)}.getOrDefault(FavoriteSort.RECENT))}
    var history by remember { mutableStateOf(prefs.getString("history", "")!!.split(",").filter { it.isNotBlank() }) }
    val positions = remember { mutableStateMapOf<String,Int>().apply {
        catalog.forEach { g -> if(prefs.contains("page_"+g.id))put(g.id,prefs.getInt("page_" + g.id,0)) }
    } }
    var detail by remember { mutableStateOf<Gallery?>(null) }
    var detailList by remember{mutableStateOf(LazyListState())}
    val relatedReturns=remember{mutableStateListOf<Pair<Gallery,LazyListState>>() }
    fun closeDemoDetail(){
        while(relatedReturns.isNotEmpty()){
            val previous=relatedReturns.removeAt(relatedReturns.lastIndex)
            if(!galleryAllowed(previous.first,extras.hiddenIds,blockedNames=blockedTags))continue
            detail=previous.first;detailList=previous.second;return
        }
        detail=null
    }
    data class DemoReturn(val gallery:Gallery,val scroll:LazyListState,val destination:Destination,val searchReturn:Destination,
        val query:String,val include:Set<String>,val exclude:Set<String>,val filters:CatalogFilters,val sort:Feed,val index:Int,val offset:Int,val related:List<Pair<Gallery,LazyListState>>,val advanced:Boolean)
    val detailReturns=remember{mutableStateListOf<DemoReturn>()}
    fun openDetail(g:Gallery){if(galleryAllowed(g,extras.hiddenIds,blockedNames=blockedTags)){detailList=LazyListState();detail=g}}
    var reading by remember { mutableStateOf(false) }

    fun toggleBlock(tag:String){
        val next=changeBlockedTag(favoriteTags.toList(),blockedTags.toList(),tag){it}
        blockedTags=next.blocked.toSet();favoriteTags=next.favorites.toSet()
        include=include-tag;exclude=exclude-tag
        prefs.edit().putStringSet("blocked_tags",blockedTags).putStringSet("favorite_tags",favoriteTags).apply()
    }
    fun clearHistory(){
        history=emptyList();positions.clear()
        invalidateHistoryRecommendations()
    }
    fun toggleFavoriteTag(tag: String) {
        favoriteTags=changeFavoriteTag(favoriteTags.toList(),blockedTags.toList(),tag){it}.toSet()
        prefs.edit().putStringSet("favorite_tags", favoriteTags).apply()
    }
    fun enterSearch(focus:Boolean=false){
        if(!focus){keyboard?.hide();focusManager.clearFocus()}
        if(builderSnapshot!=null){advancedSearch=true;builderFiltersSnapshot=null;builderSnapshot=null;restoreTagView();if(builderOrigin==Destination.TAGS)searchReturn=Destination.TAGS}else if(destination!=Destination.SEARCH)searchReturn=destination
        focusSearch=focus;destination=Destination.SEARCH;scope.launch{searchGrid.scrollToItem(0)}
    }
    fun closeSearch(){
        keyboard?.hide();focusManager.clearFocus();focusSearch=false
        if(detailReturns.isNotEmpty()){
            val previous=detailReturns.removeAt(detailReturns.lastIndex)
            destination=previous.destination;searchReturn=previous.searchReturn;query=previous.query;advancedSearch=previous.advanced
            include=previous.include;exclude=previous.exclude;filters=previous.filters;sort=previous.sort
            detailList=previous.scroll;detail=previous.gallery;relatedReturns.clear();relatedReturns.addAll(previous.related)
            if(previous.gallery.tags.any{it in blockedTags})closeDemoDetail()
            scope.launch{searchGrid.scrollToItem(previous.index,previous.offset)}
            return
        }
        destination=if(searchReturn==Destination.SEARCH)Destination.HOME else searchReturn
    }
    fun applyQuick(tag: String) {
        if(tag in blockedTags)return
        if (tag in include) {
            include = include - tag
        } else {
            include = include + tag
            exclude = exclude - tag
        }
        if(destination!=Destination.TAGS)enterSearch()
    }

    fun toggleFavorite(g: Gallery) {
        val was=g.id in favorites
        favorites=if(was)favorites-g.id else favorites+g.id
        favoriteOrder=favoriteOrder.filter{it!=g.id}+(if(was)emptyList()else listOf(g.id))
        prefs.edit().putStringSet("favorites",favorites).putString("favorite_order",favoriteOrder.joinToString(",")).apply()
    }
    fun startReading(g: Gallery,restart:Boolean=false,bookmark:Int?=null) {
        if(!galleryAllowed(g,extras.hiddenIds,blockedNames=blockedTags))return
        val initial=(bookmark?:if(restart||!settings.saveHistory)0 else g.resumePage(positions)).coerceIn(0,g.pages.coerceAtLeast(1)-1);readerStart=initial
        if(settings.saveHistory){history = listOf(g.id) + history.filter { it != g.id };prefs.edit().putString("history", history.joinToString(",")).apply();positions[g.id]=initial;prefs.edit().putInt("page_"+g.id,initial).apply()}
        reading = true
    }
    fun mark(g:Gallery,done:Boolean){
        if(!settings.saveHistory)return
        if(done){positions[g.id]=g.pages-1;history=listOf(g.id)+history.filter{it!=g.id};prefs.edit().putInt("page_"+g.id,g.pages-1).apply()}
        else{positions.remove(g.id);history=history.filter{it!=g.id};prefs.edit().remove("page_"+g.id).apply()}
        prefs.edit().putString("history",history.joinToString(",")).apply()
    }
    fun removeHistory(g:Gallery){
        history=history.filter{it!=g.id};positions.remove(g.id)
        prefs.edit().putString("history",history.joinToString(",")).remove("page_"+g.id).apply()
        invalidateHistoryRecommendations()
    }
    fun openRead(g:Gallery){openDetail(g);startReading(g)}
    fun savePosition(id: String, page: Int) {
        if (settings.saveHistory && positions[id] != page) {
            positions[id] = page
            prefs.edit().putInt("page_" + id,page).apply()
        }
    }
    fun openPersonal(){
        val profile=personalProfile(favoriteTags-blockedTags,emptySet(),catalog.filter{it.id in favorites&&!extras.isHidden(it.id)},
            if(settings.saveHistory)history.mapNotNull{id->catalog.find{it.id==id&&!extras.isHidden(it.id)}}else emptyList(),
            personalLanguages,blockedTags,emptySet()).let{it.copy(saved=it.saved+extras.hiddenIds)}
        personalRows=diversePersonal(catalog.ranked(Feed.TODAY).map{PersonalCandidate(it,discovery=it.added>0)},profile,
            if(settings.saveHistory)positions.toMap()else emptyMap(),personalLanguages,emptySet(),demoShown,System.nanoTime(),60)
        demoShown=personalRows.map{it.id}.toSet()
        personalNeedsReload=false;personalOpen=true;scope.launch{personalGrid.scrollToItem(0)}
    }
    LaunchedEffect(personalNeedsReload,personalOpen,showSettings,destination,detail,reading){
        if(personalNeedsReload&&personalOpen&&!showSettings&&destination==Destination.HOME&&detail==null&&!reading)openPersonal()
    }
    fun openSavedTagView(view:SavedTagView){savedTagView=view;browseAll=false;tagDraft="";tagLetter="All";keyboard?.hide();focusManager.clearFocus();scope.launch{tagsList.scrollToItem(0)}}
    fun closeTagBrowser(){savedTagView=SavedTagView.NONE;browseAll=false;tagDraft="";tagLetter="All";keyboard?.hide();focusManager.clearFocus();scope.launch{tagsList.scrollToItem(0)}}
    BackHandler(enabled = reading || detail != null || destination != Destination.HOME || personalOpen) {
        when {
            reading -> reading = false
            detail != null -> closeDemoDetail()
            builderSnapshot!=null && destination==Destination.TAGS -> cancelBuilder()
            destination==Destination.TAGS&&(browseAll||tagDraft.isNotBlank()||savedTagView!=SavedTagView.NONE) -> closeTagBrowser()
            destination==Destination.FAVORITES&&demoLibrary==LibrarySection.COLLECTIONS&&demoCollectionId!=null->demoCollectionId=null
            destination == Destination.SEARCH -> closeSearch()
            destination==Destination.LATEST -> destination=Destination.TAGS
            destination==Destination.HOME&&personalOpen -> personalOpen=false
            else -> destination = Destination.HOME
        }
    }
    if(showSettings){SettingsScreen({showSettings=false},{clearHistory()},onConnectApi=onConnectApi,onReturnLive=onReturnLive,
        counterGallery={entry->catalog.firstOrNull{it.id==entry.id&&galleryAllowed(it,extras.hiddenIds,blockedNames=blockedTags)}},
        onCounterOpen={g->showSettings=false;openDetail(g)},readingStats=if(settings.saveHistory)readingSummary(catalog.filter{it.id in history},positions)else 0 to 0);return}
    val selected = detail
    if (selected != null && reading) {
        ReaderScreen(selected, readerStart,
            { savePosition(selected.id,it) }, { reading = false },selected.id in favorites,{toggleFavorite(selected)})
        return
    }
    if (selected != null) {
        DetailScreen(selected, selected.id in favorites, if(settings.saveHistory) positions[selected.id] ?: 0 else 0,
            { closeDemoDetail() }, { toggleFavorite(selected) }, { startReading(selected) },
            { tag ->
                if(tag.type!="tag"||tag.name !in blockedTags){
                    if(detailReturns.size>=12)detailReturns.removeAt(0)
                    detailReturns.add(DemoReturn(selected,detailList,destination,searchReturn,query,include,exclude,filters,sort,searchGrid.firstVisibleItemIndex,searchGrid.firstVisibleItemScrollOffset,relatedReturns.toList(),advancedSearch))
                    advancedSearch=false;relatedReturns.clear();detail=null;query=if(tag.type=="tag"||tag.type=="language")"" else tag.term();include=if(tag.type=="tag")setOf(tag.name)else emptySet();exclude=emptySet();filters=if(tag.type=="language")CatalogFilters(languages=setOf(tag.name.lowercase()))else CatalogFilters();enterSearch()
                }
            },completed=selected.completed(positions),listState=detailList,hasProgress=settings.saveHistory&&positions.containsKey(selected.id),restart={startReading(selected,true)},onBookmarkRead={index->startReading(selected,bookmark=index)},onHide={if(extras.hide(selected))closeDemoDetail()},onMark={done->mark(selected,done)},
                relatedContent={
                    val suggestions=remember(selected.id,blockedTags){catalog.filter{it.id!=selected.id&&it.tags.none{t->t in blockedTags}}.sortedByDescending{candidate->candidate.tags.count{it in selected.tags}}.take(6)}
                    RelatedGalleryRows(suggestions,favorites,positions,{next->
                        if(relatedReturns.size>=12)relatedReturns.removeAt(0)
                        relatedReturns.add(selected to detailList);openDetail(next)
                    },{toggleFavorite(it)})
                })
        return
    }
    Scaffold(
        containerColor = BG,
        topBar = {
            if(destination==Destination.SEARCH)Surface(color=BG,modifier=Modifier.fillMaxWidth().statusBarsPadding()){
                Column(Modifier.fillMaxWidth()){
                    Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically){
                        IconButton(onClick={closeSearch()},modifier=Modifier.size(44.dp)){Icon(Icons.Outlined.Close,"Close search")}
                        EditorialSearchField(query,{query=it},UNIFIED_SEARCH_HINT,{galleryIdInput(query)?.let{id->catalog.firstOrNull{it.id.trimStart('0')==id && it.tags.none{tag->tag in blockedTags}}?.let{openDetail(it)}}},autoFocus=focusSearch,onAutoFocusConsumed={focusSearch=false},modifier=Modifier.weight(1f),catalogSearch=true)
                        GalleryCycleButton(boxed=true)
                        SearchFilterButton(filters,tagCount=include.size+exclude.size,onBuildTags={draft,reset->openBuilder(draft,reset)},onRandom={draft,reset->keyboard?.hide();catalog.unifiedSearch(query,draft,positions,if(reset)emptySet()else include,(if(reset)emptySet()else exclude)+blockedTags).randomOrNull()?.let{openDetail(it)}},randomEnabled=true){next,reset->if(reset){include=emptySet();exclude=emptySet();advancedSearch=false};filters=next;scope.launch{searchGrid.scrollToItem(0)}}
                    }
                    SearchResultsControls(sort,filters.languages,{sort=it;scope.launch{searchGrid.scrollToItem(0)}},{filters=filters.copy(languages=it);scope.launch{searchGrid.scrollToItem(0)}})
                    SelectedTagsRow(include.sorted(),exclude.sorted(),{it},{t,positive->if(positive)include=include-t else exclude=exclude-t},onEdit=if(advancedSearch)({openBuilder()})else null,onReset=if(filters.count+include.size+exclude.size>0)({filters=CatalogFilters();include=emptySet();exclude=emptySet();advancedSearch=false;scope.launch{searchGrid.scrollToItem(0)}})else null)
                }
            }else EditorialHeader(destination,if(destination==Destination.LATEST)"Latest releases" else if(personalOpen)"For you" else "Popular",{enterSearch(true)},{closeSearch()},{showSettings=true},builderSnapshot!=null&&destination==Destination.TAGS,{cancelBuilder()},tagBrowserOpen=browseAll||savedTagView!=SavedTagView.NONE,onTagBrowserBack={closeTagBrowser()},tagBrowserTitle=if(savedTagView==SavedTagView.NONE)"Browse tags" else savedTagView.label,onLatestBack={destination=Destination.TAGS},favoriteGalleryVisible=destination==Destination.FAVORITES&&libraryHeaderShowsGallery(demoLibrary,demoLibrary==LibrarySection.COLLECTIONS&&extras.data.collections.any{!it.live&&it.id==demoCollectionId}))},
        bottomBar = {if(builderSnapshot==null)EditorialNavigation(destination){keyboard?.hide();focusManager.clearFocus();focusSearch=false;if(it==Destination.HOME){if(personalOpen)personalOpen=false else if(destination==Destination.HOME)scope.launch{homeGrid.scrollToItem(0)}};destination=it;if(it!=Destination.SEARCH)detailReturns.clear()}}
    ) { insets ->
        Column(Modifier.padding(insets).fillMaxSize()) {
            when(destination) {
                Destination.HOME -> {
                    if(onReturnLive!=null)ApiConnectionNotice(onReturnLive)
                    HomeFeeds(feed,personalOpen,{personalOpen=false;if(feed!=it){feed=it;scope.launch{homeGrid.scrollToItem(0)}}},{if(!personalOpen)openPersonal()})
                    Box(Modifier.padding(horizontal=8.dp)){
                        if(personalOpen)HomeLanguageBar(personalLanguages){next->if(personalLanguages!=next){personalLanguages=next;openPersonal()}}
                        else HomeLanguageBar(demoHomeLanguages){demoHomeLanguages=it;scope.launch{homeGrid.scrollToItem(0)}}
                    }
                    val rows=if(personalOpen)personalRows.filter{g->g.tags.none{it in blockedTags}&&(!settings.saveHistory||!g.completed(positions))} else catalog.filtered("",emptySet(),blockedTags).filter{personalLanguageMatches(it,demoHomeLanguages)}.ranked(feed)
                    Box(Modifier.weight(1f).fillMaxWidth()){
                        GalleryGrid(rows, favorites, positions, onOpen = { openDetail(it) }, onFavorite = { toggleFavorite(it) },
                            empty=if(personalOpen)"No new recommendations yet" else "No matching titles",onRead={openRead(it)},onMark={g,done->mark(g,done)},
                            gridState=if(personalOpen)personalGrid else homeGrid,layoutInHeader=true,bottomPadding=if(personalOpen)72.dp else 12.dp)
                        if(personalOpen)PersonalRefreshButton(false,{openPersonal()},Modifier.align(Alignment.BottomCenter))
                    }
                }
                Destination.LATEST -> {
                    Box(Modifier.padding(horizontal=8.dp)){
                        HomeLanguageBar(demoHomeLanguages){demoHomeLanguages=it;scope.launch{latestGrid.scrollToItem(0);homeGrid.scrollToItem(0)}}
                    }
                    val rows=catalog.filtered("",emptySet(),blockedTags).filter{personalLanguageMatches(it,demoHomeLanguages)}.ranked(Feed.LATEST)
                    GalleryGrid(rows,favorites,positions,{openDetail(it)},{toggleFavorite(it)},onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=latestGrid,layoutInHeader=true)
                }
                Destination.SEARCH -> {
                    val matches=catalog.unifiedSearch(query,filters,positions,include,exclude+blockedTags)
                    Text("${matches.size} results",color=MUTED,fontSize=11.sp,modifier=Modifier.padding(horizontal=10.dp,vertical=4.dp))
                    GalleryGrid(matches.ranked(sort),favorites,positions,{openDetail(it)},{toggleFavorite(it)},onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=searchGrid,layoutInHeader=true)
                }
                Destination.TAGS -> {
                    if(savedTagView==SavedTagView.TRENDING&&builderSnapshot==null){
                        val result=remember(trendingFeed,catalog,extras.hiddenIds,blockedTags){demoTrending(catalog,trendingFeed,extras.hiddenIds,blockedTags)}
                        TrendingTagsScreen(trendingFeed,{trendingFeed=it},result,false,"",{}, {it},{it},
                            {tag->if(tag !in blockedTags){sort=trendingFeed;filters=CatalogFilters();advancedSearch=false;query="";include=setOf(tag);exclude=emptySet();enterSearch()}})
                    }else{
                    val builder=builderSnapshot!=null
                    val localSaved=!builder&&savedTagView!=SavedTagView.NONE
                    val showTagList=!localSaved&&(browseAll||tagDraft.isNotBlank())
                    val visibleTags=if(localSaved){
                        val pool=if(savedTagView==SavedTagView.FAVORITES)favoriteTags-blockedTags else blockedTags
                        pool.filter{it.contains(tagDraft.trim(),ignoreCase=true)}.sortedBy{it.lowercase()}
                            .associateWith{tagCounts[it]?:0}.entries.toList()
                    }else if(showTagList)sortDemoTags(tagCounts,tagDraft,tagLetter,tagSort) else emptyList()
                    // Keep search above the scrolling list, including in the tag builder.
                    EditorialSearchField(tagDraft,{tagDraft=it;tagLetter="All";scope.launch{tagsList.scrollToItem(0)}},when(savedTagView){SavedTagView.FAVORITES->"Search favorite tags…";SavedTagView.BLOCKED->"Search blocked tags…";else->"Find tags…"}, {},
                        autoFocus=focusTagSearch,onAutoFocusConsumed={focusTagSearch=false})
                    if(!builder&&!showTagList&&!localSaved){
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal=10.dp)){
                            val landingHeight=maxHeight
                            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min=landingHeight),verticalArrangement=Arrangement.Top){
                                TagOverviewMenus(landingHeight,
                            {browseAll=true;scope.launch{tagsList.scrollToItem(0)}},{openSavedTagView(SavedTagView.TRENDING)},{openSavedTagView(SavedTagView.FAVORITES)},{openSavedTagView(SavedTagView.BLOCKED)},{openBuilder()},{destination=Destination.LATEST})
                            }
                        }
                    }else LazyColumn(Modifier.weight(1f),state=tagsList,contentPadding=PaddingValues(start=10.dp,end=10.dp,bottom=8.dp)){
                        item(key="tag-tools"){
                            Column{
                                if(builder)TagBuilderPanel(include.sorted(),exclude.sorted(),{it},{t,positive->if(positive)include=include-t else exclude=exclude-t})
                                if(!showTagList&&!localSaved){
                                    if(builder){
                                        BrowseAllTags(false){browseAll=true;scope.launch{tagsList.scrollToItem(0)}}
                                        FavoriteTagWrap((favoriteTags-blockedTags).sorted(),{it},{it in include}){applyQuick(it)}
                                    }else TagOverviewMenus(420.dp,
                                        {browseAll=true;scope.launch{tagsList.scrollToItem(0)}},
                                        {openSavedTagView(SavedTagView.TRENDING)},{openSavedTagView(SavedTagView.FAVORITES)},{openSavedTagView(SavedTagView.BLOCKED)},{openBuilder()},{destination=Destination.LATEST})
                                }
                                if(builder&&browseAll)BrowseAllTags(true){closeTagBrowser()}
                                if(builder)TagGuide()
                                if(showTagList){
                                    TagIndexControls(tagSort,tagLetter,{tagSort=it;if(it==TagSort.POPULAR)tagLetter="All";scope.launch{tagsList.scrollToItem(0)}},
                                        {tagLetter=it;if(it!="All"){tagDraft="";browseAll=true};scope.launch{tagsList.scrollToItem(0)}})
                                    Text("${visibleTags.size} tags",fontSize=11.sp,color=MUTED,modifier=Modifier.padding(4.dp))
                                }
                            }
                        }
                        tagRegisterItems(visibleTags,if(localSaved)TagSort.POPULAR else tagSort,{it.key},{entry->"tag-"+entry.key}){entry->
                            val tag=entry.key
                            val blocked=tag in blockedTags
                            TagRegisterRow(tag,entry.value,blocked,builder,{
                                if(builder&&!blocked){val added=tag !in include;include=if(added)include+tag else include-tag;exclude=exclude-tag;if(added)closeTagBrowser()}
                                else if(!builder&&!blocked){advancedSearch=false;query="";include=setOf(tag);exclude=emptySet();enterSearch()}
                            },included=tag in include,excluded=tag in exclude,compactSaved=localSaved){
                                if(builder){
                                    TagSignButton(false,tag in exclude,!blocked){val added=tag !in exclude;exclude=if(added)exclude+tag else exclude-tag;include=include-tag;if(added)closeTagBrowser()}
                                    Box(Modifier.width(1.dp).height(24.dp).background(LINE))
                                }
                                if(!localSaved||!blocked)TagIconButton(if(tag in favoriteTags)Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    if(blocked)"Blocked tag cannot be favorited" else if(tag in favoriteTags)"Remove favorite tag $tag" else "Favorite tag $tag",
                                    tag in favoriteTags,GOLD,ACTIVE,enabled=!blocked){toggleFavoriteTag(tag)}
                                if(localSaved&&blocked)TextButton(onClick={toggleBlock(tag)}){Text("Unblock",fontSize=11.sp)} else if(!builder&&!localSaved)TagOptionsMenu(tag,blocked){toggleBlock(tag)}
                            }
                        }
                        if((showTagList||localSaved)&&visibleTags.isEmpty())item{Text(if(localSaved&&tagDraft.isBlank())"No saved tags yet." else "No matching tags.",color=MUTED,modifier=Modifier.padding(16.dp))}
                    }
                    if(builder)TagBuilderActions(include.size+exclude.size,{include=emptySet();exclude=emptySet()},{enterSearch()})
                    }
                }
                Destination.FAVORITES -> {
                    LibrarySections(demoLibrary,showDownloads=false){demoLibrary=it;if(it!=LibrarySection.COLLECTIONS)demoCollectionId=null}
                    if(demoLibrary==LibrarySection.COLLECTIONS){
                        CollectionLibrary(false,demoCollectionId,{demoCollectionId=it},{entry->catalog.firstOrNull{it.id==entry.id&&galleryAllowed(it,extras.hiddenIds,blockedNames=blockedTags)}},
                            favorites,positions,{openDetail(it)},{toggleFavorite(it)},{openDetail(it);startReading(it)},{g,done->mark(g,done)})
                    }else if(demoLibrary==LibrarySection.BOOKMARKS){BookmarkLibrary(false,{entry->catalog.firstOrNull{it.id==entry.id&&galleryAllowed(it,extras.hiddenIds,blockedNames=blockedTags)}},{g,index->openDetail(g);startReading(g,bookmark=index)})}else{
                    val ordered=remember(favoriteOrder,favorites,extras.hiddenIds,blockedTags){(favoriteOrder.asReversed()+favorites.filter{it !in favoriteOrder}.sorted()).distinct().mapNotNull{id->catalog.find{it.id==id&&id in favorites&&galleryAllowed(it,extras.hiddenIds,blockedNames=blockedTags)}}}
                    FavoriteSortBar(favoriteSort,ordered.size){favoriteSort=it;prefs.edit().putString("favorite_sort",it.name).apply();scope.launch{favoritesGrid.scrollToItem(0)}}
                    GalleryGrid(sortFavorites(ordered,favoriteSort,history),favorites,positions,{openDetail(it)},{toggleFavorite(it)},"No favorites yet",onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=favoritesGrid,layoutInHeader=true)}
                }
                Destination.HISTORY -> GalleryGrid(history.mapNotNull{ id -> catalog.find{ it.id==id&&galleryAllowed(it,extras.hiddenIds,blockedNames=blockedTags) } },favorites,positions,{openDetail(it)},{ toggleFavorite(it) },"No reading history yet",onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=historyGrid,layoutInHeader=true,onRemoveHistory={removeHistory(it)})
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun GalleryGrid(galleries: List<Gallery>, favorites: Set<String>, positions: Map<String,Int>,
    onOpen: (Gallery)->Unit, onFavorite: (Gallery)->Unit, empty: String="No matching titles",
    footer: (@Composable ()->Unit)? = null,
    onRead: ((Gallery)->Unit)?=null, onMark: ((Gallery,Boolean)->Unit)?=null,
    onNearEnd:(()->Unit)?=null,gridState:LazyGridState=rememberLazyGridState(),onDeleteDownload:((Gallery)->Unit)?=null,
    recommendationReason:((Gallery)->String)?=null,onRemoveCollection:((Gallery)->Unit)?=null,onRemoveHistory:((Gallery)->Unit)?=null,
    layoutInHeader:Boolean=false,paginationEnabled:Boolean=onNearEnd!=null,hiddenAlreadyFiltered:Boolean=false,bottomPadding:androidx.compose.ui.unit.Dp=12.dp) {
    val settings=LocalReaderSettings.current
    val extras=LocalLibraryExtras.current
    val visibleGalleries=remember(galleries,extras.hiddenIds,hiddenAlreadyFiltered){
        if(hiddenAlreadyFiltered||extras.hiddenIds.isEmpty())galleries else galleries.filterNot{extras.isHidden(it.id)}
    }
    val currentNearEnd by rememberUpdatedState(onNearEnd)
    val rowCount by rememberUpdatedState(visibleGalleries.size)
    // Only paginated feeds observe scrolling. Layout changes alone never request another page.
    LaunchedEffect(gridState,paginationEnabled){
        if(!paginationEnabled)return@LaunchedEffect
        val guard=GalleryPaginationGuard(settings.columns)
        snapshotFlow{
            val count=rowCount
            val columns=settings.columns
            val last=gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index?:-1
            GalleryPaginationSample(columns,gridState.isScrollInProgress,count,
                currentNearEnd!=null&&count>0&&last>=0&&last>=count-1-columns*2)
        }.collect{sample->if(guard.accept(sample))currentNearEnd?.invoke()}
    }
    var menu by remember{mutableStateOf<Gallery?>(null)}
    val mediaActive=LocalMediaActive.current
    LaunchedEffect(mediaActive){if(!mediaActive)menu=null}
    menu?.takeIf{mediaActive&&!extras.isHidden(it.id)}?.let{chosen->
        GalleryActions(chosen,chosen.id in favorites,positions[chosen.id],onDismiss={menu=null},
            onRead={if(onRead!=null)onRead(chosen)else onOpen(chosen)},onDetails={onOpen(chosen)},
            onFavorite={onFavorite(chosen)},onMark=onMark?.let{mark->{done:Boolean->mark(chosen,done)}},
            onRemoveCollection=onRemoveCollection?.let{remove->{remove(chosen)}},
            onRemoveHistory=onRemoveHistory?.let{remove->{remove(chosen)}},
            reason=recommendationReason?.invoke(chosen),onDeleteDownload=onDeleteDownload?.let{remove->{remove(chosen)}})
    }
    Column(Modifier.fillMaxSize()){
    if(!layoutInHeader)Row(Modifier.fillMaxWidth().padding(end=6.dp),horizontalArrangement=Arrangement.End){
        GalleryCycleButton()
    }
    if(visibleGalleries.isEmpty()&&footer==null){
        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Text(empty,color=MUTED)}
    }else LazyVerticalGrid(state=gridState,columns=GridCells.Fixed(settings.columns),modifier=Modifier.weight(1f).fillMaxWidth(),
        contentPadding=PaddingValues(start=6.dp,end=6.dp,bottom=bottomPadding),
        horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        items(visibleGalleries,key={it.id}) { g ->
            GalleryTile(g,g.id in favorites,positions[g.id],onOpen,onFavorite,onLongClick={menu=g})
        }
        if(visibleGalleries.isEmpty())item(span={GridItemSpan(maxLineSpan)}){Text(empty,color=MUTED,modifier=Modifier.padding(20.dp))}
        if(footer != null) item(span={ GridItemSpan(maxLineSpan) }) { footer() }
    }
    }
}

/** Shared long-press actions for the gallery and the detail cover. Never installed in ReaderScreen. */
@Composable private fun GalleryActions(g:Gallery,favorite:Boolean,position:Int?,onDismiss:()->Unit,
    onRead:()->Unit,onFavorite:()->Unit,onDetails:(()->Unit)?=null,onMark:((Boolean)->Unit)?=null,
    onRemoveCollection:(()->Unit)?=null,reason:String?=null,onDeleteDownload:(()->Unit)?=null,onHide:(()->Unit)?=null,onRemoveHistory:(()->Unit)?=null){
    val extras=LocalLibraryExtras.current
    val settings=LocalReaderSettings.current
    var stage by remember(g.id){mutableStateOf("menu")}
    val active=LocalMediaActive.current
    LaunchedEffect(active){if(!active)onDismiss()}
    if(!active)return
    fun finish(action:()->Unit){onDismiss();action()}
    when(stage){
        "collection"->AddToCollectionDialog(g,onDismiss)
        "reason"->VelvetConfirmation(onDismissRequest=onDismiss,title={Text("Why was this recommended?")},
            text={Text(reason.orEmpty())},confirmButton={TextButton(onClick=onDismiss){Text("Done")}},dismissButton={})
        "remove_history"->VelvetConfirmation(onDismissRequest=onDismiss,destructive=true,title={Text("Remove from history?")},
            text={Text("Reading progress for this title will be removed. Favorites, bookmarks, collections and downloads are kept.")},
            confirmButton={ConfirmAction("Remove",{onRemoveHistory?.let{finish(it)}},destructive=true)},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
        "error"->VelvetConfirmation(onDismissRequest=onDismiss,title={Text("Could not hide title")},
            text={Text("Private hidden hentai storage is full or unavailable.")},confirmButton={TextButton(onClick=onDismiss){Text("Close")}},dismissButton={})
        else->AlertDialog(onDismissRequest=onDismiss,title={Text(g.title,maxLines=3,overflow=TextOverflow.Ellipsis)},containerColor=Color(0xFF1B1620),shape=RoundedCornerShape(10.dp),text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                VelvetMenuRow(if(position!=null&&position>=g.pages-1)"Read again" else if(position!=null)"Continue reading" else "Read",Icons.Outlined.MenuBook,{finish(onRead)},ACCENT)
                if(onDetails!=null)VelvetMenuRow("View details",Icons.Outlined.Info,{finish(onDetails)})
                VelvetMenuRow(if(favorite)"Remove favorite" else "Add favorite",Icons.Outlined.FavoriteBorder,{finish(onFavorite)})
                VelvetMenuRow("Add to collection",Icons.Outlined.FolderOpen,{stage="collection"})
                if(onRemoveCollection!=null)VelvetMenuRow("Remove from collection",Icons.Outlined.DeleteOutline,{finish(onRemoveCollection)})
                if(reason!=null)VelvetMenuRow("Why was this recommended?",Icons.Outlined.AutoAwesome,{stage="reason"})
                if(settings.saveHistory&&onMark!=null){
                    VelvetMenuRow("Mark as completed",Icons.Outlined.CheckCircle,{finish{onMark(true)}},VELVET_GREEN)
                    VelvetMenuRow("Mark as unread",Icons.Outlined.Refresh,{finish{onMark(false)}})
                }
                if(onRemoveHistory!=null)VelvetMenuRow("Remove from history",Icons.Outlined.DeleteOutline,{stage="remove_history"},EXCLUDE_COLOR)
                HorizontalDivider(color=LINE)
                VelvetMenuRow("Hide hentai",Icons.Outlined.VisibilityOff,{if(extras.hide(g)){if(onHide!=null)finish(onHide)else onDismiss()}else stage="error"},EXCLUDE_COLOR)
                if(onDeleteDownload!=null)VelvetMenuRow("Delete download",Icons.Outlined.Delete,{finish(onDeleteDownload)},EXCLUDE_COLOR)
            }
        },confirmButton={TextButton(onClick=onDismiss){Text("Cancel")}})
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun GalleryTile(g:Gallery,favorite:Boolean,position:Int?,
    onOpen:(Gallery)->Unit,onFavorite:(Gallery)->Unit,modifier:Modifier=Modifier,onLongClick:(()->Unit)?=null,displayColumns:Int?=null){
    val settings=LocalReaderSettings.current
    if(LocalLibraryExtras.current.isHidden(g.id))return

    val tileColumns=displayColumns?:settings.columns
    Column(modifier.combinedClickable(onClick={onOpen(g)},onLongClick=onLongClick)) {
                BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(0.70f).clip(RoundedCornerShape(if(tileColumns==4)2.dp else 3.dp))) {
                    Cover(g, Modifier.matchParentSize(),showTitle=false,largeTile=tileColumns==1)
                    val heartPulse=remember(g.id){androidx.compose.animation.core.Animatable(1f)}
                    var lastFavorite by remember(g.id){mutableStateOf(favorite)}
                    LaunchedEffect(favorite){val active=favorite;if(active&&!lastFavorite){heartPulse.snapTo(1.22f);heartPulse.animateTo(1f,androidx.compose.animation.core.tween(190))};lastFavorite=active}
                    val compact=tileColumns==4
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()){
                        if(position!=null&&g.pages>0){
                            val done=position>=g.pages-1
                            Column(Modifier.fillMaxWidth().background(BG.copy(alpha=.85f))){
                                if(!compact||done)Text(if(done)"✓ Completed" else "${position+1} / ${g.pages}",fontSize=if(compact)9.sp else 11.sp,color=if(done)Color(0xFFA8ECBB) else Color.White,modifier=Modifier.align(Alignment.CenterHorizontally).padding(vertical=3.dp),maxLines=1)
                                Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0x55FFFFFF))){
                                    Box(Modifier.fillMaxWidth(((position+1f)/g.pages).coerceIn(0f,1f)).fillMaxHeight().background(if(done)Color(0xFF63BA7C) else ACCENT))
                                }
                            }
                        }
                        if(settings.showTitles)Box(Modifier.fillMaxWidth().height(if(compact)16.dp else 21.dp).background(Color.Black.copy(alpha=.66f)).padding(horizontal=if(compact)3.dp else 6.dp),contentAlignment=Alignment.Center){
                            Text(g.title,color=Color.White,fontSize=if(compact)9.sp else 11.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                    }
                    val flag=remember(g.language){g.language.split(",").firstNotNullOfOrNull{languageFlag(it)}}
                    val stacked=settings.showPages&&flag!=null&&(maxWidth<100.dp||LocalDensity.current.fontScale>1.25f)
                    val pageBadge:@Composable ()->Unit={
                        if(settings.showPages)Surface(shape=RoundedCornerShape(4.dp),color=BG.copy(alpha=.86f)){
                            Row(Modifier.height(if(compact)21.dp else 25.dp).padding(horizontal=if(compact)3.dp else 5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
                                Icon(Icons.Outlined.MenuBook,"Pages",tint=Color.White,modifier=Modifier.size(if(compact)11.dp else 14.dp))
                                Text(g.pages.toString(),color=Color.White,fontSize=if(compact)9.sp else 11.sp,maxLines=1)
                            }
                        }
                    }
                    val flagBadge:@Composable ()->Unit={
                        if(flag!=null)Surface(shape=RoundedCornerShape(4.dp),color=Color.Black.copy(alpha=.60f)){
                            Text(flag,fontSize=if(compact)10.sp else 13.sp,maxLines=1,modifier=Modifier.padding(horizontal=3.dp,vertical=2.dp))
                        }
                    }
                    if(stacked)Column(Modifier.align(Alignment.TopStart).padding(3.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
                        pageBadge();flagBadge()
                    }else Row(Modifier.align(Alignment.TopStart).padding(if(compact)3.dp else 4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
                        pageBadge();flagBadge()
                    }
                    Box(Modifier.align(Alignment.TopEnd).size(44.dp).clickable{onFavorite(g)}.padding(if(compact)3.dp else 4.dp),contentAlignment=Alignment.TopEnd){
                        Surface(Modifier.size(if(compact)21.dp else 25.dp),shape=RoundedCornerShape(4.dp),color=BG.copy(alpha=.86f)){
                            Box(contentAlignment=Alignment.Center){Icon(if(favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                if(favorite) "Remove favorite" else "Add favorite",tint=if(favorite) ACCENT else Color.White,modifier=Modifier.size(if(compact)13.dp else 15.dp).graphicsLayer{scaleX=heartPulse.value;scaleY=heartPulse.value})}
                        }
                    }
                }
            }
}

@Composable internal fun Cover(g: Gallery,modifier: Modifier=Modifier,showTitle:Boolean=true,fit:Boolean=false,largeTile:Boolean=false) {
    if(LocalLibraryExtras.current.isHidden(g.id)){Box(modifier.background(BG));return}
    if(g.live){
        if(fit){DetailCover(g,modifier);return}
        val previews=LocalCoverPreviews.current
        val mediaActive=LocalMediaActive.current
        val thumbnail=if(largeTile)g.coverUrl?:g.thumbnailUrl else g.thumbnailUrl?:g.coverUrl
        BoxWithConstraints(modifier.clip(RoundedCornerShape(3.dp)).background(PANEL),contentAlignment=Alignment.Center){
            val density=LocalDensity.current
            val context=LocalContext.current
            val width=with(density){maxWidth.roundToPx()}.coerceAtLeast(1)
            val height=with(density){maxHeight.roundToPx()}.coerceAtLeast(1)
            // Keep the small bitmap visible while upgrading it; never reuse it as a final
            // large cover unless the previous request/decoded dimensions are sufficient.
            var decoded by remember(g.id,thumbnail,width,height){mutableStateOf(previews.getForSize(thumbnail,width,height)?:previews.get(thumbnail))}
            var failed by remember(g.id,thumbnail,width,height){mutableStateOf(thumbnail==null)}
            var loaded by remember(g.id,thumbnail,width,height){mutableStateOf(decoded!=null&&previews.getForSize(thumbnail,width,height)===decoded)}
            val bitmap=decoded?.takeUnless{it.isRecycled}
            val request=remember(context,thumbnail,width,height){
                thumbnail?.let{ImageRequest.Builder(context).data(it).size(width,height).precision(Precision.INEXACT).build()}
            }
            if(bitmap!=null)Image(bitmap.asImageBitmap(),contentDescription="Cover",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            if(bitmap==null&&mediaActive&&!loaded&&!failed)LoadingCover(Modifier.matchParentSize())
            if(mediaActive&&thumbnail!=null&&request!=null&&(!loaded||bitmap==null))AsyncImage(model=request,contentDescription="Cover",modifier=Modifier.fillMaxSize(),
                contentScale=ContentScale.Crop,onSuccess={state->
                    failed=false;loaded=true
                    (state.result.drawable as? BitmapDrawable)?.bitmap?.let{decoded=it;previews.put(thumbnail,it,width,height)}
                },onError={failed=true;loaded=false})
            if(failed&&bitmap==null)Text("Cover unavailable",color=MUTED,fontSize=12.sp)
        }
        return
    }
    val colors = PALETTES[g.palette % PALETTES.size]
    Box(modifier.clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(colors))) {
        Canvas(Modifier.fillMaxSize()) {
            val center=Offset(size.width*0.58f,size.height*0.37f)
            drawCircle(Color.White.copy(alpha=.14f),radius=size.width*.36f,center=center)
            drawCircle(Color.White.copy(alpha=.39f),radius=size.width*.25f,center=center,style=Stroke(1.dp.toPx()))
            for (i in 0..5) {
                drawLine(Color.White.copy(alpha=.09f),start=Offset(size.width*(i/5f),0f),end=Offset(0f,size.height*.72f),strokeWidth=1.dp.toPx())
            }

        }
        if(showTitle)Text(g.title,modifier=Modifier.align(Alignment.BottomStart).padding(9.dp),
            color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Bold,maxLines=3,overflow=TextOverflow.Ellipsis)
    }
}

private fun demoDetailTags(g:Gallery):List<ApiTag>{
    val fields=listOf("artist" to g.artist,"group" to g.group,"language" to g.language).filter{it.second.isNotBlank()}+g.tags.map{"tag" to it}
    return fields.mapIndexed{i,(type,name)->ApiTag((i+1).toLong(),type,name,0)}
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun DetailScreen(g: Gallery, favorite: Boolean, position: Int, back:()->Unit,
    toggle:()->Unit, read:()->Unit, onTag:(ApiTag)->Unit, completed:Boolean=false,
    metadata:List<ApiTag> = demoDetailTags(g),listState:LazyListState=rememberLazyListState(),loading:Boolean=false,failure:String="",retry:(()->Unit)?=null,hasProgress:Boolean=position>0,restart:(()->Unit)?=null,
    relatedContent:(@Composable ()->Unit)?=null,downloadAction:(@Composable ()->Unit)?=null,downloadStatus:(@Composable ()->Unit)?=null,onBookmarkRead:((Int)->Unit)?=null,onHide:(()->Unit)?=null,
    creatorStarred:Set<Long> = emptySet(),creatorBlocked:Set<Long> = emptySet(),onCreatorStar:((ApiTag)->Unit)?=null,onMark:((Boolean)->Unit)?=null) {
    val clipboard=LocalClipboardManager.current
    val validId=g.id.removePrefix("net:")
    var copied by remember(g.id){mutableStateOf(false)}
    LaunchedEffect(copied){if(copied){delay(1800);copied=false}}
    val ready=!loading&&failure.isBlank()&&(!g.live||g.pageUrls.isNotEmpty())
    var detailMenu by remember(g.id){mutableStateOf(false)}
    var addCollection by remember(g.id){mutableStateOf(false)}
    var coverMenu by remember(g.id){mutableStateOf(false)}
    val mediaActive=LocalMediaActive.current
    LaunchedEffect(mediaActive){if(!mediaActive){addCollection=false;detailMenu=false;coverMenu=false}}
    if(addCollection&&mediaActive)AddToCollectionDialog(g){addCollection=false}
    if(coverMenu&&ready&&mediaActive)GalleryActions(g,favorite,position.takeIf{hasProgress},onDismiss={coverMenu=false},
        onRead=read,onFavorite=toggle,onMark=onMark,onHide=onHide)
    var bookmarkMenu by remember(g.id){mutableStateOf(false)}
    val extras=LocalLibraryExtras.current
    val bookmarkCount=extras.marks(g.id).size
    // Saved pages expand inline, rather than opening a modal.
    Scaffold(containerColor=BG,topBar={CompactBackHeader("Details",back,actions={
        if(ready)Box{
            IconButton(onClick={detailMenu=true}){Icon(Icons.Outlined.MoreVert,"Reading options")}
            DropdownMenu(expanded=detailMenu,onDismissRequest={detailMenu=false}){
                DropdownMenuItem(text={Text("Add to collection")},leadingIcon={Icon(Icons.Outlined.FolderOpen,null)},onClick={detailMenu=false;addCollection=true})
                if(hasProgress&&!completed&&position>0&&restart!=null)DropdownMenuItem(text={Text("Start from first page")},onClick={detailMenu=false;restart()})
                if(onHide!=null)DropdownMenuItem(text={Text("Hide hentai")},leadingIcon={Icon(Icons.Outlined.VisibilityOff,null)},onClick={detailMenu=false;onHide()})
            }
        }
    })}) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)){
            val coverHeight=minOf((maxWidth-16.dp)/.70f,(maxHeight-74.dp).coerceAtLeast(160.dp),680.dp)
            LazyColumn(Modifier.fillMaxSize(),state=listState,contentPadding=PaddingValues(start=8.dp,top=4.dp,end=8.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                item {
                    Box(Modifier.fillMaxWidth().height(coverHeight).then(if(ready)Modifier.combinedClickable(role=androidx.compose.ui.semantics.Role.Button,onClick=read,onLongClick={coverMenu=true}) else Modifier)){
                        if(loading&&g.live&&g.thumbnailUrl==null&&g.pageUrls.isEmpty()&&!extras.isHidden(g.id))LoadingCover(Modifier.matchParentSize())
                        else Cover(g,Modifier.matchParentSize(),showTitle=false,fit=true)
                    }
                    Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                        Button(onClick=read,shape=RoundedCornerShape(10.dp),enabled=ready,contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp),modifier=Modifier.weight(1f).heightIn(min=48.dp)){
                            Icon(Icons.Outlined.MenuBook,null);Spacer(Modifier.width(7.dp))
                            Text(if(completed)"Read again" else if(hasProgress)if(downloadAction!=null)"Continue · ${position+1}" else "Continue · page ${position+1}" else "Read",maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        downloadAction?.invoke()
                        DetailAction(if(favorite)"Favorited" else "Favorite",if(favorite)Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,!loading&&failure.isBlank(),ACCENT,toggle)
                    }
                    downloadStatus?.invoke()
                    if(ready&&LocalReaderSettings.current.showCounter){HorizontalDivider(color=LINE,modifier=Modifier.padding(top=5.dp));CounterControl(g)}
                    if(ready&&bookmarkCount>0&&onBookmarkRead!=null)Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clip(VELVET_RADIUS).clickable{bookmarkMenu=!bookmarkMenu}.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Outlined.BookmarkBorder,null,tint=ACCENT,modifier=Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Bookmarks · "+bookmarkCount,modifier=Modifier.weight(1f),fontSize=12.sp);Icon(if(bookmarkMenu)Icons.Outlined.ExpandLess else Icons.Outlined.ChevronRight,null,tint=ACCENT)}
                    if(ready&&bookmarkMenu&&onBookmarkRead!=null)BookmarkPages(g,onBookmarkRead)
                }
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal=6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                        Text(g.title,fontSize=20.sp,fontWeight=FontWeight.Bold)
                        if(failure.isNotBlank()){Text(failure,color=ACCENT,fontSize=12.sp);if(retry!=null)TextButton(onClick=retry){Text("Retry")}}
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                            FlowRow(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(0.dp)){
                                Row(Modifier.heightIn(min=40.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                                    Icon(Icons.Outlined.MenuBook,null,tint=MUTED,modifier=Modifier.size(16.dp))
                                    Text("${g.pages} pages",fontSize=12.sp,color=MUTED)
                                }
                                metadata.filter{it.type=="language"&&it.name.isNotBlank()}.distinctBy{it.id}.forEach{t->
                                    Row(Modifier.heightIn(min=40.dp).clip(VELVET_RADIUS).clickable{onTag(t)}.padding(horizontal=3.dp),verticalAlignment=Alignment.CenterVertically){
                                        Text(listOfNotNull(languageFlag(t.name),t.name.replaceFirstChar{it.uppercase()}).joinToString(" "),fontSize=12.sp,color=ACCENT)
                                    }
                                }
                            }
                            Row(Modifier.heightIn(min=44.dp).clip(VELVET_RADIUS).clickable(role=androidx.compose.ui.semantics.Role.Button){
                                clipboard.setText(AnnotatedString(validId));copied=true
                            }.padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                Text(if(copied)"Copied" else "#$validId",color=if(copied)ACCENT else MUTED,fontSize=12.sp)
                                Icon(Icons.Outlined.ContentCopy,"Copy gallery ID",modifier=Modifier.size(17.dp),tint=ACCENT)
                            }
                        }
                        HorizontalDivider(color=LINE)
                    }
                }
                val artists=metadata.filter{it.type=="artist"&&it.name.isNotBlank()}.distinctBy{it.id}
                val groups=metadata.filter{it.type=="group"&&it.name.isNotBlank()}.distinctBy{it.id}
                if(artists.isNotEmpty()||groups.isNotEmpty())item{
                    Column(Modifier.fillMaxWidth().padding(horizontal=6.dp)){
                        if(artists.isNotEmpty())DetailCreatorRow("Artist",artists,onTag,creatorStarred,creatorBlocked,onCreatorStar)
                        if(groups.isNotEmpty())DetailCreatorRow("Group",groups,onTag,creatorStarred,creatorBlocked,onCreatorStar)
                    }
                }
                val tags=metadata.filter{it.type=="tag"&&it.name.isNotBlank()}.distinctBy{it.id}
                if(tags.isNotEmpty())item{DetailMetaSection("Tags",tags,onTag,Modifier.fillMaxWidth().padding(horizontal=6.dp))}
                if(showInitialSkeleton(loading,metadata.isNotEmpty(),failure.isNotBlank()))item(key="detail-metadata-loading"){DetailLoadingMetadata()}
                if(relatedContent!=null)item(key="related-section"){relatedContent()}
            }
        }
    }
}

@Composable private fun DetailCreatorRow(label:String,entries:List<ApiTag>,onTag:(ApiTag)->Unit,
    starred:Set<Long>,blocked:Set<Long>,onStar:((ApiTag)->Unit)?){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.Top){
        Text(label,color=MUTED,fontSize=13.sp,modifier=Modifier.width(56.dp).padding(top=12.dp))
        Column(Modifier.weight(1f)){
            entries.forEach{entry->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Row(Modifier.weight(1f).heightIn(min=44.dp).clip(VELVET_RADIUS).clickable(enabled=entry.id !in blocked){onTag(entry)},
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        Text(entry.name,color=if(entry.id in blocked)MUTED else ACCENT,fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f,fill=false))
                        Icon(Icons.Outlined.ChevronRight,null,tint=MUTED,modifier=Modifier.size(14.dp))
                    }
                    if(onStar!=null)TagIconButton(if(entry.id in starred)Icons.Filled.Star else Icons.Outlined.StarBorder,
                        if(entry.id in starred)"Remove favorite "+label.lowercase()+" "+entry.name else "Favorite "+label.lowercase()+" "+entry.name,
                        entry.id in starred,GOLD,ACTIVE,enabled=entry.id !in blocked){onStar(entry)}
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun DetailMetaSection(title:String,entries:List<ApiTag>,onTag:(ApiTag)->Unit,modifier:Modifier=Modifier,accent:Boolean=false){
    Column(modifier,verticalArrangement=Arrangement.spacedBy(2.dp)){
        var expanded by remember(entries){mutableStateOf(false)}
        Text(title,fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=MUTED)
        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(0.dp)){
            (if(expanded)entries else entries.take(4)).forEach{t->VelvetChip(t.name,{onTag(t)},accent=accent)}
        }
        if(entries.size>4)TextButton(onClick={expanded=!expanded}){Text(if(expanded)"Show less" else "Show "+(entries.size-4)+" more tags");Icon(if(expanded)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null,modifier=Modifier.size(17.dp))}
    }
}

internal data class EdgeJump(val origin:Int,val target:Int)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun ReaderScreen(g: Gallery, initial: Int, onPage:(Int)->Unit, back:()->Unit,favorite:Boolean=false,onFavorite:(()->Unit)?=null) {
    val settings=LocalReaderSettings.current
    val pageCount=if(g.live)g.pageUrls.size else g.pages
    if(pageCount<=0)return
    val scope=rememberCoroutineScope()
    val activity=LocalContext.current as? FragmentActivity
    val view=LocalView.current
    DisposableEffect(activity,settings.awake){
        if(settings.awake)activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose{if(settings.awake)activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)}
    }
    var mode by remember(g.id){mutableStateOf(ReaderViewport(0,settings.vertical,initial.coerceIn(0,pageCount-1)))}
    val vertical=mode.vertical
    val mediaActive=LocalMediaActive.current
    var rtl by remember{mutableStateOf(settings.rtl)}
    var chrome by remember{mutableStateOf(!settings.immersive)}
    var controlActivity by remember{mutableIntStateOf(0)}
    var immersive by remember{mutableStateOf(settings.immersive)}
    var page by remember{mutableIntStateOf(initial.coerceIn(0,pageCount-1))}
    var slide by remember{mutableFloatStateOf(page.toFloat())}
    var sliding by remember{mutableStateOf(false)}
    var undoEdge by remember(g.id){mutableStateOf<EdgeJump?>(null)}
    val libraryExtras=LocalLibraryExtras.current
    LaunchedEffect(undoEdge){val pending=undoEdge;if(pending!=null){delay(5000);if(undoEdge==pending)undoEdge=null}}
    LaunchedEffect(chrome,controlActivity,settings.autoHide,sliding,undoEdge){if(chrome&&settings.autoHide&&!sliding&&undoEdge==null){delay(5000);chrome=false}}
    var zoom by remember{mutableFloatStateOf(1f)}
    var offset by remember{mutableStateOf(Offset.Zero)}
    var transformActive by remember{mutableStateOf(false)}
    // Both layout states are fresh for each mode. The anchor is captured before
    // switching, so an inactive list/pager cannot publish its stale position.
    val (list,pager)=key(mode.generation){
        rememberLazyListState(initialFirstVisibleItemIndex=mode.anchor) to
            rememberPagerState(initialPage=mode.anchor,pageCount={pageCount})
    }
    var jumpJob by remember{mutableStateOf<Job?>(null)}
    var jumpSequence by remember{mutableIntStateOf(0)}
    var pendingAnchor by remember{mutableStateOf<Int?>(mode.anchor)}
    val measuredRatios=remember(g.id,settings.trimMargins){mutableStateMapOf<Int,Float>()}
    DisposableEffect(activity,chrome,immersive){
        val controller=activity?.let{WindowCompat.getInsetsController(it.window,view)}
        if(immersive&&!chrome){
            controller?.systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }else controller?.show(WindowInsetsCompat.Type.systemBars())
        onDispose{controller?.show(WindowInsetsCompat.Type.systemBars())}
    }
    val viewportMode=mode
    LaunchedEffect(viewportMode.generation){
        val observed=viewportMode
        // Observe only the layout for this generation, after its initial layout.
        // A stale collector is also rejected synchronously while Compose cancels it.
        if(observed.vertical)list.scrollToItem(observed.anchor) else pager.scrollToPage(observed.anchor)
        if(mode.generation!=observed.generation)return@LaunchedEffect
        pendingAnchor=null
        snapshotFlow{
            val anchor=pendingAnchor
            if(mode.generation!=observed.generation||anchor!=null||transformActive||zoom>1f)null
            else if(observed.vertical)list.firstVisibleItemIndex else pager.settledPage
        }.collect{index->
            val accepted=readerAcceptedPage(mode.generation,observed.generation,index,pageCount)
            if(accepted!=null&&pendingAnchor==null&&accepted==(if(observed.vertical)list.firstVisibleItemIndex else pager.settledPage)){page=accepted;if(!sliding)slide=accepted.toFloat();onPage(accepted)}
        }
    }
    LaunchedEffect(page){zoom=1f;offset=Offset.Zero}
    fun changeMode(toVertical:Boolean){
        if(toVertical==mode.vertical)return
        undoEdge=null
        jumpSequence++;jumpJob?.cancel()
        val target=page.coerceIn(0,pageCount-1)
        pendingAnchor=target
        mode=mode.change(toVertical,target,pageCount)
        settings.vertical=toVertical;settings.save()
        page=target;slide=target.toFloat();sliding=false;controlActivity++
        zoom=1f;offset=Offset.Zero
    }
    fun jump(i:Int):Boolean{
        if(mode.generation!=viewportMode.generation)return false
        if(pendingAnchor!=null&&jumpJob?.isActive!=true){slide=page.toFloat();return false}
        undoEdge=null
        val target=i.coerceIn(0,pageCount-1)
        val observed=mode
        jumpSequence++
        val sequence=jumpSequence
        jumpJob?.cancel()
        zoom=1f;offset=Offset.Zero
        // Do not let a layout event overwrite the explicit target mid-jump.
        pendingAnchor=target;page=target;slide=target.toFloat();onPage(target)
        jumpJob=scope.launch{
            try{if(observed.vertical)list.scrollToItem(target)else pager.scrollToPage(target)}
            finally{if(mode.generation==observed.generation&&jumpSequence==sequence&&pendingAnchor==target)pendingAnchor=null}
        }
        return true
    }
    fun jumpEdge(target:Int){
        val origin=page
        if(origin!=target&&jump(target))undoEdge=EdgeJump(origin,target)
    }
    fun transform(factor:Float,centroid:Offset,pan:Offset,w:Float,h:Float){
        val ratio=if(!vertical)measuredRatios[page]?:g.pageRatios.getOrNull(page) else null
        val result=readerTransform(zoom,offset,factor,centroid,pan,w,h,ratio,centered=!vertical)
        zoom=result.scale;offset=result.offset
    }
    val stepPage by rememberUpdatedState<(Int)->Unit>{delta->
        if(mediaActive&&!transformActive){
            val target=readerStep(page,delta,pageCount)
            if(target!=page){controlActivity++;jump(target)}
        }
    }
    DisposableEffect(activity,mediaActive,settings.volumePaging){
        val owner=activity as? MainActivity
        if(mediaActive&&settings.volumePaging)owner?.readerVolumeAction={stepPage(it)}
        onDispose{owner?.readerVolumeAction=null}
    }
    val tapPage by rememberUpdatedState<(Float)->Unit>{fraction->
        if(mediaActive)when(readerTapAction(fraction,settings.tapZones,zoom>1f,rtl,vertical,settings.tapLeft,settings.tapRight)){
            TapAction.PREVIOUS->stepPage(-1)
            TapAction.NEXT->stepPage(1)
            TapAction.CONTROLS->{chrome=!chrome;controlActivity++}
            else->Unit
        }
    }
    // One recognizer owns taps, pinch and zoomed panning. Intercept a second
    // pointer in the Initial pass before the pager/list can start another scroll.
    val gestures=Modifier.pointerInput(g.id,vertical){
        var tapJob:Job?=null
        var lastTapTime=0L
        var lastTapPoint=Offset.Zero
        try{
            awaitEachGesture{
                val down=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
                var moved=false
                var claimed=false
                var multi=false
                val slop=viewConfiguration.touchSlop
                try{
                    do{
                        val event=awaitPointerEvent(PointerEventPass.Initial)
                        val pointer=event.changes.firstOrNull{it.id==down.id}
                        if(pointer!=null&&(pointer.position-down.position).getDistance()>slop)moved=true
                        val pressed=event.changes.count{it.pressed}
                        val stable=event.changes.count{it.pressed&&it.previousPressed}
                        if(pressed>=2&&!multi){
                            multi=true;claimed=true;transformActive=true
                            tapJob?.cancel()
                        }
                        if(!claimed&&zoom>1f&&moved){claimed=true;transformActive=true;tapJob?.cancel()}
                        if(claimed){
                            val centroid=event.calculateCentroid(useCurrent=false)
                            if(stable>0&&centroid!=Offset.Unspecified){
                                val factor=if(stable>=2)event.calculateZoom() else 1f
                                val pan=event.calculatePan()
                                transform(factor,centroid,pan,size.width.toFloat(),size.height.toFloat())
                            }
                            event.changes.forEach{it.consume()}
                        }else{
                            val finalEvent=awaitPointerEvent(PointerEventPass.Final)
                            val last=finalEvent.changes.firstOrNull{it.id==down.id}
                            if(last?.isConsumed==true)moved=true
                            if(pressed==0&&!moved&&!multi&&last!=null&&last.uptimeMillis-down.uptimeMillis<400){
                                val point=last.position
                                if(tapJob?.isActive==true&&last.uptimeMillis-lastTapTime<300&&(point-lastTapPoint).getDistance()<48.dp.toPx()){
                                    tapJob?.cancel()
                                    if(zoom>1f){zoom=1f;offset=Offset.Zero}
                                    else transform(2f,point,Offset.Zero,size.width.toFloat(),size.height.toFloat())
                                }else{
                                    tapJob?.cancel()
                                    lastTapTime=last.uptimeMillis;lastTapPoint=point
                                    val fraction=(point.x/size.width.coerceAtLeast(1)).coerceIn(0f,1f)
                                    tapJob=scope.launch{delay(290);tapPage(fraction)}
                                }
                            }
                        }
                    }while(event.changes.any{it.pressed})
                }finally{transformActive=false}
            }
        }finally{tapJob?.cancel();transformActive=false}
    }
    Box(Modifier.fillMaxSize().background(Color.Black)){
        Box(Modifier.fillMaxSize().clipToBounds().then(gestures)){
        val viewport=Modifier.fillMaxSize().graphicsLayer{scaleX=zoom;scaleY=zoom;translationX=offset.x;translationY=offset.y}
        if(vertical)BoxWithConstraints(Modifier.fillMaxSize()){
            val lastRatio=measuredRatios[pageCount-1]?:g.pageRatios.getOrNull(pageCount-1)?:.70f
            // Permit the last page to align at the top just like any other page.
            // Padding only after the final page; no additional gap between pages.
            val trailing=(maxHeight-maxWidth/lastRatio).coerceAtLeast(0.dp)
            LazyColumn(state=list,modifier=viewport,userScrollEnabled=zoom<=1f&&!transformActive&&pendingAnchor==null,
                contentPadding=PaddingValues(bottom=trailing),verticalArrangement=Arrangement.spacedBy(if(g.live)0.dp else 5.dp)){
                items(pageCount){i->
                    if(g.live)NaturalScrollPage(g,i,measuredRatios[i]?:g.pageRatios.getOrNull(i)?:.70f,highRes=i==page&&zoom>=1.5f,trim=settings.trimMargins){ratio->measuredRatios[i]=ratio}
                    else SamplePage(g,i,Modifier.fillMaxWidth().aspectRatio(.70f))
                }
            }
        }else HorizontalPager(state=pager,modifier=viewport,reverseLayout=rtl,userScrollEnabled=zoom<=1f&&!transformActive&&pendingAnchor==null,beyondViewportPageCount=if(zoom>1f||!mediaActive)0 else 1){i->
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){
                if(g.live)DisplayPage(g,i,Modifier.fillMaxSize(),highRes=i==page&&zoom>=1.5f,priority=i==page,trim=settings.trimMargins){ratio->measuredRatios[i]=ratio}
                else SamplePage(g,i,Modifier.fillMaxWidth().aspectRatio(.70f))
            }
        }
        }
        if(chrome){
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(BG.copy(alpha=.94f)).statusBarsPadding()){
                Row(Modifier.fillMaxWidth().padding(horizontal=3.dp),verticalAlignment=Alignment.CenterVertically){
                    IconButton(onClick=back,modifier=Modifier.size(44.dp)){Icon(Icons.Filled.ArrowBack,"Back",tint=Color.White)}
                    val marked=page in libraryExtras.marks(g.id)
                    IconButton(onClick={controlActivity++;if(!libraryExtras.toggle(g,page))android.widget.Toast.makeText(view.context,"Could not save bookmark",android.widget.Toast.LENGTH_SHORT).show()},modifier=Modifier.size(44.dp)){
                        Icon(if(marked)Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,if(marked)"Remove bookmark" else "Bookmark page",tint=ACCENT)
                    }
                    Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
                        ReaderMode("Swipe",!vertical,Modifier.weight(1f)){changeMode(false)}
                        ReaderMode("Scroll",vertical,Modifier.weight(1f)){changeMode(true)}
                    }
                    if(!vertical)Row(Modifier.size(56.dp,48.dp).clip(VELVET_RADIUS)
                        .clickable(role=androidx.compose.ui.semantics.Role.Button){controlActivity++;rtl=!rtl;settings.rtl=rtl;settings.save()},
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp,Alignment.CenterHorizontally)){
                        Icon(if(rtl)Icons.Filled.ArrowForward else Icons.Filled.ArrowBack,if(rtl)"Swipe right for next page" else "Swipe left for next page",tint=ACCENT,modifier=Modifier.size(17.dp))
                        Text(if(rtl)"RTL" else "LTR",fontSize=11.sp,color=ACCENT,maxLines=1)
                    }
                    if(onFavorite!=null)IconButton(onClick={controlActivity++;onFavorite()},modifier=Modifier.size(44.dp)){
                        Icon(if(favorite)Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,if(favorite)"Remove favorite" else "Add favorite",tint=ACCENT)
                    }
                }
                HorizontalDivider(color=LINE)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(BG.copy(alpha=.94f)).navigationBarsPadding(),
                verticalArrangement=Arrangement.spacedBy(4.dp)){
                undoEdge?.let{edge->
                    Surface(color=Color(0xEF302330),shape=RoundedCornerShape(10.dp),
                        border=androidx.compose.foundation.BorderStroke(1.dp,LINE),modifier=Modifier.fillMaxWidth()){
                        Row(Modifier.padding(start=12.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
                            Text(if(edge.target==0)"Jumped to first page" else "Jumped to last page",color=INK,fontSize=12.sp,modifier=Modifier.weight(1f))
                            TextButton(onClick={controlActivity++;jump(edge.origin);undoEdge=null}){Text("Undo",color=ACCENT)}
                        }
                    }
                }
                HorizontalDivider(color=LINE)
                Surface(color=Color.Transparent,modifier=Modifier.fillMaxWidth()){
                    Column(Modifier.padding(horizontal=9.dp)){
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                            ReaderArrow(Icons.Filled.KeyboardDoubleArrowLeft,"First page",page>0,edge=true){controlActivity++;jumpEdge(0)}
                            ReaderArrow(Icons.Filled.KeyboardArrowLeft,"Previous page",page>0){controlActivity++;jump(page-1)}
                            Row(Modifier.weight(1f),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                                Text("${(if(sliding)slide.toInt() else page)+1}",color=Color(0xFFF1D9E8),fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                                Text(" / $pageCount",color=Color(0xFFAF8CA4),fontSize=12.sp,maxLines=1)
                            }
                            ReaderArrow(Icons.Filled.KeyboardArrowRight,"Next page",page<pageCount-1){controlActivity++;jump(page+1)}
                            ReaderArrow(Icons.Filled.KeyboardDoubleArrowRight,"Last page",page<pageCount-1,edge=true){controlActivity++;jumpEdge(pageCount-1)}
                        }
                        Slider(value=slide,onValueChange={controlActivity++;undoEdge=null;sliding=true;slide=it},onValueChangeFinished={sliding=false;controlActivity++;jump(slide.toInt())},valueRange=0f..(pageCount-1).coerceAtLeast(1).toFloat(),enabled=pageCount>1,
                            modifier=Modifier.fillMaxWidth().height(32.dp),
                            thumb={Box(Modifier.size(8.dp).background(ACCENT,RoundedCornerShape(50)))},
                            track={Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(Color(0xFF493842))){
                                Box(Modifier.fillMaxWidth((slide/(pageCount-1).coerceAtLeast(1)).coerceIn(0f,1f)).fillMaxHeight().background(ACCENT))
                            }})
                    }
                }
            }
        }
    }
}

@Composable private fun ReaderMode(label:String,selected:Boolean,modifier:Modifier=Modifier,onClick:()->Unit){
    Box(modifier.heightIn(min=48.dp).clip(VELVET_RADIUS)
        .clickable(role=androidx.compose.ui.semantics.Role.Button,onClick=onClick),contentAlignment=Alignment.Center){
        Text(label,color=if(selected)ACCENT else MUTED,fontSize=12.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
        if(selected)Box(Modifier.align(Alignment.BottomCenter).padding(bottom=4.dp).fillMaxWidth(.58f).height(2.dp).clip(RoundedCornerShape(1.dp)).background(ACCENT))
    }
}
@Composable private fun ReaderArrow(icon:ImageVector,label:String,enabled:Boolean,edge:Boolean=false,onClick:()->Unit){
    IconButton(onClick=onClick,enabled=enabled,modifier=Modifier.size(44.dp)){
        Icon(icon,label,tint=if(!enabled)MUTED.copy(alpha=.38f)else if(edge)Color(0xFFAF8CA4)else ACCENT,modifier=Modifier.size(if(edge)22.dp else 30.dp))
    }
}

@Composable private fun DisplayPage(g:Gallery,index:Int,modifier:Modifier,highRes:Boolean,priority:Boolean,trim:Boolean,onRatio:(Float)->Unit) {
    val url=g.pageUrls.getOrNull(index)
    val mediaActive=LocalMediaActive.current
    var preloadReady by remember(url){mutableStateOf(false)}
    LaunchedEffect(url,mediaActive,priority){
        if(mediaActive&&!priority&&!preloadReady){delay(120);preloadReady=true}
    }
    var retry by remember(g.id,index,url){mutableIntStateOf(0)}
    key(retry,trim){
    var failed by remember(g.id,index,url){mutableStateOf(false)}
    var loaded by remember(g.id,index,url){mutableStateOf(false)}
    Box(modifier.background(Color.Black),contentAlignment=Alignment.Center) {
        if(mediaActive&&(priority||preloadReady)&&url!=null)AsyncImage(model=readerPageModel(url,trim),contentDescription="Page ${index+1}",contentScale=ContentScale.Fit,
            alignment=Alignment.Center,modifier=Modifier.fillMaxSize(),onSuccess={state->
                val dimensions=state.painter.intrinsicSize
                if(dimensions!=Size.Unspecified)pageAspectRatio(dimensions.width,dimensions.height)?.let(onRatio)
                loaded=true;failed=false
            },onError={failed=true})
        if(mediaActive&&url!=null&&loaded&&!failed&&highRes)ZoomImageOverlay(url,Alignment.Center,trim)
        if(url==null||failed)Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Page unavailable",color=MUTED);if(url!=null)TextButton(onClick={retry++}){Text("Retry")}}
        else if(!loaded)CircularProgressIndicator(Modifier.size(26.dp),strokeWidth=2.dp)
    }
    }
}
@Composable private fun NaturalScrollPage(g:Gallery,index:Int,ratio:Float,highRes:Boolean,trim:Boolean,onRatio:(Float)->Unit){
    val url=g.pageUrls.getOrNull(index)
    val mediaActive=LocalMediaActive.current
    var retry by remember(g.id,index,url){mutableIntStateOf(0)}
    key(retry,trim){
    var failed by remember(g.id,index,url){mutableStateOf(false)}
    var loaded by remember(g.id,index,url){mutableStateOf(false)}
    Box(Modifier.fillMaxWidth().aspectRatio(ratio).background(Color.Black),contentAlignment=Alignment.Center){
        if(mediaActive&&url!=null)AsyncImage(model=readerPageModel(url,trim),contentDescription="Page ${index+1}",modifier=Modifier.fillMaxSize(),
            contentScale=ContentScale.Fit,alignment=Alignment.TopCenter,
            onSuccess={state->
                val size=state.painter.intrinsicSize
                if(size!=Size.Unspecified)pageAspectRatio(size.width,size.height)?.let{if(kotlin.math.abs(it-ratio)>.01f)onRatio(it)}
                loaded=true;failed=false
            },onError={failed=true})
        if(mediaActive&&url!=null&&loaded&&!failed&&highRes)ZoomImageOverlay(url,trim=trim)
        if(url==null||failed)Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Page unavailable",color=MUTED);if(url!=null)TextButton(onClick={retry++}){Text("Retry")}}
        else if(!loaded)CircularProgressIndicator(Modifier.size(26.dp),strokeWidth=2.dp)
    }
    }
}

@Composable private fun readerPageModel(url:String,trim:Boolean):Any {
    val context=LocalContext.current
    return remember(context,url,trim){
        if(trim)ImageRequest.Builder(context).data(url).allowHardware(false).transformations(WhiteMarginTransformation).build() else url
    }
}

/** Decode at most one larger image after zoom settles. Keep the original visible, even if upgrade fails. */
@Composable private fun ZoomImageOverlay(url:String,alignment:Alignment=Alignment.TopCenter,trim:Boolean=false){
    val context=LocalContext.current
    var requested by remember(url){mutableStateOf(false)}
    LaunchedEffect(url){delay(220);requested=true}
    if(requested)BoxWithConstraints(Modifier.fillMaxSize()){
        val density=LocalDensity.current
        // A strict per-image bound protects memory on high-DPI and unusually tall pages.
        val width=with(density){(maxWidth.toPx()*2f).toInt()}.coerceIn(1,2048)
        val height=with(density){(maxHeight.toPx()*2f).toInt()}.coerceIn(1,2560)
        val request=remember(context,url,width,height,trim){ImageRequest.Builder(context).data(url).size(width,height).precision(Precision.EXACT).memoryCachePolicy(CachePolicy.READ_ONLY).apply{if(trim){allowHardware(false);transformations(WhiteMarginTransformation)}}.build()}
        var ready by remember(request){mutableStateOf(false)}
        AsyncImage(model=request,contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Fit,alignment=alignment,alpha=if(ready)1f else 0f,onSuccess={ready=true},onError={ready=false})
    }
}

@Composable private fun SamplePage(g:Gallery,index:Int,modifier:Modifier) {
    Column(modifier.background(Color(0xFFF1EEE9)).padding(if(LocalReaderSettings.current.trimMargins)8.dp else 24.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(g.title.uppercase(),fontSize=12.sp,color=Color(0xFF34343B),fontWeight=FontWeight.Bold)
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val ink=Color(0xFF34343B)
            val s=5.dp.toPx()
            val h=(size.height-s*2)/3
            for(i in 0..2) {
                val y=(h+s)*i
                drawRect(ink,Offset(0f,y),Size(size.width,h),style=Stroke(2.dp.toPx()))
                val cx=size.width*(.36f+(i%2)*.26f)
                drawCircle(ink.copy(alpha=.2f),h*.37f,Offset(cx,y+h*.48f))
                for(j in 0..5) drawLine(ink.copy(alpha=.35f),Offset(0f,y+h*j/6f),Offset(size.width*.25f,y+h*j/6f),1.dp.toPx())
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text("Original placeholder page",color=Color(0xFF51515A),fontSize=12.sp)
            Text("${index+1}",color=Color(0xFF34343B),fontWeight=FontWeight.Bold)
        }
    }
}


@Composable internal fun GallerySkeleton(layoutInHeader:Boolean=false){
    val columns=LocalReaderSettings.current.columns
    val pulse=rememberCoverShimmer()
    Column(Modifier.fillMaxSize()){
    if(!layoutInHeader)Row(Modifier.fillMaxWidth().padding(end=6.dp),horizontalArrangement=Arrangement.End){GalleryCycleButton()}
    LazyVerticalGrid(columns=GridCells.Fixed(columns),modifier=Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(6.dp),
        horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
        items(columns*4){LoadingCover(Modifier.fillMaxWidth().aspectRatio(.70f),pulse)}
    }
    }
}
