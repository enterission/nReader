package no.mangareader.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

internal const val EXTRAS_PREF="reader_extras"
internal const val EXTRAS_KEY="data"
private const val MAX_EXTRAS=10000
private const val MAX_EXTRAS_BYTES=2*1024*1024

internal data class HiddenGallery(val id:String,val title:String)
internal data class BookmarkedGallery(val id:String,val title:String,val thumbnail:String,val pages:Int,
    val tags:Set<Long>,val names:Set<String>,val palette:Int,val marks:Set<Int>){
    val live get()=offlineId(id)!=null
    fun gallery(cdn:ApiCdn?=null)=Gallery(id,title,"",names.toList(),pages,0,0,0,0,0,palette,
        thumbnailUrl=if(live)cdn?.url(thumbnail,true)else null,thumbnailPath=thumbnail,live=live,tagIds=tags)
}
internal data class ExtrasData(val hidden:List<HiddenGallery> = emptyList(),val bookmarks:List<BookmarkedGallery> = emptyList(),val collections:List<MangaCollection> = emptyList())
internal fun extrasValidId(id:String)=offlineId(id)!=null||id.matches(Regex("[A-Za-z0-9_-]{1,40}"))
internal fun galleryIdentityAllowed(id:String,live:Boolean,tagIds:Set<Long>,hidden:Set<String>,blockedIds:Set<Long>):Boolean =
    id !in hidden && tagIds.none{it in blockedIds} && (!live||blockedIds.isEmpty()||tagIds.isNotEmpty())
internal fun galleryAllowed(g:Gallery,hidden:Set<String>,blockedIds:Set<Long> = emptySet(),blockedNames:Set<String> = emptySet()):Boolean =
    galleryIdentityAllowed(g.id,g.live,g.tagIds,hidden,blockedIds)&&g.tags.none{tag->blockedNames.any{it.equals(tag,true)}}
internal fun readingSummary(rows:List<Gallery>,positions:Map<String,Int>):Pair<Int,Int>{
    val known=rows.distinctBy{it.id}.filter{it.pages>0&&positions.containsKey(it.id)}
    return known.size to known.count{it.completed(positions)}
}
private fun hiddenJson(rows:List<HiddenGallery>)=JSONArray().apply{
    rows.forEach{put(JSONObject().put("id",it.id).put("title",it.title))}
}
private fun bookmarksJson(rows:List<BookmarkedGallery>)=JSONArray().apply{rows.forEach{e->
    put(JSONObject().put("id",e.id).put("title",e.title).put("thumbnail",e.thumbnail).put("pages",e.pages)
        .put("tags",JSONArray(e.tags.toList())).put("names",JSONArray(e.names.toList())).put("palette",e.palette)
        .put("marks",JSONArray(e.marks.sorted())))
}}
internal fun extrasJson(data:ExtrasData):JSONObject=JSONObject().put("hidden",hiddenJson(data.hidden))
    .put("bookmarks",bookmarksJson(data.bookmarks)).put("collections",collectionsJson(data.collections))

/** Separate immutable sections; edits to one register do not serialize all others.
 * As before, the complete validated string is staged synchronously before preference apply. */
internal class ExtrasEncodingCache{
    private var hidden:List<HiddenGallery>?=null
    private var bookmarks:List<BookmarkedGallery>?=null
    private var collections:List<MangaCollection>?=null
    private var hiddenText="[]";private var bookmarksText="[]";private var collectionsText="[]"
    fun encode(data:ExtrasData):String{
        if(hidden!==data.hidden){hiddenText=hiddenJson(data.hidden).toString();hidden=data.hidden}
        if(bookmarks!==data.bookmarks){bookmarksText=bookmarksJson(data.bookmarks).toString();bookmarks=data.bookmarks}
        if(collections!==data.collections){collectionsText=collectionsJson(data.collections).toString();collections=data.collections}
        return "{\"hidden\":$hiddenText,\"bookmarks\":$bookmarksText,\"collections\":$collectionsText}"
    }
}

