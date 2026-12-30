package no.mangareader.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.imageLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Private storage totals only. No gallery metadata, paths or credential data exposed here. */
@Composable internal fun StorageCachePanel(onManageDownloads:(()->Unit)?){
    val context=LocalContext.current
    val offline=remember(context){OfflineDownloads(context.applicationContext)}
    val covers=LocalCoverPreviews.current
    val scope=rememberCoroutineScope()
    val transfer by OfflineTransfer.state.collectAsState()
    var usage by remember{mutableStateOf<OfflineUsage?>(null)}
    var cacheBytes by remember{mutableStateOf<Long?>(null)}
    var revision by remember{mutableIntStateOf(0)}
    var working by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("")}
    LaunchedEffect(revision,transfer.completion,transfer.progress!=null){
        try{
            usage=offline.storageUsage()
            cacheBytes=withContext(Dispatchers.IO){context.imageLoader.diskCache?.size?:0L}
        }catch(e:CancellationException){throw e}catch(_:Exception){note="Could not read private storage usage."}
    }
    fun cleanCache(){
        if(working)return
        working=true;note=""
        scope.launch{
            try{
                covers.clear();context.imageLoader.memoryCache?.clear()
                withContext(Dispatchers.IO){context.imageLoader.diskCache?.clear()}
                note="Image cache cleared. Downloads kept."
            }catch(e:CancellationException){throw e}catch(_:Exception){note="Could not clear image cache."}
            finally{working=false;revision++}
        }
    }
    fun cleanPartial(){
        if(working||transfer.progress!=null)return
        working=true;note=""
        scope.launch{
            try{note=if(offline.clearIncomplete())"Incomplete downloads cleared." else "Download active or cleanup incomplete. Try again later."}
            catch(e:CancellationException){throw e}catch(_:Exception){note="Could not clear incomplete downloads."}
            finally{working=false;revision++}
        }
    }
    if(confirm)VelvetConfirmation(onDismissRequest={confirm=false},destructive=true,title={Text("Clear incomplete downloads?")},
        text={Text("Interrupted downloads will no longer resume from their saved pages. Completed downloads and user data are kept.")},
        confirmButton={ConfirmAction("Clear incomplete",{confirm=false;cleanPartial()},destructive=true)},dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
    val downloadColor=ACCENT
    val cacheColor=Color(0xFF9876AE)
    val partialColor=Color(0xFFA195A7)
    val total=if(usage!=null&&cacheBytes!=null)usage!!.completeBytes+cacheBytes!!+usage!!.incompleteBytes else null
    Text("nReader storage",color=MUTED,fontSize=12.sp)
    Text(total?.let(::storageLabel)?:"…",color=ACCENT,fontSize=30.sp,fontWeight=FontWeight.Bold)
    Row(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(LINE),horizontalArrangement=Arrangement.spacedBy(1.dp)){
        if(total!=null&&total>0L){
            listOf((usage?.completeBytes?:0L) to downloadColor,(cacheBytes?:0L) to cacheColor,(usage?.incompleteBytes?:0L) to partialColor).forEach{(bytes,color)->
                if(bytes>0L)Box(Modifier.weight((bytes.toDouble()/total).toFloat().coerceAtLeast(.000001f)).fillMaxHeight().background(color))
            }
        }
    }
    StorageUsageRow("Downloads",usage?.completeBytes,Icons.Outlined.Download,downloadColor,null,onManageDownloads,enabled=!working&&onManageDownloads!=null)
    HorizontalDivider(color=LINE)
    StorageUsageRow("Image cache",cacheBytes,Icons.Outlined.Storage,cacheColor,"Clear",{cleanCache()},enabled=!working&&cacheBytes!=null)
    HorizontalDivider(color=LINE)
    StorageUsageRow("Incomplete downloads",usage?.incompleteBytes,Icons.Outlined.FolderOpen,partialColor,"Clear",{confirm=true},enabled=!working&&transfer.progress==null&&(usage?.incompleteCount?:0)>0)
    HorizontalDivider(color=LINE)
    Text("Temporary images only. Clearing the image cache does not delete downloads or reading data.",fontSize=11.sp,color=MUTED)
    if(transfer.progress!=null)Text("Download in progress",color=ACCENT,fontSize=12.sp)
    if(working)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(note.isNotBlank())Text(note,color=MUTED,fontSize=12.sp)
}

@Composable private fun StorageUsageRow(label:String,bytes:Long?,icon:ImageVector,tint:Color,action:String?,onAction:(()->Unit)?,enabled:Boolean){
    val clickable=action==null&&onAction!=null
    Row(Modifier.fillMaxWidth().heightIn(min=58.dp).clip(VELVET_RADIUS)
        .then(if(clickable)Modifier.clickable(enabled=enabled,role=Role.Button){onAction?.invoke()}else Modifier).padding(horizontal=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)){
        Icon(icon,null,tint=tint,modifier=Modifier.size(22.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Text(label,color=INK,fontSize=14.sp,fontWeight=FontWeight.Medium)
            Text(bytes?.let(::storageLabel)?:"…",color=MUTED,fontSize=12.sp)
        }
        if(action!=null&&onAction!=null)TextButton(onClick=onAction,enabled=enabled){Text(action)}
        else if(clickable)Icon(Icons.Outlined.ChevronRight,"Manage downloads",tint=if(enabled)ACCENT else MUTED)
    }
}
