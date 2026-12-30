package no.mangareader.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable internal fun DownloadControl(done:Boolean,active:Boolean,enabled:Boolean,onClick:()->Unit){
    // A compact but full-sized touch target between Read and Favorite.
    Box(Modifier.size(48.dp).clip(VELVET_RADIUS).background(PANEL)
        .border(1.dp,VELVET_BORDER,VELVET_RADIUS).clickable(enabled=enabled,role=Role.Button,onClick=onClick),
        contentAlignment=Alignment.Center){
        Icon(when{active->Icons.Outlined.Close;done->Icons.Outlined.CheckCircle;else->Icons.Outlined.Download},
            when{active->"Cancel download";done->"Downloaded · manage";else->"Download for offline reading"},
            tint=when{!enabled->MUTED;done->VELVET_GREEN;else->ACCENT})
    }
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

@Composable internal fun LibrarySections(downloads:Boolean,count:Int,onSelect:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=6.dp)){
        listOf(false,true).forEach{entry->
            val selected=entry==downloads
            Box(Modifier.weight(1f).heightIn(min=44.dp).selectable(selected=selected,role=Role.Tab,onClick={onSelect(entry)}),
                contentAlignment=Alignment.Center){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Icon(if(entry)Icons.Outlined.Download else Icons.Outlined.FavoriteBorder,null,tint=if(selected)ACCENT else MUTED,modifier=Modifier.size(17.dp))
                    Text(if(entry)"Downloads" else "Favorites",color=if(selected)ACCENT else MUTED,fontSize=13.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal)
                }
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if(selected)2.dp else 1.dp).background(if(selected)ACCENT else LINE))
            }
        }
    }
}

@Composable internal fun OfflineStorageTotal(entries:List<OfflineEntry>){
    Row(Modifier.fillMaxWidth().padding(horizontal=9.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
        Text("${entries.size} downloaded",color=MUTED,fontSize=12.sp,modifier=Modifier.weight(1f))
        Text(storageLabel(entries.sumOf{it.bytes}),color=INK,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable internal fun OfflineHiddenDownloads(hidden:List<OfflineEntry>,onRemove:(OfflineEntry)->Unit){
    // Hidden entries can still be removed without displaying their title or cover.
    if(hidden.isNotEmpty())Column(Modifier.fillMaxWidth().padding(horizontal=6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
        hidden.forEach{entry->
            Row(Modifier.fillMaxWidth().clip(VELVET_RADIUS).background(PANEL).padding(start=9.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Hidden by blocked tags · ${storageLabel(entry.bytes)}",modifier=Modifier.weight(1f),color=MUTED,fontSize=12.sp)
                IconButton(onClick={onRemove(entry)}){Icon(Icons.Outlined.Delete,"Delete hidden download",tint=MUTED)}
            }
        }
    }
}
