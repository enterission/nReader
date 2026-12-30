package no.mangareader.app

import androidx.compose.foundation.layout.*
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
    if(confirm)AlertDialog(onDismissRequest={confirm=false},containerColor=PANEL,title={Text("Clear incomplete downloads?")},
        text={Text("Interrupted downloads will no longer resume from their saved pages. Completed downloads and user data are kept.")},
        confirmButton={TextButton(onClick={confirm=false;cleanPartial()}){Text("Clear incomplete")}},dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
    StorageUsageRow("Downloaded manga",usage?.completeBytes)
    if(onManageDownloads!=null)VelvetAction("Manage downloads",onManageDownloads,Modifier.fillMaxWidth(),Icons.Outlined.Download,trailing=Icons.Outlined.ChevronRight,leadingAlign=true,enabled=!working)
    HorizontalDivider(color=LINE)
    StorageUsageRow("Image cache",cacheBytes)
    Text("Temporary images only. Clearing the cache does not delete downloads or reading data.",fontSize=11.sp,color=MUTED)
    VelvetAction("Clear image cache",{cleanCache()},Modifier.fillMaxWidth(),Icons.Outlined.DeleteOutline,enabled=!working&&cacheBytes!=null)
    HorizontalDivider(color=LINE)
    StorageUsageRow("Incomplete downloads",usage?.incompleteBytes)
    if(transfer.progress!=null)Text("Download in progress",color=ACCENT,fontSize=12.sp)
    VelvetAction("Clear incomplete downloads",{confirm=true},Modifier.fillMaxWidth(),Icons.Outlined.DeleteOutline,enabled=!working&&transfer.progress==null&&(usage?.incompleteCount?:0)>0)
    if(working)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(note.isNotBlank())Text(note,color=MUTED,fontSize=12.sp)
}

@Composable private fun StorageUsageRow(label:String,bytes:Long?){
    Row(Modifier.fillMaxWidth().heightIn(min=42.dp),verticalAlignment=Alignment.CenterVertically){
        Text(label,modifier=Modifier.weight(1f),color=INK,fontSize=14.sp)
        Text(bytes?.let(::storageLabel)?:"…",color=ACCENT,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
    }
}
