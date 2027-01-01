package no.mangareader.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable internal fun <T> TrendingTagsScreen(feed:Feed,onFeed:(Feed)->Unit,result:TrendingResult<T>?,busy:Boolean,error:String,onRetry:()->Unit,
    name:(T)->String,key:(T)->String,onOpen:(T)->Unit){
    Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth().padding(horizontal=8.dp)){
            trendingFeeds.forEach{option->
                val selected=feed==option
                Box(Modifier.weight(1f).heightIn(min=44.dp).selectable(selected,role=Role.Tab,onClick={onFeed(option)}),contentAlignment=Alignment.Center){
                    Text(option.tabLabel,color=if(selected)ACCENT else MUTED,fontSize=13.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal,
                        modifier=Modifier.padding(vertical=8.dp))
                    if(selected)Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.7f).height(2.dp).background(ACCENT))
                }
            }
        }
        HorizontalDivider(color=LINE)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(horizontal=10.dp,vertical=8.dp)){
            item{
                Text("Tag frequency in the selected period compared with All time, based on sampled popular titles. pp = percentage points.",color=MUTED,fontSize=12.sp,modifier=Modifier.padding(vertical=6.dp))
            }
            if(error.isNotBlank())item{
                Text(error,color=MUTED,modifier=Modifier.padding(vertical=10.dp))
                VelvetAction("Retry",onRetry,Modifier.fillMaxWidth())
            }
            if(showInitialSkeleton(busy,result!=null,error.isNotBlank()))item(key="trending-loading"){TagLoadingRows(trending=true)}
            if(result!=null){
                if(result.rows.isEmpty())item{Text("No rising tags in this sample.",color=MUTED,modifier=Modifier.padding(vertical=14.dp))}
                else items(result.rows,key={key(it.tag)}){row->
                    Row(Modifier.fillMaxWidth().heightIn(min=62.dp).clickable(role=Role.Button){onOpen(row.tag)}.padding(horizontal=5.dp,vertical=8.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Icon(Icons.Outlined.TrendingUp,null,tint=ACCENT,modifier=Modifier.size(21.dp))
                        Column(Modifier.weight(1f)){
                            Text(name(row.tag),color=INK,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                            Text("${row.current} of ${row.sample} sampled titles",color=MUTED,fontSize=11.sp)
                        }
                        val delta=(row.increase*100).roundToInt()
                        Text(if(delta==0)"<1 pp" else "+$delta pp",color=ACCENT,fontSize=12.sp)
                        Icon(Icons.Outlined.ChevronRight,null,tint=MUTED,modifier=Modifier.size(19.dp))
                    }
                    HorizontalDivider(color=LINE)
                }
            }
        }
    }
}