internal fun parseExtras(raw:JSONObject):ExtrasData{
    require(raw.toString().length<=MAX_EXTRAS_BYTES)
    fun text(o:JSONObject,k:String,max:Int):String {
        val s=o.get(k);require(s is String&&s.length<=max&&s.none{it.isISOControl()});return s
    }
    fun integer(v:Any,max:Int):Int {
        require(v is Number);val n=v.toLong();require(n in 0L..max.toLong()&&v.toDouble()==n.toDouble());return n.toInt()
    }
    fun id(o:JSONObject)=text(o,"id",40).also{require(extrasValidId(it))}
    val h=raw.getJSONArray("hidden");val b=raw.getJSONArray("bookmarks")
    require(h.length()<=MAX_EXTRAS&&b.length()<=MAX_EXTRAS)
    val hidden=(0 until h.length()).map{val o=h.getJSONObject(it);HiddenGallery(id(o),text(o,"title",2048))}
    val bookmarks=(0 until b.length()).map{i->
        val o=b.getJSONObject(i);val pages=integer(o.get("pages"),10000);require(pages>0)
        val tagArray=o.getJSONArray("tags");val nameArray=o.getJSONArray("names");val marks=o.getJSONArray("marks")
        require(tagArray.length()<=2048&&nameArray.length()<=2048&&marks.length() in 1..pages)
        val ids=(0 until tagArray.length()).map{j->val n=tagArray.get(j);require(n is Number);val k=n.toLong();require(k>0&&n.toDouble()==k.toDouble());k}.toSet()
        val names=(0 until nameArray.length()).map{j->val n=nameArray.get(j);require(n is String&&n.length<=256&&n.none{it.isISOControl()});n}.toSet()
        val indices=(0 until marks.length()).map{integer(marks.get(it),pages-1)}.toSet()
        require(indices.size==marks.length())
        BookmarkedGallery(id(o),text(o,"title",2048),text(o,"thumbnail",4096),pages,ids,names,integer(o.get("palette"),5),indices)
    }
    require(hidden.distinctBy{it.id}.size==hidden.size&&bookmarks.distinctBy{it.id}.size==bookmarks.size)
    return ExtrasData(hidden,bookmarks,if(raw.has("collections"))parseCollections(raw.getJSONArray("collections"))else emptyList())
}

