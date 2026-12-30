package no.mangareader.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

internal data class CounterEntry(val id:String,val title:String,val thumbnailPath:String,val pages:Int,
    val tags:Set<Long>,val names:Set<String>,val count:Int,val palette:Int){
    val live:Boolean get()=offlineId(id)!=null
    fun gallery(cdn:ApiCdn?=null)=Gallery(id,title,"",names.toList(),pages,0,0,0,0,0,palette,
        thumbnailUrl=if(live)cdn?.url(thumbnailPath,true) else null,thumbnailPath=thumbnailPath,live=live,tagIds=tags)
}
internal fun rankCounters(rows:List<CounterEntry>):List<CounterEntry> =
    rows.filter{it.count>0}.sortedWith(compareByDescending<CounterEntry>{it.count}.thenBy{it.id})
internal fun counterTotal(rows:List<CounterEntry>)=rows.sumOf{it.count.toLong()}

/** Separate private preferences: never read by Backup, account sync, or recommendations.
 * Stores only the minimal metadata needed for the user's own local list. */
internal class PrivateCounter(context:Context){
    private val prefs=context.applicationContext.getSharedPreferences("reader_private_counter",Context.MODE_PRIVATE)
    var rows by mutableStateOf(read())
        private set
    private fun validId(id:String)=offlineId(id)!=null||id.matches(Regex("[A-Za-z0-9_-]{1,40}"))
    private fun read():List<CounterEntry> = runCatching{
        val raw=prefs.getString("rows","[]").orEmpty()
        require(raw.length<=8*1024*1024)
        val list=JSONArray(raw)
        require(list.length()<=5000)
        (0 until list.length()).mapNotNull{index->
            runCatching{
                val o=list.getJSONObject(index)
                val id=o.getString("id");require(validId(id))
                val title=o.getString("title");require(title.isNotBlank()&&title.length<=2048&&title.none{it.isISOControl()})
                val count=o.getInt("count");require(count in 1..1_000_000)
                val ids=o.optJSONArray("tags")?:JSONArray()
                val names=o.optJSONArray("names")?:JSONArray()
                CounterEntry(id,title,o.optString("thumbnail").take(4096),o.optInt("pages").coerceIn(1,10000),
                    (0 until minOf(ids.length(),2048)).mapNotNull{ids.optLong(it,-1).takeIf{n->n>0}}.toSet(),
                    (0 until minOf(names.length(),2048)).map{names.optString(it).take(256)}.filter{it.isNotBlank()}.toSet(),
                    count,o.optInt("palette").coerceIn(0,5))
            }.getOrNull()
        }.distinctBy{it.id}
    }.getOrDefault(emptyList())
    private fun write(next:List<CounterEntry>):Boolean{
        val data=JSONArray().apply{next.forEach{e->
            put(JSONObject().put("id",e.id).put("title",e.title).put("thumbnail",e.thumbnailPath).put("pages",e.pages)
                .put("tags",JSONArray(e.tags.toList())).put("names",JSONArray(e.names.toList())).put("count",e.count).put("palette",e.palette))
        }}.toString()
        if(data.length>8*1024*1024)return false
        prefs.edit().putString("rows",data).apply();rows=next
        return true
    }
    fun add(g:Gallery):Boolean{
        if(!validId(g.id)||g.pages !in 1..10000||g.title.isBlank())return false
        val old=rows.firstOrNull{it.id==g.id}
        if((old==null&&rows.size>=5000)||(old?.count?:0)>=1_000_000)return false
        val entry=CounterEntry(g.id,g.title.filterNot{it.isISOControl()}.take(2048).ifBlank{"Untitled"},
            if(g.live)g.thumbnailPath.take(4096)else "",g.pages,g.tagIds.filter{it>0}.take(2048).toSet(),
            g.tags.map{it.filterNot{c->c.isISOControl()}.take(256)}.filter{it.isNotBlank()}.take(2048).toSet(),
            (old?.count?:0)+1,g.palette.coerceIn(0,5))
        return write(listOf(entry)+rows.filterNot{it.id==g.id})
    }
    fun undo(id:String){
        val entry=rows.firstOrNull{it.id==id}?:return
        write(rows.mapNotNull{if(it.id!=id)it else if(entry.count>1)entry.copy(count=entry.count-1)else null})
    }
    fun reset(live:Boolean){write(rows.filter{it.live!=live})}
}
internal val LocalPrivateCounter=staticCompositionLocalOf<PrivateCounter>{error("Counter store missing")}

