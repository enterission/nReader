package no.mangareader.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun SearchFilterButton(filters:CatalogFilters,multiLanguage:Boolean=true,tagCount:Int=0,onBuildTags:(()->Unit)?=null,onRandom:(()->Unit)?=null,randomEnabled:Boolean=true,onFilters:(CatalogFilters)->Unit){
    var show by remember{mutableStateOf(false)}
    Box{
        Surface(shape=RoundedCornerShape(5.dp),color=PANEL,modifier=Modifier.size(44.dp).border(1.dp,if(filters.count+tagCount>0)ACCENT else LINE,RoundedCornerShape(5.dp))){
            IconButton(onClick={show=true}){Icon(Icons.Outlined.FilterList,"Filters (${filters.count+tagCount} active)",tint=if(filters.count+tagCount>0)ACCENT else INK,modifier=Modifier.size(21.dp))}
        }
        if(filters.count+tagCount>0)Text((filters.count+tagCount).toString(),color=ACCENT,fontSize=10.sp,modifier=Modifier.align(Alignment.TopEnd).padding(3.dp))
    }
    if(show)FilterDialog(filters,multiLanguage,{show=false},tagCount,onBuildTags?.let{action->{show=false;action()}},onRandom?.let{action->{show=false;action()}},randomEnabled){onFilters(it);show=false}
}
@Composable internal fun SearchRankingTabs(sort:Feed,onSort:(Feed)->Unit)=EditorialFeeds(sort,onSort)
@Composable internal fun FavoriteSortBar(mode:FavoriteSort,count:Int,onChange:(FavoriteSort)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Text("$count favorites",color=MUTED,fontSize=12.sp,modifier=Modifier.weight(1f))
        VelvetSelect(mode,FavoriteSort.entries.toList(),{it.label},onChange,modifier=Modifier.widthIn(max=205.dp))
    }
}

@Composable private fun FilterDialog(current:CatalogFilters,multiLanguage:Boolean,dismiss:()->Unit,tagCount:Int,onBuildTags:(()->Unit)?,onRandom:(()->Unit)?,randomEnabled:Boolean,apply:(CatalogFilters)->Unit){
    var languages by remember{mutableStateOf(current.languages)}
    var min by remember{mutableStateOf(current.min.toString())}
    var max by remember{mutableStateOf(current.max.toString())}
    var hide by remember{mutableStateOf(current.hideCompleted)}
    val a=min.toIntOrNull();val b=max.toIntOrNull()
    val valid=a!=null&&b!=null&&a in 0..1000&&b in a..1000
    Dialog(onDismissRequest=dismiss,properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(Modifier.padding(horizontal=10.dp).widthIn(max=370.dp).fillMaxWidth(),shape=RoundedCornerShape(10.dp),color=BG,border=androidx.compose.foundation.BorderStroke(1.dp,VELVET_BORDER)){
            Column(Modifier.padding(13.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){Text("Filters",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));IconButton(onClick=dismiss){Icon(Icons.Outlined.Close,"Close filters")}}
                if(onBuildTags!=null)VelvetAction(if(tagCount>0)"Build your search ($tagCount tags)" else "Build your search",onBuildTags,Modifier.fillMaxWidth(),Icons.Outlined.PlaylistAdd,Icons.Outlined.ChevronRight,accent=true)
                Text("Language",color=INK,fontSize=13.sp)
                CompactChoices(languageOptions.map{(id,label)->listOfNotNull(languageFlag(id),label).joinToString(" ")},languageOptions.map{(v,_)->if(v=="all")languages.isEmpty() else v in languages},multiple=multiLanguage){i->
                    languages=toggleLanguage(languages,languageOptions[i].first,multiLanguage)
                }
                if(!multiLanguage)Text("Select one language",color=MUTED,fontSize=11.sp)
                Text("Page count",color=INK,fontSize=13.sp)
                CompactChoices(pagePresets.map{it.third},pagePresets.map{(lo,hi,_)->a==lo&&b==hi}){i->
                    val (lo,hi,_)=pagePresets[i];min=lo.toString();max=hi.toString()
                }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                    Text("Custom",color=MUTED,fontSize=12.sp)
                    CompactNumber(min,{min=it},"Minimum pages",valid)
                    Text("–",color=MUTED)
                    CompactNumber(max,{max=it},"Maximum pages",valid)
                    Text("pages",color=MUTED,fontSize=12.sp)
                }
                if(!valid)Text("Enter a valid range from 0 to 1000.",color=ACCENT,fontSize=12.sp)
                HorizontalDivider(color=LINE)
                VelvetSwitch("Hide completed",hide){hide=it}
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    VelvetAction("Reset",{languages=emptySet();min="0";max="1000";hide=false},Modifier.weight(1f))
                    VelvetAction("Apply filters",{if(valid)apply(CatalogFilters(languages,a!!,b!!,hide))},Modifier.weight(2f),primary=true,enabled=valid)
                }
                if(onRandom!=null)VelvetAction("Random manga",onRandom,Modifier.fillMaxWidth(),Icons.Outlined.Casino,enabled=randomEnabled)
            }
        }
    }
}
@Composable private fun CompactChoices(labels:List<String>,selected:List<Boolean>,multiple:Boolean=false,onClick:(Int)->Unit){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val count=2
        Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
            labels.indices.chunked(count).forEach{row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    row.forEach{i->
                        val shape=VELVET_RADIUS
                        Box(Modifier.weight(1f).heightIn(min=44.dp).clip(shape)
                            .background(if(selected[i])ACTIVE else PANEL).border(1.dp,if(selected[i])ACCENT else LINE,shape)
                            .selectable(selected[i],onClick={onClick(i)},role=if(multiple)Role.Checkbox else Role.RadioButton).padding(horizontal=2.dp,vertical=5.dp),
                            contentAlignment=Alignment.Center){
                            Text(labels[i],color=if(selected[i])ACCENT else INK,fontSize=13.sp,maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
@Composable private fun CompactNumber(value:String,onChange:(String)->Unit,description:String,valid:Boolean){
    val shape=RoundedCornerShape(5.dp)
    BasicTextField(value=value,onValueChange={if(it.length<=4&&it.all(Char::isDigit))onChange(it)},
        singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
        textStyle=MaterialTheme.typography.bodyMedium.copy(color=INK,textAlign=TextAlign.Center),
        cursorBrush=SolidColor(ACCENT),
        modifier=Modifier.width(60.dp).height(44.dp).semantics{contentDescription=description},
        decorationBox={inner->Box(Modifier.fillMaxSize().clip(shape).background(BG).border(1.dp,if(valid)LINE else ACCENT,shape).padding(horizontal=4.dp),contentAlignment=Alignment.Center){inner()}})
}