/** One private register, reused by all screens. Never used for account sync or media URLs. */
internal class LibraryExtras(context:Context){
    private val prefs=context.applicationContext.getSharedPreferences(EXTRAS_PREF,Context.MODE_PRIVATE)
    val storageReadable:Boolean
    private val encoding=ExtrasEncodingCache()
    var data by mutableStateOf(ExtrasData())
        private set
    init{
        val initial=runCatching{parseExtras(JSONObject(prefs.getString(EXTRAS_KEY,extrasJson(ExtrasData()).toString())!!))}
        storageReadable=initial.isSuccess
        data=initial.getOrDefault(ExtrasData())
        if(storageReadable)encoding.encode(data)
    }
    private val markIndex by derivedStateOf{data.bookmarks.associate{it.id to it.marks}}
    val hiddenIds by derivedStateOf{data.hidden.map{it.id}.toSet()}
    fun isHidden(id:String)=id in hiddenIds
    fun marks(id:String)=markIndex[id].orEmpty()
    private fun clean(s:String,max:Int)=s.filterNot{it.isISOControl()}.take(max)
    private fun write(next:ExtrasData):Boolean{
        if(!storageReadable)return false
        if(next==data)return true
        val raw=encoding.encode(next)
        if(next.hidden.size>MAX_EXTRAS||next.bookmarks.size>MAX_EXTRAS||next.collections.size>MAX_COLLECTIONS||next.collections.sumOf{it.entries.size}>MAX_COLLECTION_MEMBERS||raw.length>MAX_EXTRAS_BYTES)return false
        val bytes=raw.toByteArray(Charsets.UTF_8).size
        // Legacy versions bounded UTF-16 characters. Permit reducing a legacy oversized
        // register, but never silently discard it or enlarge it further.
        if(bytes>MAX_EXTRAS_BYTES&&bytes>=(prefs.getString(EXTRAS_KEY,"")?: "").toByteArray(Charsets.UTF_8).size)return false
        prefs.edit().putString(EXTRAS_KEY,raw).apply();data=next;return true
    }
    fun createCollection(name:String,live:Boolean):String? {
        val trimmed=name.trim()
        if(!validCollectionName(trimmed)||data.collections.any{it.live==live&&it.name.equals(trimmed,true)})return null
        val id=java.util.UUID.randomUUID().toString()
        return id.takeIf{write(data.copy(collections=data.collections+MangaCollection(id,trimmed,live)))}
    }
    fun renameCollection(id:String,name:String):Boolean{
        val row=data.collections.firstOrNull{it.id==id}?:return false
        val trimmed=name.trim()
        if(!validCollectionName(trimmed)||data.collections.any{it.id!=id&&it.live==row.live&&it.name.equals(trimmed,true)})return false
        return write(data.copy(collections=data.collections.map{if(it.id==id)it.copy(name=trimmed)else it}))
    }
    fun deleteCollection(id:String)=write(data.copy(collections=data.collections.filterNot{it.id==id}))
    fun setMembership(g:Gallery,selected:Set<String>):Boolean{
        if(isHidden(g.id)||!validCollectionGalleryId(g.id,g.live)||g.pages !in 1..10000)return false
        return write(data.copy(collections=applyMembership(data.collections,collectionSnapshot(g),selected)))
    }
    fun removeFromCollection(id:String,galleryId:String)=write(data.copy(collections=data.collections.map{
        if(it.id==id)it.copy(entries=it.entries.filterNot{e->e.id==galleryId})else it
    }))
    fun hide(g:Gallery):Boolean=if(!extrasValidId(g.id))false else if(isHidden(g.id))true
        else write(data.copy(hidden=listOf(HiddenGallery(g.id,clean(g.title,2048)))+data.hidden))
    fun unhide(id:String)=write(data.copy(hidden=data.hidden.filterNot{it.id==id}))
    fun toggle(g:Gallery,index:Int):Boolean{
        if(isHidden(g.id)||!extrasValidId(g.id)||g.pages !in 1..10000||index !in 0 until g.pages)return false
        val current=marks(g.id).filter{it in 0 until g.pages}.toSet()
        val next=if(index in current)current-index else current+index
        val others=data.bookmarks.filterNot{it.id==g.id}
        if(next.isEmpty())return write(data.copy(bookmarks=others))
        val row=BookmarkedGallery(g.id,clean(g.title,2048),if(g.live)clean(g.thumbnailPath,4096)else "",g.pages,
            g.tagIds.takeIf{it.size<=MAX_SAVED_TAG_IDS}?.filter{it>0}?.toSet().orEmpty(),g.tags.map{clean(it,256)}.take(2048).toSet(),g.palette.coerceIn(0,5),next)
        return write(data.copy(bookmarks=listOf(row)+others))
    }
    fun remove(id:String,index:Int):Boolean{
        val entry=data.bookmarks.firstOrNull{it.id==id}?:return true
        val next=entry.marks-index
        return write(data.copy(bookmarks=data.bookmarks.mapNotNull{e->if(e.id!=id)e else if(next.isEmpty())null else e.copy(marks=next)}))
    }
}
internal val LocalLibraryExtras=staticCompositionLocalOf<LibraryExtras>{error("Library extras missing")}
internal enum class LibrarySection(val label:String){FAVORITES("Favorites"),DOWNLOADS("Downloads"),BOOKMARKS("Bookmarks"),COLLECTIONS("Collections")}

