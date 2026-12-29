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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.LazyGridState
import android.view.WindowManager
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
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
    HISTORY("History", Icons.Outlined.History)
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Startup always opens the credential screen. Apply protection before the first frame.
        // AppEntry retains the flag on that screen and according to the user's privacy options.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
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
@Composable internal fun ReaderApp(source: GallerySource,onConnectApi: (()->Unit)?=null) {
    val settings=LocalReaderSettings.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("reader_library", Context.MODE_PRIVATE) }
    val catalog = remember(source) { source.catalog() }
    val allTags = remember(catalog) { catalog.flatMap { it.tags }.distinct().sorted() }
    val tagCounts=remember(catalog){catalog.flatMap{it.tags}.groupingBy{it}.eachCount()}
    var browseAll by remember{mutableStateOf(false)}
    var focusTagSearch by remember{mutableStateOf(false)}
    var tagDraft by remember{mutableStateOf("")}
    var tagSort by remember{mutableStateOf(TagSort.POPULAR)}
    var tagLetter by remember{mutableStateOf("All")}
    var blockedTags by remember { mutableStateOf(prefs.getStringSet("blocked_tags",emptySet())!!.toSet()) }
    var showSettings by remember { mutableStateOf(false) }
    var favoriteTags by remember { mutableStateOf(prefs.getStringSet("favorite_tags", emptySet())!!.toSet()) }
    var destination by remember { mutableStateOf(Destination.HOME) }
    var focusSearch by remember { mutableStateOf(false) }
    var searchReturn by remember { mutableStateOf(Destination.HOME) }
    val homeGrid=rememberLazyGridState()
    val searchGrid=rememberLazyGridState()
    val favoritesGrid=rememberLazyGridState()
    val historyGrid=rememberLazyGridState()
    val tagsList=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val keyboard=LocalSoftwareKeyboardController.current
    val focusManager=LocalFocusManager.current
    var feed by remember { mutableStateOf(Feed.TODAY) }
    var query by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(SearchMode.TITLE) }
    var filters by remember { mutableStateOf(CatalogFilters()) }
    var sort by remember { mutableStateOf(Feed.LATEST) }
    var include by remember { mutableStateOf(setOf<String>()) }
    var exclude by remember { mutableStateOf(setOf<String>()) }
    var builderSnapshot by remember{mutableStateOf<Pair<Set<String>,Set<String>>?>(null)}
    var builderTagView by remember{mutableStateOf<Triple<Boolean,String,String>?>(null)}
    fun restoreTagView(){builderTagView?.let{browseAll=it.first;tagDraft=it.second;tagLetter=it.third};builderTagView=null}
    fun openBuilder(){builderSnapshot=include to exclude;builderTagView=Triple(browseAll,tagDraft,tagLetter);browseAll=false;focusTagSearch=true;tagDraft="";tagLetter="All";destination=Destination.TAGS;keyboard?.hide();focusManager.clearFocus();scope.launch{tagsList.scrollToItem(0)}}
    fun cancelBuilder(){builderSnapshot?.let{include=it.first-blockedTags;exclude=it.second-blockedTags};builderSnapshot=null;restoreTagView();destination=Destination.SEARCH}

    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())!!.toSet()) }
    var favoriteOrder by remember{mutableStateOf(prefs.getString("favorite_order","")!!.split(",").filter{it.isNotBlank()})}
    var favoriteSort by remember{mutableStateOf(runCatching{FavoriteSort.valueOf(prefs.getString("favorite_sort","RECENT")!!)}.getOrDefault(FavoriteSort.RECENT))}
    var history by remember { mutableStateOf(prefs.getString("history", "")!!.split(",").filter { it.isNotBlank() }) }
    val positions = remember { mutableStateMapOf<String,Int>().apply {
        catalog.forEach { g -> if(prefs.contains("page_"+g.id))put(g.id,prefs.getInt("page_" + g.id,0)) }
    } }
    var detail by remember { mutableStateOf<Gallery?>(null) }
    var reading by remember { mutableStateOf(false) }

    fun recordTags(tags:Iterable<String>){}
    fun toggleBlock(tag:String){
        blockedTags=if(tag in blockedTags)blockedTags-tag else blockedTags+tag
        include=include-tag;exclude=exclude-tag
        prefs.edit().putStringSet("blocked_tags",blockedTags).apply()
    }
    fun clearHistory(){
        history=emptyList();positions.clear()
        val editor=prefs.edit().remove("history")
        prefs.all.keys.filter{it.startsWith("page_")}.forEach{editor.remove(it)}
        editor.apply()
    }
    fun toggleFavoriteTag(tag: String) {
        favoriteTags = if (tag in favoriteTags) favoriteTags - tag else favoriteTags + tag
        prefs.edit().putStringSet("favorite_tags", favoriteTags).apply()
    }
    fun enterSearch(focus:Boolean=false){
        if(!focus){keyboard?.hide();focusManager.clearFocus()}
        if(builderSnapshot!=null){builderSnapshot=null;restoreTagView()}else if(destination!=Destination.SEARCH)searchReturn=destination
        focusSearch=focus;destination=Destination.SEARCH;scope.launch{searchGrid.scrollToItem(0)}
    }
    fun closeSearch(){
        keyboard?.hide();focusManager.clearFocus();focusSearch=false
        destination=if(searchReturn==Destination.SEARCH)Destination.HOME else searchReturn
    }
    fun applyQuick(tag: String) {
        if(tag in blockedTags)return
        if (tag in include) {
            include = include - tag
        } else {
            include = include + tag
            exclude = exclude - tag
            if(destination!=Destination.TAGS)recordTags(listOf(tag))
        }
        if(destination!=Destination.TAGS)enterSearch()
    }

    fun toggleFavorite(g: Gallery) {
        val was=g.id in favorites
        favorites=if(was)favorites-g.id else favorites+g.id
        favoriteOrder=favoriteOrder.filter{it!=g.id}+(if(was)emptyList()else listOf(g.id))
        prefs.edit().putStringSet("favorites",favorites).putString("favorite_order",favoriteOrder.joinToString(",")).apply()
    }
    fun startReading(g: Gallery) {
        if(settings.saveHistory){val initial=g.resumePage(positions);history = listOf(g.id) + history.filter { it != g.id };prefs.edit().putString("history", history.joinToString(",")).apply();positions[g.id]=initial;prefs.edit().putInt("page_"+g.id,initial).apply()}
        reading = true
    }
    fun mark(g:Gallery,done:Boolean){
        if(!settings.saveHistory)return
        if(done){positions[g.id]=g.pages-1;history=listOf(g.id)+history.filter{it!=g.id};prefs.edit().putInt("page_"+g.id,g.pages-1).apply()}
        else{positions.remove(g.id);history=history.filter{it!=g.id};prefs.edit().remove("page_"+g.id).apply()}
        prefs.edit().putString("history",history.joinToString(",")).apply()
    }
    fun openRead(g:Gallery){detail=g;startReading(g)}
    fun savePosition(id: String, page: Int) {
        if (settings.saveHistory && positions[id] != page) {
            positions[id] = page
            prefs.edit().putInt("page_" + id,page).apply()
        }
    }
    BackHandler(enabled = reading || detail != null || destination != Destination.HOME) {
        when {
            reading -> reading = false
            detail != null -> detail = null
            builderSnapshot!=null && destination==Destination.TAGS -> cancelBuilder()
            destination == Destination.SEARCH -> closeSearch()
            else -> destination = Destination.HOME
        }
    }
    if(showSettings){SettingsScreen({showSettings=false},{clearHistory()});return}
    val selected = detail
    if (selected != null && reading) {
        ReaderScreen(selected, if(settings.saveHistory) selected.resumePage(positions) else 0,
            { savePosition(selected.id,it) }, { reading = false })
        return
    }
    if (selected != null) {
        DetailScreen(selected, selected.id in favorites, if(settings.saveHistory) positions[selected.id] ?: 0 else 0,
            { detail = null }, { toggleFavorite(selected) }, { startReading(selected) },
            { tag -> detail = null; query = ""; include = setOf(tag); exclude = emptySet(); recordTags(listOf(tag)); enterSearch() },completed=selected.completed(positions))
        return
    }
    Scaffold(
        containerColor = BG,
        topBar = {EditorialHeader(destination,"Offline preview",{enterSearch(true)},{closeSearch()},{showSettings=true},builderSnapshot!=null&&destination==Destination.TAGS,{cancelBuilder()})},
        bottomBar = {EditorialNavigation(destination){keyboard?.hide();focusManager.clearFocus();focusSearch=false;if(builderSnapshot!=null&&it!=Destination.TAGS)cancelBuilder();destination=it}}
    ) { insets ->
        Column(Modifier.padding(insets).fillMaxSize()) {
            when(destination) {
                Destination.HOME -> {
                    if(onConnectApi!=null)ApiConnectionNotice(onConnectApi)
                    EditorialFeeds(feed){feed=it;scope.launch{homeGrid.scrollToItem(0)}}
                    Text(if(feed==Feed.LATEST)"Latest releases" else "Popular · "+feed.label,
                        modifier=Modifier.padding(start=10.dp,top=9.dp,bottom=9.dp),fontSize=11.sp,color=MUTED,fontWeight=FontWeight.Medium)
                    GalleryGrid(catalog.filtered("",emptySet(),blockedTags).ranked(feed), favorites, positions, onOpen = { detail = it }, onFavorite = { toggleFavorite(it) },onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=homeGrid)
                }
                Destination.SEARCH -> {
                    Row(Modifier.fillMaxWidth().padding(end=10.dp),verticalAlignment=Alignment.CenterVertically){
                        EditorialSearchField(query,{query=it},mode.hint,{},autoFocus=focusSearch,onAutoFocusConsumed={focusSearch=false},modifier=Modifier.weight(1f))
                        SearchFilterButton(filters){filters=it;scope.launch{searchGrid.scrollToItem(0)}}
                    }
                    SearchModes(mode){mode=it;scope.launch{searchGrid.scrollToItem(0)}}
                    val matches=catalog.searchCatalog(query,mode,filters,positions,include,exclude+blockedTags)
                    SelectedTagsRow(include.sorted(),exclude.sorted(),{it},{t,positive->if(positive)include=include-t else exclude=exclude-t},{openBuilder()},{keyboard?.hide();matches.randomOrNull()?.let{detail=it}},matches.isNotEmpty())
                    SearchRankingTabs(sort){sort=it;scope.launch{searchGrid.scrollToItem(0)}}
                    Text("${matches.size} results",color=MUTED,fontSize=11.sp,modifier=Modifier.padding(horizontal=10.dp,vertical=4.dp))
                    GalleryGrid(matches.ranked(sort),favorites,positions,{detail=it},{toggleFavorite(it)},onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=searchGrid)
                }
                Destination.TAGS -> {
                    val showTagList=browseAll||tagDraft.isNotBlank()
                    val visibleTags=if(showTagList)sortDemoTags(tagCounts,tagDraft,tagLetter,tagSort) else emptyList()
                    LazyColumn(Modifier.weight(1f),state=tagsList,contentPadding=PaddingValues(start=10.dp,end=10.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        item(key="tag-tools"){
                            Column{
                                TagBuilderPanel(include.sorted(),exclude.sorted(),{it},{t,positive->if(positive)include=include-t else exclude=exclude-t}){EditorialSearchField(tagDraft,{tagDraft=it},"Find tags…",{},autoFocus=focusTagSearch,onAutoFocusConsumed={focusTagSearch=false})}
                                if(!showTagList){
                                    FavoriteTagWrap((favoriteTags-blockedTags).sorted(),{it},{it in include},{applyQuick(it)})
                                    if(blockedTags.isNotEmpty()){
                                        Text("Blocked tags",color=MUTED,modifier=Modifier.padding(horizontal=4.dp,vertical=5.dp))
                                        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(blockedTags.sorted()){tag->InputChip(true,{toggleBlock(tag)},label={Text("⊘ $tag ×")})}}
                                    }
                                }
                                BrowseAllTags(browseAll){browseAll=!browseAll;if(!browseAll)tagLetter="All"}
                                TagBuilderActions(include.size+exclude.size,{include=emptySet();exclude=emptySet()},{enterSearch()},if(builderSnapshot!=null)({cancelBuilder()})else null)
                                TagGuide()
                                if(browseAll)TagIndexControls(tagSort,tagLetter,{tagSort=it;scope.launch{tagsList.scrollToItem(0)}},{tagLetter=it;if(it!="All")tagDraft="";scope.launch{tagsList.scrollToItem(0)}})
                                if(showTagList)Text("${visibleTags.size} tags",fontSize=11.sp,color=MUTED,modifier=Modifier.padding(4.dp))
                            }
                        }
                        items(visibleTags,key={"tag-"+it.key}){entry->
                            val tag = entry.key
                            Surface(shape=RoundedCornerShape(4.dp), color=PANEL) {
                                Row(Modifier.padding(horizontal=12.dp,vertical=5.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text(tag,fontWeight=FontWeight.Medium);Text("${entry.value} titles",color=MUTED,fontSize=12.sp) }
                                    IconButton(onClick={ toggleFavoriteTag(tag) }, modifier=Modifier.size(42.dp)) {
                                        Icon(if (tag in favoriteTags) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            if (tag in favoriteTags) "Remove favorite tag " + tag else "Favorite tag " + tag,
                                            tint=if (tag in favoriteTags) GOLD else MUTED)
                                    }
                                    FilterChip(selected=tag in include,enabled=tag !in blockedTags,onClick={ include=if(tag in include) include-tag else include+tag;exclude=exclude-tag },label={ Text("+") },colors=selectionColors(true))
                                    Spacer(Modifier.width(6.dp))
                                    FilterChip(selected=tag in exclude,onClick={ exclude=if(tag in exclude) exclude-tag else exclude+tag;include=include-tag },label={ Text("−") },colors=selectionColors(false))
                                    IconButton(onClick={toggleBlock(tag)},modifier=Modifier.size(34.dp)){Icon(Icons.Outlined.Block,if(tag in blockedTags)"Unblock $tag" else "Block $tag",tint=if(tag in blockedTags)ACCENT else MUTED)}
                                }
                            }
                        }
                        if(showTagList&&visibleTags.isEmpty())item{Text("No matching tags.",color=MUTED,modifier=Modifier.padding(16.dp))}
                    }

                }
                Destination.FAVORITES -> {
                    val ordered=(favoriteOrder.asReversed()+favorites.filter{it !in favoriteOrder}.sorted()).distinct().mapNotNull{id->catalog.find{it.id==id&&id in favorites}}
                    FavoriteSortBar(favoriteSort,ordered.size){favoriteSort=it;prefs.edit().putString("favorite_sort",it.name).apply();scope.launch{favoritesGrid.scrollToItem(0)}}
                    GalleryGrid(sortFavorites(ordered,favoriteSort,history),favorites,positions,{detail=it},{toggleFavorite(it)},"No favorites yet",onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=favoritesGrid)
                }
                Destination.HISTORY -> GalleryGrid(history.mapNotNull{ id -> catalog.find{ it.id==id } },favorites,positions,{ detail=it },{ toggleFavorite(it) },"No reading history yet",onRead={openRead(it)},onMark={g,done->mark(g,done)},gridState=historyGrid)
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun GalleryGrid(galleries: List<Gallery>, favorites: Set<String>, positions: Map<String,Int>,
    onOpen: (Gallery)->Unit, onFavorite: (Gallery)->Unit, empty: String="No matching titles",
    footer: (@Composable ()->Unit)? = null,
    onRead: ((Gallery)->Unit)?=null, onMark: ((Gallery,Boolean)->Unit)?=null,
    onNearEnd:(()->Unit)?=null,gridState:LazyGridState=rememberLazyGridState()) {
    val settings=LocalReaderSettings.current
    if(galleries.isEmpty() && footer==null) {
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Text(empty,color=MUTED) }
        return
    }
    val currentNearEnd by rememberUpdatedState(onNearEnd)
    LaunchedEffect(gridState,galleries.size,onNearEnd!=null){
        if(onNearEnd!=null && galleries.isNotEmpty())snapshotFlow{
            (gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index?:-1)>=galleries.size-1-settings.columns*2
        }.collect{near->if(near)currentNearEnd?.invoke()}
    }
    var menu by remember{mutableStateOf<Gallery?>(null)}
    val chosen=menu
    if(chosen!=null)AlertDialog(onDismissRequest={menu=null},title={Text(chosen.title)},text={
        Column{
            TextButton(onClick={menu=null;if(onRead!=null)onRead(chosen)else onOpen(chosen)}){Text(if(chosen.completed(positions))"Read again" else if(positions.containsKey(chosen.id))"Continue reading" else "Read")}
            TextButton(onClick={menu=null;onOpen(chosen)}){Text("View details")}
            TextButton(onClick={menu=null;onFavorite(chosen)}){Text(if(chosen.id in favorites)"Remove favorite" else "Add favorite")}
            if(settings.saveHistory&&onMark!=null){
                TextButton(onClick={menu=null;onMark(chosen,true)}){Text("Mark as completed")}
                TextButton(onClick={menu=null;onMark(chosen,false)}){Text("Mark as unread")}
            }
        }
    },confirmButton={TextButton(onClick={menu=null}){Text("Cancel")}})
    LazyVerticalGrid(state=gridState,columns=GridCells.Fixed(settings.columns),modifier=Modifier.fillMaxSize(),
        contentPadding=PaddingValues(start=10.dp,end=10.dp,bottom=22.dp),
        horizontalArrangement=Arrangement.spacedBy(if(settings.columns==4)5.dp else 7.dp),verticalArrangement=Arrangement.spacedBy(if(settings.columns==4)9.dp else 16.dp)) {
        items(galleries,key={it.id}) { g ->
            Column(Modifier.combinedClickable(onClick={if(settings.saveHistory&&positions.containsKey(g.id)&&onRead!=null)onRead(g)else onOpen(g)},onLongClick={menu=g})) {
                Box(Modifier.fillMaxWidth().aspectRatio(0.70f).clip(RoundedCornerShape(if(settings.columns==4)2.dp else 3.dp))) {
                    Cover(g, Modifier.matchParentSize(),showTitle=false)
                    val position=positions[g.id]
                    val compact=settings.columns==4
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()){
                        if(position!=null&&g.pages>0){
                            val done=g.completed(positions)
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
                    if(settings.showPages)Surface(Modifier.align(Alignment.TopStart).padding(if(compact)3.dp else 4.dp),shape=RoundedCornerShape(4.dp),color=BG.copy(alpha=.86f)){
                        Row(Modifier.height(if(compact)21.dp else 25.dp).padding(horizontal=if(compact)3.dp else 5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
                            Icon(Icons.Outlined.MenuBook,"Pages",tint=Color.White,modifier=Modifier.size(if(compact)11.dp else 14.dp))
                            Text(g.pages.toString(),color=Color.White,fontSize=if(compact)9.sp else 11.sp,maxLines=1)
                        }
                    }
                    Box(Modifier.align(Alignment.TopEnd).size(if(compact)34.dp else 44.dp).clickable{onFavorite(g)}.padding(if(compact)3.dp else 4.dp),contentAlignment=Alignment.TopEnd){
                        Surface(Modifier.size(if(compact)21.dp else 25.dp),shape=RoundedCornerShape(4.dp),color=BG.copy(alpha=.86f)){
                            Box(contentAlignment=Alignment.Center){Icon(if(g.id in favorites) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                if(g.id in favorites) "Remove favorite" else "Add favorite",tint=if(g.id in favorites) ACCENT else Color.White,modifier=Modifier.size(if(compact)13.dp else 15.dp))}
                        }
                    }
                }
            }
        }
        if(galleries.isEmpty())item(span={GridItemSpan(maxLineSpan)}){Text(empty,color=MUTED,modifier=Modifier.padding(20.dp))}
        if(footer != null) item(span={ GridItemSpan(maxLineSpan) }) { footer() }
    }
}

@Composable internal fun Cover(g: Gallery,modifier: Modifier=Modifier,showTitle:Boolean=true) {
    if(g.live){
        Box(modifier.clip(RoundedCornerShape(3.dp)).background(PANEL),contentAlignment=Alignment.Center){
            if(g.coverUrl != null || g.thumbnailUrl != null) {
                AsyncImage(model=g.coverUrl ?: g.thumbnailUrl,contentDescription="Cover",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            } else Text("Cover unavailable",color=MUTED,fontSize=12.sp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun DetailScreen(g: Gallery, favorite: Boolean, position: Int, back:()->Unit,
    toggle:()->Unit, read:()->Unit, onTag:(String)->Unit, completed:Boolean=false) {
    Scaffold(containerColor=BG,topBar={ TopAppBar(title={Text("Details")},navigationIcon={IconButton(onClick=back){Icon(Icons.Filled.ArrowBack,"Back")}},colors=TopAppBarDefaults.topAppBarColors(containerColor=BG)) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            item {
                Row(horizontalArrangement=Arrangement.spacedBy(15.dp)) {
                    Cover(g,Modifier.width(124.dp).aspectRatio(.70f))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text(g.title,fontSize=24.sp,fontWeight=FontWeight.Bold)
                        if(g.artist.isNotBlank()) Text(g.artist,color=MUTED)
                        Text("${g.pages} pages" + if(g.live) " · Live source" else " · Sample catalog",color=MUTED,fontSize=12.sp)
                        if(g.language.isNotBlank())Text(g.language.replaceFirstChar{it.uppercase()},color=MUTED,fontSize=12.sp)
                        if(!g.live) Text(g.description,color=MUTED,fontSize=12.sp)
                    }
                }
            }
            item {
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Button(onClick=read,shape=RoundedCornerShape(4.dp),enabled=!g.live || g.pageUrls.isNotEmpty(),modifier=Modifier.weight(1f)) { Icon(Icons.Outlined.MenuBook,null);Spacer(Modifier.width(7.dp));Text(if(completed) "Read again" else if(position>0) "Continue · page ${position+1}" else "Read") }
                    OutlinedButton(onClick=toggle,shape=RoundedCornerShape(4.dp)) { Icon(if(favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, if(favorite) "Remove favorite" else "Add favorite") }
                }
            }
            item { Text("Tags",fontWeight=FontWeight.Bold) }
            item { LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) { items(g.tags) { tag -> AssistChip(onClick={onTag(tag)},label={Text(tag)}) } } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun ReaderScreen(g: Gallery, initial: Int, onPage:(Int)->Unit, back:()->Unit) {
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
    var vertical by remember{mutableStateOf(settings.vertical)}
    var rtl by remember{mutableStateOf(settings.rtl)}
    var chrome by remember{mutableStateOf(!settings.immersive)}
    var controlActivity by remember{mutableIntStateOf(0)}
    LaunchedEffect(chrome,controlActivity,settings.autoHide){if(chrome&&settings.autoHide){delay(5000);chrome=false}}
    var hint by remember{mutableStateOf(settings.immersive)}
    LaunchedEffect(Unit){delay(2600);hint=false}
    var immersive by remember{mutableStateOf(settings.immersive)}
    var page by remember{mutableIntStateOf(initial.coerceIn(0,pageCount-1))}
    var slide by remember{mutableFloatStateOf(page.toFloat())}
    var sliding by remember{mutableStateOf(false)}
    var zoom by remember{mutableFloatStateOf(1f)}
    var offset by remember{mutableStateOf(Offset.Zero)}
    val list=rememberLazyListState(initialFirstVisibleItemIndex=page)
    val pager=rememberPagerState(initialPage=page,pageCount={pageCount})
    DisposableEffect(activity,chrome,immersive){
        val controller=activity?.let{WindowCompat.getInsetsController(it.window,view)}
        if(immersive&&!chrome){
            controller?.systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }else controller?.show(WindowInsetsCompat.Type.systemBars())
        onDispose{controller?.show(WindowInsetsCompat.Type.systemBars())}
    }
    LaunchedEffect(vertical){
        if(vertical){list.scrollToItem(page);snapshotFlow{list.firstVisibleItemIndex}.collect{page=it;if(!sliding)slide=it.toFloat();onPage(it)}}
        else {pager.scrollToPage(page);snapshotFlow{pager.settledPage}.collect{page=it;if(!sliding)slide=it.toFloat();onPage(it)}}
    }
    LaunchedEffect(page){zoom=1f;offset=Offset.Zero}
    fun jump(i:Int){val target=i.coerceIn(0,pageCount-1);zoom=1f;offset=Offset.Zero;scope.launch{if(vertical)list.scrollToItem(target)else pager.scrollToPage(target)}}
    fun toggleZoom(){zoom=if(zoom>1f)1f else 2f;offset=Offset.Zero}
    val gestures=Modifier.pointerInput(Unit){detectTapGestures(onTap={chrome=!chrome},onDoubleTap={toggleZoom()})}
    val pan=Modifier.pointerInput(zoom){if(zoom>1f)detectDragGestures{change,amount->change.consume();offset=Offset((offset.x+amount.x).coerceIn(-size.width/2f,size.width/2f),(offset.y+amount.y).coerceIn(-size.height/2f,size.height/2f))}}
    Box(Modifier.fillMaxSize().background(Color.Black)){
        val viewport=Modifier.fillMaxSize().then(gestures).then(pan).graphicsLayer{scaleX=zoom;scaleY=zoom;translationX=offset.x;translationY=offset.y}
        if(vertical)LazyColumn(state=list,modifier=viewport,userScrollEnabled=zoom<=1f,verticalArrangement=Arrangement.spacedBy(5.dp)){
            items(pageCount){i->DisplayPage(g,i,Modifier.fillMaxWidth().aspectRatio(.70f))}
        }else HorizontalPager(state=pager,modifier=viewport,reverseLayout=rtl,userScrollEnabled=zoom<=1f,beyondViewportPageCount=2){i->
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){DisplayPage(g,i,Modifier.fillMaxWidth().aspectRatio(.70f))}
        }
        if(!chrome&&hint)Surface(color=BG.copy(alpha=.85f),shape=RoundedCornerShape(8.dp),modifier=Modifier.align(Alignment.TopCenter).padding(12.dp)){Text("Tap page to show controls",fontSize=12.sp,modifier=Modifier.padding(8.dp))}
        if(chrome){
            Surface(color=BG.copy(alpha=.96f),modifier=Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()){
                Row(Modifier.fillMaxWidth().padding(7.dp),verticalAlignment=Alignment.CenterVertically){
                    IconButton(onClick=back){Icon(Icons.Filled.ArrowBack,"Back")}
                    Column(Modifier.weight(1f)){Text(g.title,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=16.sp);Text("${page+1} / $pageCount",color=MUTED,fontSize=12.sp)}
                    TextButton(onClick={immersive=true;chrome=false}){Text("Full screen")}
                }
            }
            Surface(color=BG.copy(alpha=.96f),modifier=Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()){
                Column(Modifier.padding(horizontal=14.dp,vertical=6.dp)){
                    Text("Page ${slide.toInt()+1} / $pageCount",color=MUTED,fontSize=12.sp)
                    Slider(value=slide,onValueChange={controlActivity++;sliding=true;slide=it},onValueChangeFinished={sliding=false;jump(slide.toInt())},valueRange=0f..(pageCount-1).coerceAtLeast(1).toFloat(),enabled=pageCount>1)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                        TextButton(onClick={controlActivity++;vertical=!vertical;zoom=1f;offset=Offset.Zero}){Text(if(vertical)"Swipe" else "Scroll")}
                        TextButton(onClick={controlActivity++;rtl=!rtl;settings.rtl=rtl;settings.save()}){Text(if(rtl)"RTL" else "LTR")}
                        TextButton(onClick={controlActivity++;toggleZoom()}){Text("Zoom")}
                        TextButton(onClick={chrome=false}){Text("Hide")}
                    }
                }
            }
        }
    }
}

@Composable private fun DisplayPage(g:Gallery,index:Int,modifier:Modifier) {
    if(!g.live) SamplePage(g,index,modifier)
    else Box(modifier.background(Color.Black),contentAlignment=Alignment.Center) {
        val url=g.pageUrls.getOrNull(index)
        if(url==null) Text("Page unavailable",color=MUTED)
        else AsyncImage(model=url,contentDescription="Page ${index+1}",contentScale=ContentScale.Fit,modifier=Modifier.fillMaxSize())
    }
}

@Composable private fun SamplePage(g:Gallery,index:Int,modifier:Modifier) {
    Column(modifier.background(Color(0xFFF1EEE9)).padding(24.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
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
