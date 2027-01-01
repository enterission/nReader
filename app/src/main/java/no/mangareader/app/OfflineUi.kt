package no.mangareader.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

internal fun storageLabel(bytes:Long):String=when{
    bytes>=1024L*1024*1024->String.format(Locale.getDefault(),"%.1f GB",bytes/(1024.0*1024*1024))
    bytes>=1024L*1024->String.format(Locale.getDefault(),"%.1f MB",bytes/(1024.0*1024))
    bytes>0->"${(bytes+1023)/1024} KB"
    else->"0 MB"
}

@Composable internal fun DetailAction(label:String,icon:ImageVector,enabled:Boolean,tint:Color,onClick:()->Unit){
    Column(Modifier.widthIn(min=58.dp).heightIn(min=48.dp).clip(VELVET_RADIUS)
        .clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=3.dp,vertical=3.dp),
        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
        Icon(icon,label,tint=if(enabled)tint else MUTED,modifier=Modifier.size(23.dp))
        Text(label,color=MUTED,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@Composable internal fun DownloadControl(done:Boolean,active:Boolean,enabled:Boolean,onClick:()->Unit){
    DetailAction(when{active->"Cancel";done->"Downloaded";else->"Download"},
        when{active->Icons.Outlined.Close;done->Icons.Outlined.CheckCircle;else->Icons.Outlined.Download},
        enabled,if(done)VELVET_GREEN else ACCENT,onClick)
}

@Composable internal fun DownloadStatus(progress:OfflineProgress?,note:String,onCancel:()->Unit,showCancel:Boolean=false){
    if(progress!=null)Column(Modifier.fillMaxWidth().padding(top=5.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("Downloading · ${progress.completed} / ${progress.total}",color=MUTED,fontSize=12.sp,modifier=Modifier.weight(1f))
            if(showCancel)TextButton(onClick=onCancel){Text("Cancel",fontSize=12.sp)}
        }
        LinearProgressIndicator(progress={progress.completed.toFloat()/progress.total.coerceAtLeast(1)},modifier=Modifier.fillMaxWidth().height(3.dp),color=ACCENT,trackColor=LINE)
    }
    if(note.isNotBlank())Text(note,color=MUTED,fontSize=12.sp,modifier=Modifier.padding(top=5.dp,bottom=3.dp))
}

@Composable internal fun TransferDownloadStatus(id:String?,note:String,onCancel:()->Unit,showCancel:Boolean=false){
    val transfer by OfflineTransfer.state.collectAsState()
    DownloadStatus(transfer.progress?.takeIf{id==null||it.id==id},note,onCancel,showCancel)
}

@Composable internal fun LibrarySections(section:LibrarySection,showDownloads:Boolean=true,onSelect:(LibrarySection)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=4.dp)){
        LibrarySection.entries.filter{showDownloads||it!=LibrarySection.DOWNLOADS}.forEach{entry->
            val selected=entry==section
            Box(Modifier.weight(1f).heightIn(min=44.dp).selectable(selected=selected,role=Role.Tab,onClick={onSelect(entry)}),
                contentAlignment=Alignment.Center){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Text(entry.label,color=if(selected)ACCENT else MUTED,fontSize=12.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal,maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                }
                if(selected)Box(Modifier.align(Alignment.BottomCenter).padding(bottom=5.dp).fillMaxWidth(.66f).height(2.dp).clip(RoundedCornerShape(1.dp)).background(ACCENT))
            }
        }
    }
}

@Composable internal fun OfflineStorageTotal(entries:List<OfflineEntry>){
    Row(Modifier.fillMaxWidth().padding(horizontal=9.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
        Text("${entries.size} downloaded",color=MUTED,fontSize=12.sp,modifier=Modifier.weight(1f))
        Text(remember(entries){storageLabel(entries.sumOf{it.bytes})},color=INK,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable internal fun OfflineHiddenDownloads(hidden:List<OfflineEntry>,onRemove:(OfflineEntry)->Unit){
    // Hidden entries can still be removed without displaying their title or cover.
    if(hidden.isNotEmpty())Column(Modifier.fillMaxWidth().padding(horizontal=6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
        hidden.forEach{entry->
            Row(Modifier.fillMaxWidth().clip(VELVET_RADIUS).background(PANEL).padding(start=9.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Hidden hentai · ${storageLabel(entry.bytes)}",modifier=Modifier.weight(1f),color=MUTED,fontSize=12.sp)
                IconButton(onClick={onRemove(entry)}){Icon(Icons.Outlined.Delete,"Delete hidden download",tint=MUTED)}
            }
        }
    }
}