@Composable internal fun HiddenGalleryList(live:Boolean){
    val extras=LocalLibraryExtras.current
    val rows=extras.data.hidden.filter{(offlineId(it.id)!=null)==live}
    if(rows.isEmpty())Column(Modifier.fillMaxWidth().padding(vertical=28.dp),horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Outlined.Visibility,null,tint=MUTED,modifier=Modifier.size(32.dp));Spacer(Modifier.height(10.dp));Text("No hidden hentai.",color=MUTED,fontSize=13.sp)}
    var limit by remember{mutableIntStateOf(40)}
    rows.take(limit).forEach{entry->
        Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text(entry.title.ifBlank{"Gallery"},fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text("#"+entry.id.removePrefix("net:"),fontSize=11.sp,color=MUTED)
            }
            TextButton(onClick={extras.unhide(entry.id)}){Icon(Icons.Outlined.Visibility,null,modifier=Modifier.size(16.dp));Spacer(Modifier.width(4.dp));Text("Unhide")}
        }
        HorizontalDivider(color=LINE)
    }
    if(rows.size>limit)TextButton(onClick={limit+=40}){Text("Show more")}
}
/** Reusable inline page list. A capped initial display avoids laying out hundreds of rows. */
@Composable internal fun BookmarkPages(g:Gallery,onJump:(Int)->Unit){
    val extras=LocalLibraryExtras.current
    val marks=extras.marks(g.id).filter{it in 0 until g.pages}.sorted()
    var limit by remember(g.id){mutableIntStateOf(40)}
    var note by remember(g.id){mutableStateOf("")}
    Column(Modifier.fillMaxWidth().padding(start=12.dp,end=4.dp)){
        marks.take(limit).forEach{index->
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.weight(1f).heightIn(min=44.dp).clip(VELVET_RADIUS)
                    .clickable(role=Role.Button){onJump(index)},verticalAlignment=Alignment.CenterVertically){
                    Icon(Icons.Outlined.BookmarkBorder,null,tint=ACCENT,modifier=Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Page "+(index+1),modifier=Modifier.weight(1f),fontSize=13.sp)
                    Icon(Icons.Outlined.ChevronRight,null,tint=ACCENT)
                }
                IconButton(onClick={if(!extras.remove(g.id,index))note="Could not remove bookmark." else note=""}){
                    Icon(Icons.Outlined.DeleteOutline,"Remove bookmark",tint=MUTED,modifier=Modifier.size(20.dp))
                }
            }
            HorizontalDivider(color=LINE)
        }
        if(marks.size>limit)TextButton(onClick={limit+=40}){Text("Show more")}
        if(note.isNotBlank())Text(note,color=ACCENT,fontSize=12.sp)
    }
}

@Composable internal fun BookmarkLibrary(live:Boolean,resolve:(BookmarkedGallery)->Gallery?,onOpen:(Gallery,Int)->Unit){
    val extras=LocalLibraryExtras.current
    val rows=extras.data.bookmarks.filter{it.live==live&&!extras.isHidden(it.id)}.mapNotNull{entry->resolve(entry)?.let{entry to it}}
    var selected by remember{mutableStateOf<String?>(null)}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(horizontal=8.dp,vertical=4.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        if(rows.isEmpty())item{Text("No bookmarks yet.",color=MUTED,modifier=Modifier.padding(16.dp))}
        items(rows,key={it.first.id}){(entry,g)->
            Column{
            Row(Modifier.fillMaxWidth().heightIn(min=72.dp).clip(VELVET_RADIUS)
                .clickable(role=Role.Button){selected=if(selected==g.id)null else g.id}.padding(4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Cover(g,Modifier.size(42.dp,60.dp).clip(VELVET_RADIUS),showTitle=false)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text(g.title,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text("${entry.marks.size} "+(if(entry.marks.size==1)"bookmark" else "bookmarks"),fontSize=11.sp,color=MUTED)
                    Text("Pages "+entry.marks.sorted().take(5).joinToString(", "){(it+1).toString()}+(if(entry.marks.size>5)"…" else ""),fontSize=11.sp,color=ACCENT)
                }
                Icon(Icons.Outlined.ChevronRight,null,tint=ACCENT)
            }
            if(selected==g.id)BookmarkPages(g){index->onOpen(g,index)}
            }
        }
    }
}
