package no.mangareader.app

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.sync.withLock
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    var storageReadable by mutableStateOf(false)
        private set
    var ready by mutableStateOf(false)
        private set
    var rows by mutableStateOf<List<CounterEntry>>(emptyList())
        private set
    private val loadMutex=kotlinx.coroutines.sync.Mutex()
    suspend fun load()=loadMutex.withLock{
        if(ready)return@withLock
        val result=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){runCatching{read()}}
        storageReadable=result.isSuccess
        rows=result.getOrDefault(emptyList())
        ready=true
    }
    private fun validId(id:String)=offlineId(id)!=null||id.matches(Regex("[A-Za-z0-9_-]{1,40}"))
    private fun read():List<CounterEntry> {
        val raw=prefs.getString("rows","[]").orEmpty()
        require(raw.length<=8*1024*1024)
        val list=JSONArray(raw)
        require(list.length()<=5000)
        return (0 until list.length()).map{index->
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
        }.distinctBy{it.id}
    }
    private fun write(next:List<CounterEntry>):Boolean{
        if(!storageReadable)return false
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
    fun reset(live:Boolean){write(rows.filter{it.live!=live})}
}
internal val LocalPrivateCounter=staticCompositionLocalOf<PrivateCounter>{error("Counter store missing")}

@Composable internal fun CounterControl(g:Gallery){
    val counter=LocalPrivateCounter.current
    LaunchedEffect(counter){counter.load()}
    if(!counter.ready){Text("Loading counter…",color=MUTED,fontSize=12.sp);return}
    if(!counter.storageReadable){Text("Counter data could not be read. Existing data was kept.",color=MUTED,fontSize=12.sp);return}
    val count=counter.rows.firstOrNull{it.id==g.id}?.count?:0
    var note by remember(g.id){mutableStateOf("")}
    var press by remember(g.id){mutableIntStateOf(0)}
    val progress=remember(g.id){Animatable(1f)}
    val context=LocalContext.current
    val mediaActive=LocalMediaActive.current
    LaunchedEffect(press,mediaActive){
        val animate=mediaActive&&runCatching{android.provider.Settings.Global.getFloat(context.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f}.getOrDefault(true)
        if(press>0&&animate){progress.snapTo(0f);progress.animateTo(1f,tween(320,easing=LinearEasing))}
        else {progress.snapTo(1f);if(!mediaActive)press=0}
    }
    Column(Modifier.fillMaxWidth()){
        Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically){
            Text("Fap counter",color=INK,fontSize=16.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            Text(count.toString(),color=INK,fontWeight=FontWeight.SemiBold,fontSize=18.sp)
            Spacer(Modifier.width(8.dp))
            IconButton(onClick={if(counter.add(g)){note="";press++}else note="Counter storage limit reached."},modifier=Modifier.size(64.dp,44.dp)){
                Box(Modifier.size(56.dp,41.dp),contentAlignment=Alignment.Center){
                    Box(Modifier.size(44.dp,30.dp).background(Color(0xFF2C2231),VELVET_RADIUS))
                    Icon(ImageVector.vectorResource(R.drawable.ic_counter_spray),"Increase counter",tint=Color.Unspecified,
                        modifier=Modifier.matchParentSize().offset(x=6.dp).graphicsLayer{
                            val scale=1f+.2f*kotlin.math.sin(Math.PI*progress.value).toFloat()
                            scaleX=scale;scaleY=scale;transformOrigin=TransformOrigin(40f/105f,38f/77f)
                        })
                    Canvas(Modifier.matchParentSize().offset(x=6.dp)){
                        val t=progress.value
                        if(t<1f){
                            val x=size.width/105f;val y=size.height/77f
                            fun dot(cx:Float,cy:Float,r:Float){drawCircle(Color.White.copy(alpha=1f-t),r*minOf(x,y),Offset(cx*x,(cy+6f)*y))}
                            dot(83f+10f*t,5f-5f*t,3.2f)
                            dot(81f+17f*t,23f+3f*t,2.1f)
                            dot(77f+7f*t,47f+13f*t,2.7f)
                        }
                    }
                }
            }
        }
        if(note.isNotBlank())Text(note,color=MUTED,fontSize=11.sp)
    }
}

@Composable internal fun CounterOverview(live:Boolean,counterGallery:(CounterEntry)->Gallery?,onOpen:((Gallery)->Unit)?,
    all:Boolean,onViewAll:()->Unit){
    val counter=LocalPrivateCounter.current
    val settings=LocalReaderSettings.current
    LaunchedEffect(counter){counter.load()}
    if(!counter.ready){Text("Loading counter…",color=MUTED,fontSize=12.sp);return}
    if(!counter.storageReadable){Text("Counter data could not be read. Existing data was kept.",color=MUTED);return}
    val rows=remember(counter.rows,live){rankCounters(counter.rows.filter{it.live==live})}
    var confirmReset by remember{mutableStateOf(false)}
    var shown by remember{mutableIntStateOf(40)}
    if(confirmReset) VelvetConfirmation(onDismissRequest={confirmReset=false},destructive=true,
        title={Text("Reset all counters?")},text={Text("Your personal counter and ranking will be permanently cleared. Favorites and history are not changed.")},
        confirmButton={ConfirmAction("Reset",{counter.reset(live);confirmReset=false},destructive=true)},
        dismissButton={TextButton(onClick={confirmReset=false}){Text("Cancel")}})
    if(!all){
        Column(Modifier.fillMaxWidth().padding(top=10.dp,bottom=4.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Icon(ImageVector.vectorResource(R.drawable.ic_counter_stats),null,tint=ACCENT,modifier=Modifier.size(50.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),
            verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                Text("Total count",color=MUTED,fontSize=12.sp)
                Text(counterTotal(rows).toString(),color=ACCENT,fontSize=28.sp,fontWeight=FontWeight.Bold)
            }
            Box(Modifier.width(1.dp).height(42.dp).background(LINE))
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                Text("Unique titles",color=MUTED,fontSize=12.sp)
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
        val gallery=if(LocalLibraryExtras.current.isHidden(entry.id))null else counterGallery(entry)
        Row(Modifier.fillMaxWidth().heightIn(min=58.dp).clip(VELVET_RADIUS)
            .then(if(gallery!=null&&onOpen!=null)Modifier.clickable(role=Role.Button){onOpen(gallery)}else Modifier).padding(4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Text((index+1).toString(),color=if(index==0)ACCENT else MUTED,fontSize=12.sp,modifier=Modifier.width(21.dp))
            if(gallery!=null)Cover(gallery,Modifier.size(40.dp,56.dp).clip(RoundedCornerShape(3.dp)),showTitle=false)
            else Box(Modifier.size(40.dp,56.dp).clip(VELVET_RADIUS).background(PANEL))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text(gallery?.title?:"Hidden hentai",color=if(gallery==null)MUTED else INK,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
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
        VelvetSwitch("Show counter on hentai",settings.showCounter){settings.showCounter=it;settings.save()}
        SettingsAction("Reset counters",{confirmReset=true},Modifier.fillMaxWidth(),Icons.Outlined.DeleteOutline,destructive=true,enabled=rows.isNotEmpty())
        Text("Stored privately on this device. Not synced or included in backups.",color=MUTED,fontSize=11.sp)
    }
}
