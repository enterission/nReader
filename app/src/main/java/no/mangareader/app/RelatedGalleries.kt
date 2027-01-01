package no.mangareader.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

internal fun parseRelatedResponse(raw:String,cdn:ApiCdn):List<Gallery>{
    val decoded=JSONTokener(raw).nextValue()
    val rows=when(decoded){
        is JSONArray->decoded
        is JSONObject->decoded.optJSONArray("result")?:decoded.optJSONArray("galleries")?:decoded.optJSONArray("related")
        else->null
    }?:throw ApiException("Unsupported recommendations response.")
    return (0 until minOf(rows.length(),100)).mapNotNull{index->
        val row=rows.optJSONObject(index)?:return@mapNotNull null
        val id=row.optLong("id",0)
        if(id<=0||row.optBoolean("blacklisted"))return@mapNotNull null
        val path=(row.opt("thumbnail") as? String)?:row.optJSONObject("thumbnail")?.optString("path")?:return@mapNotNull null
        val url=cdn.url(path,true)?:return@mapNotNull null
        val title=row.optString("english_title").ifBlank{row.optJSONObject("title")?.let{it.optString("english").ifBlank{it.optString("pretty")}}.orEmpty()}.ifBlank{"Untitled"}
        val pages=row.optInt("num_pages")
        if(pages<=0)return@mapNotNull null
        val ids=linkedSetOf<Long>()
        row.optJSONArray("tag_ids")?.let{a->for(i in 0 until a.length()){val t=a.optLong(i,-1);if(t>0)ids.add(t)}}
        row.optJSONArray("tags")?.let{a->for(i in 0 until a.length()){val t=a.optJSONObject(i)?.optLong("id",-1)?:-1L;if(t>0)ids.add(t)}}
        Gallery(id="net:$id",title=title,artist="",tags=emptyList(),pages=pages,added=0,today=0,weekly=0,monthly=0,allTime=0,palette=0,
            live=true,thumbnailUrl=url,thumbnailPath=path,tagIds=ids)
    }
}

/** Preserve provider order; with blocked tags, never display an unclassified live recommendation. */
internal fun eligibleRelated(rows:List<Gallery>,currentId:String,blocked:Set<Long>,hidden:Set<String> = emptySet()):List<Gallery> =
    rows.asSequence().filter{it.id!=currentId&&it.pages>0&&galleryAllowed(it,hidden,blocked)}
        .distinctBy{it.id}.take(6).toList()

/** Largest approved complete layout; retain at most six and never invent results. */
internal fun relatedLayout(available:Int,preferredColumns:Int):Pair<Int,Int>{
    val columns=preferredColumns.coerceIn(1,4)
    val count=when{available>=6->6;available>=4->4;else->available.coerceAtLeast(0)}
    return count to columns
}

@Composable private fun RelatedHeading(){
    Row(Modifier.fillMaxWidth().padding(start=4.dp),verticalAlignment=Alignment.CenterVertically){
        Text("Recommended hentai",fontSize=15.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
        GalleryCycleButton(boxed=true)
    }
}

@Composable internal fun RelatedGalleryRows(galleries:List<Gallery>,favorites:Set<String>,positions:Map<String,Int>,
    onOpen:(Gallery)->Unit,onFavorite:(Gallery)->Unit){
    val extras=LocalLibraryExtras.current
    var collectionTarget by remember{mutableStateOf<Gallery?>(null)}
    val mediaActive=LocalMediaActive.current
    LaunchedEffect(mediaActive){if(!mediaActive)collectionTarget=null}
    if(mediaActive)collectionTarget?.takeUnless{extras.isHidden(it.id)}?.let{g->AddToCollectionDialog(g){collectionTarget=null}}
    val visible=galleries.filterNot{extras.isHidden(it.id)}
    if(visible.isEmpty())return
    val (count,columns)=relatedLayout(visible.size,LocalReaderSettings.current.columns.coerceIn(1,4))
    Column(Modifier.fillMaxWidth().padding(horizontal=2.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
        RelatedHeading()
        visible.take(count).chunked(columns).forEach{row->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                row.forEach{g->GalleryTile(g,g.id in favorites,positions[g.id],onOpen,onFavorite,modifier=Modifier.weight(1f),onLongClick={collectionTarget=g},displayColumns=columns)}
                repeat(columns-row.size){Spacer(Modifier.weight(1f))}
            }
        }
    }
}

@Composable internal fun LiveRelatedSection(id:String,listState:LazyListState,enabled:Boolean,api:LiveApi,
    blocked:Set<Long>,languageNames:Map<Long,String>,favorites:Set<String>,positions:Map<String,Int>,
    onOpen:(Gallery)->Unit,onFavorite:(Gallery)->Unit){
    var raw by remember(id,api){mutableStateOf(api.cachedRelated(id))}
    var failed by remember(id,api){mutableStateOf(false)}
    var fetching by remember(id,api){mutableStateOf(false)}
    var retry by remember(id,api){mutableIntStateOf(0)}
    LaunchedEffect(id,api,enabled,retry){
        if(!enabled||raw!=null)return@LaunchedEffect
        // LazyColumn may precompose off-screen content. Require actual viewport visibility.
        snapshotFlow{listState.layoutInfo.visibleItemsInfo.any{it.key=="related-section"}}.first{it}
        failed=false;fetching=true
        try{raw=api.related(id)}
        catch(e:CancellationException){throw e}
        catch(_:Exception){failed=true}
        finally{fetching=false}
    }
    val rows=raw
    if(rows==null){
        Column(Modifier.fillMaxWidth().padding(horizontal=2.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            RelatedHeading()
            if(failed)Row(Modifier.fillMaxWidth().padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Recommendations unavailable",color=MUTED,fontSize=13.sp,modifier=Modifier.weight(1f))
                TextButton(onClick={retry++},enabled=enabled){Text("Retry")}
            }
        }
        if(enabled&&!failed){
            val pulse=rememberCoverShimmer()
            val columns=LocalReaderSettings.current.columns.coerceIn(1,4)
            Row(Modifier.fillMaxWidth().padding(horizontal=4.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                repeat(columns){LoadingCover(Modifier.weight(1f).aspectRatio(.70f),pulse)}
            }
        }
    }else{
        val hidden=LocalLibraryExtras.current.hiddenIds
        val visible=remember(rows,id,blocked,languageNames,hidden){eligibleRelated(rows,id,blocked,hidden).map{g->
            g.copy(language=g.tagIds.mapNotNull{languageNames[it]}.joinToString(", "))
        }}
        RelatedGalleryRows(visible,favorites,positions,onOpen,onFavorite)
    }
}