@Composable internal fun CounterControl(g:Gallery){
    val counter=LocalPrivateCounter.current
    val count=counter.rows.firstOrNull{it.id==g.id}?.count?:0
    var undoVersion by remember(g.id){mutableIntStateOf(0)}
    var undoVisible by remember(g.id){mutableStateOf(false)}
    var note by remember(g.id){mutableStateOf("")}
    LaunchedEffect(undoVersion){if(undoVisible){delay(5000);undoVisible=false}}
    Column(Modifier.fillMaxWidth().padding(top=5.dp)){
        Row(Modifier.fillMaxWidth().clip(VELVET_RADIUS).background(PANEL).border(1.dp,LINE,VELVET_RADIUS).padding(start=10.dp,end=3.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
            Icon(Icons.Outlined.BarChart,null,tint=ACCENT,modifier=Modifier.size(20.dp))
            Text("Fap counter",color=INK,fontSize=13.sp,modifier=Modifier.weight(1f))
            Text(count.toString(),color=ACCENT,fontWeight=FontWeight.SemiBold,fontSize=18.sp)
            Box(Modifier.size(44.dp).clip(VELVET_RADIUS).clickable(role=Role.Button){
                if(counter.add(g)){undoVisible=true;undoVersion++;note=""}else note="Counter storage limit reached."
            },contentAlignment=Alignment.Center){
                Box(Modifier.size(34.dp).clip(VELVET_RADIUS).background(ACTIVE),contentAlignment=Alignment.Center){
                    Icon(Icons.Outlined.Add,"Increase counter",tint=ACCENT)
                }
            }
        }
        if(undoVisible)Row(Modifier.fillMaxWidth().padding(start=8.dp),verticalAlignment=Alignment.CenterVertically){
            Text("Count added",fontSize=11.sp,color=MUTED,modifier=Modifier.weight(1f))
            TextButton(onClick={counter.undo(g.id);undoVisible=false}){Text("Undo",color=ACCENT)}
        }
        if(note.isNotBlank())Text(note,color=MUTED,fontSize=11.sp)
    }
}

@Composable internal fun CounterOverview(live:Boolean,counterGallery:(CounterEntry)->Gallery?,onOpen:((Gallery)->Unit)?,
    all:Boolean,onViewAll:()->Unit){
    val counter=LocalPrivateCounter.current
    val settings=LocalReaderSettings.current
    val rows=rankCounters(counter.rows.filter{it.live==live})
    var confirmReset by remember{mutableStateOf(false)}
    var shown by remember{mutableIntStateOf(40)}
    if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},containerColor=PANEL,
        title={Text("Reset all counters?")},text={Text("Your personal counter and ranking will be permanently cleared. Favorites and history are not changed.")},
        confirmButton={VelvetAction("Reset",{counter.reset(live);confirmReset=false},destructive=true,compact=true)},
        dismissButton={VelvetAction("Cancel",{confirmReset=false},compact=true)})
    if(!all){
        Row(Modifier.fillMaxWidth().clip(VELVET_RADIUS).background(PANEL).border(1.dp,LINE,VELVET_RADIUS).padding(vertical=15.dp),
            verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                Text("Total count",color=MUTED,fontSize=12.sp)
                Text(counterTotal(rows).toString(),color=ACCENT,fontSize=28.sp,fontWeight=FontWeight.Bold)
            }
            Box(Modifier.width(1.dp).height(42.dp).background(LINE))
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                Text("Unique manga",color=MUTED,fontSize=12.sp)
                Text(rows.size.toString(),color=INK,fontSize=28.sp,fontWeight=FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("Most fapped",fontWeight=FontWeight.SemiBold,fontSize=15.sp,modifier=Modifier.weight(1f))
            if(rows.isNotEmpty())TextButton(onClick=onViewAll){Text("View all");Icon(Icons.Outlined.ChevronRight,null,modifier=Modifier.size(15.dp))}
        }
    }
    if(rows.isEmpty())Text("No counter entries yet.",color=MUTED,fontSize=12.sp,modifier=Modifier.padding(vertical=8.dp))
    (if(all)rows.take(shown) else rows.take(4)).forEachIndexed{index,entry->
        val gallery=counterGallery(entry)
        Row(Modifier.fillMaxWidth().heightIn(min=58.dp).clip(VELVET_RADIUS)
            .then(if(gallery!=null&&onOpen!=null)Modifier.clickable(role=Role.Button){onOpen(gallery)}else Modifier).padding(4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Text((index+1).toString(),color=if(index==0)ACCENT else MUTED,fontSize=12.sp,modifier=Modifier.width(21.dp))
            if(gallery!=null)Cover(gallery,Modifier.size(40.dp,56.dp).clip(RoundedCornerShape(3.dp)),showTitle=false)
            else Box(Modifier.size(40.dp,56.dp).clip(VELVET_RADIUS).background(PANEL))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text(gallery?.title?:"Hidden by blocked tags",color=if(gallery==null)MUTED else INK,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(LINE)){
                    Box(Modifier.fillMaxWidth(entry.count.toFloat()/(rows.firstOrNull()?.count?:1)).fillMaxHeight().background(ACCENT))
                }
            }
            Text(entry.count.toString(),color=ACCENT,fontSize=18.sp,fontWeight=FontWeight.Medium)
        }
    }
    if(all&&shown<rows.size)VelvetAction("View more",{shown+=40},Modifier.fillMaxWidth())
    if(!all){
        HorizontalDivider(color=LINE)
        VelvetSwitch("Show counter on manga",settings.showCounter){settings.showCounter=it;settings.save()}
        VelvetAction("Reset counters",{confirmReset=true},Modifier.fillMaxWidth(),Icons.Outlined.DeleteOutline,destructive=true,enabled=rows.isNotEmpty())
        Text("Stored privately on this device. Not synced or included in backups.",color=MUTED,fontSize=11.sp)
    }
}
