package no.mangareader.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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

@Composable internal fun SearchFilterButton(filters:CatalogFilters,multiLanguage:Boolean=true,tagCount:Int=0,onBuildTags:((CatalogFilters,Boolean)->Unit)?=null,onRandom:((CatalogFilters,Boolean)->Unit)?=null,randomEnabled:Boolean=true,onFilters:(CatalogFilters,Boolean)->Unit){
    var show by remember{mutableStateOf(false)}
    val locked=LocalAppLocked.current
    LaunchedEffect(locked){if(locked)show=false}
    Box(Modifier.size(44.dp)){
        val shape=RoundedCornerShape(8.dp)
        Box(Modifier.align(Alignment.Center).size(44.dp,36.dp).clip(shape).background(HEADER_ACTION_BG)
            .border(1.dp,if(filters.count+tagCount>0)ACCENT else LINE,shape))
        IconButton(onClick={show=true},modifier=Modifier.matchParentSize()){
            Icon(Icons.Outlined.FilterList,"Filters (${filters.count+tagCount} active)",tint=if(filters.count+tagCount>0)ACCENT else HEADER_ACTION_INK,modifier=Modifier.size(21.dp))
        }
        if(filters.count+tagCount>0)Text((filters.count+tagCount).toString(),color=ACCENT,fontSize=10.sp,modifier=Modifier.align(Alignment.TopEnd).padding(top=5.dp,end=3.dp))
    }
    if(show&&!locked)FilterDialog(filters,multiLanguage,{show=false},tagCount,onBuildTags?.let{action->{draft:CatalogFilters,reset:Boolean->show=false;action(draft,reset)}},onRandom?.let{action->{draft:CatalogFilters,reset:Boolean->show=false;action(draft,reset)}},randomEnabled){draft,reset->onFilters(draft,reset);show=false}
}

/** Same language state as the full filter sheet; single choice matches the live API semantics. */
@Composable internal fun SearchLanguageBar(selected:Set<String>,onSelect:(Set<String>)->Unit){
    HomeLanguageBar(selected,onLanguage=onSelect)
}

@Composable private fun FlatLanguageChoices(selected:Set<String>,multiple:Boolean,toggleActive:Boolean=true,segmented:Boolean=false,onSelect:(Set<String>)->Unit){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val short=segmented||maxWidth<330.dp || LocalDensity.current.fontScale>1.15f
        val wrap=maxWidth<275.dp || LocalDensity.current.fontScale>1.45f
        Column{
            languageOptions.chunked(if(wrap)2 else 4).forEach{row->
                Row(Modifier.fillMaxWidth().then(if(segmented)Modifier.clip(VELVET_RADIUS).background(Color(0xFF1B161F)).padding(3.dp)else Modifier),horizontalArrangement=Arrangement.spacedBy(2.dp)){
                    row.forEach{(id,name)->
                        val active=if(id=="all")selected.isEmpty() else id in selected
                        val label=if(short)when(id){"english"->"EN";"japanese"->"JP";"chinese"->"CN";else->name}else name
                        Box(Modifier.weight(if(id=="all"&&!wrap&&!segmented).72f else 1f).heightIn(min=44.dp).clip(VELVET_RADIUS).background(if(segmented&&active)ACTIVE else Color.Transparent)
                            .selectable(selected=active,role=if(multiple)Role.Checkbox else Role.RadioButton,onClick={if(toggleActive||!active)onSelect(toggleLanguage(selected,id,multiple)) else onSelect(selected)})
                            .semantics{contentDescription=name},contentAlignment=Alignment.Center){
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
                                if(active&&!segmented)Box(Modifier.size(5.dp).clip(RoundedCornerShape(50)).background(ACCENT))
                                Text(listOfNotNull(languageFlag(id),label).joinToString(" "),color=if(active)ACCENT else MUTED,fontSize=11.sp,fontWeight=if(active)FontWeight.SemiBold else FontWeight.Normal,maxLines=1,overflow=TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable internal fun SearchRankingTabs(sort:Feed,onSort:(Feed)->Unit)=EditorialFeeds(sort,onChange=onSort)

@Composable internal fun SearchResultsControls(sort:Feed,languages:Set<String>,onSort:(Feed)->Unit,onLanguage:(Set<String>)->Unit){
    Column(Modifier.fillMaxWidth()){
        SearchRankingTabs(sort,onSort)
        SearchLanguageBar(languages,onLanguage)
    }
}
@Composable internal fun FavoriteSortBar(mode:FavoriteSort,count:Int,onChange:(FavoriteSort)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Text("$count favorites",color=MUTED,fontSize=12.sp,modifier=Modifier.weight(1f))
        VelvetSelect(mode,FavoriteSort.entries.toList(),{it.label},onChange,modifier=Modifier.widthIn(max=205.dp),compact=true)
    }
}

@Composable private fun FilterDialog(current:CatalogFilters,multiLanguage:Boolean,dismiss:()->Unit,tagCount:Int,onBuildTags:((CatalogFilters,Boolean)->Unit)?,onRandom:((CatalogFilters,Boolean)->Unit)?,randomEnabled:Boolean,apply:(CatalogFilters,Boolean)->Unit){
    var languages by remember{mutableStateOf(current.languages)}
    var min by remember{mutableStateOf(current.min.toString())}
    var max by remember{mutableStateOf(current.max.toString())}
    var hide by remember{mutableStateOf(current.hideCompleted)}
    var customOpen by remember{mutableStateOf(false)}
    var resetAdvanced by remember{mutableStateOf(false)}
    val visibleTagCount=if(resetAdvanced)0 else tagCount
    val a=min.toIntOrNull();val b=max.toIntOrNull()
    val valid=a!=null&&b!=null&&a in 0..1000&&b in a..1000
    val custom=pagePresets.none{(lo,hi,_)->a==lo&&b==hi}
    fun draft()=CatalogFilters(languages,a!!,b!!,hide)
    Dialog(onDismissRequest=dismiss,properties=DialogProperties(usePlatformDefaultWidth=false)){
        val window=(LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect{window?.setWindowAnimations(0)}
        var shown by remember{mutableStateOf(false)}
        val opacity by animateFloatAsState(if(shown)1f else 0f,tween(130),label="filter fade")
        LaunchedEffect(Unit){shown=true}
        Surface(Modifier.alpha(opacity).padding(horizontal=8.dp).widthIn(max=374.dp).fillMaxWidth(),shape=RoundedCornerShape(10.dp),color=BG,border=androidx.compose.foundation.BorderStroke(1.dp,VELVET_BORDER)){
            Column(Modifier.padding(12.dp).imePadding()){
                Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(2.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Filters",fontSize=18.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));IconButton(onClick=dismiss,modifier=Modifier.size(44.dp)){Icon(Icons.Outlined.Close,"Close filters")}}
                    if(onBuildTags!=null)FlatFilterAction(if(visibleTagCount>0)"Advanced search ($visibleTagCount "+(if(visibleTagCount==1)"tag" else "tags")+")" else "Advanced search",Icons.Outlined.PlaylistAdd,{if(valid){onBuildTags(draft(),resetAdvanced)}},valid)
                    HorizontalDivider(color=LINE)
                    Text("Language",color=MUTED,fontSize=12.sp)
                    FlatLanguageChoices(languages,multiLanguage,segmented=true){languages=it}
                    HorizontalDivider(color=LINE)
                    Text("Page count",color=MUTED,fontSize=12.sp,modifier=Modifier.padding(top=3.dp))
                    BoxWithConstraints(Modifier.fillMaxWidth()){
                        val count=if(maxWidth<260.dp||LocalDensity.current.fontScale>1.45f)2 else 4
                        Column{
                            pagePresets.chunked(count).forEach{row->
                                Row(Modifier.fillMaxWidth().clip(VELVET_RADIUS).background(Color(0xFF1B161F)).padding(3.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                                    row.forEach{(lo,hi,label)->
                                        val selected=a==lo&&b==hi
                                        Box(Modifier.weight(1f).heightIn(min=44.dp).clip(VELVET_RADIUS)
                                            .background(if(selected)ACTIVE else Color.Transparent).selectable(selected,role=Role.RadioButton,onClick={min=lo.toString();max=hi.toString();customOpen=false}),contentAlignment=Alignment.Center){
                                            Text(label,fontSize=12.sp,color=if(selected)ACCENT else MUTED,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val customLabel=if(custom&&valid&&!customOpen)"$a–$b pages" else "Custom range"
                    BoxWithConstraints(Modifier.fillMaxWidth()){
                        val stacked=maxWidth<270.dp||LocalDensity.current.fontScale>1.3f
                        val customAction:@Composable (Modifier)->Unit={modifier->
                            CompactFilterAction(customLabel,Icons.Outlined.Tune,{customOpen=!customOpen},
                                modifier,active=custom||customOpen,trailing=if(customOpen)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore)
                        }
                        val randomAction:@Composable (Modifier)->Unit={modifier->
                            if(onRandom!=null)CompactFilterAction("Random hentai",Icons.Outlined.Casino,{if(valid){onRandom(draft(),resetAdvanced)}},
                                modifier,enabled=randomEnabled&&valid)
                        }
                        if(stacked||onRandom==null)Column(verticalArrangement=Arrangement.spacedBy(3.dp)){
                            customAction(Modifier.fillMaxWidth())
                            randomAction(Modifier.fillMaxWidth())
                        }else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            customAction(Modifier.weight(1f))
                            randomAction(Modifier.weight(1f))
                        }
                    }
                    if(customOpen){
                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                            CompactNumber(min,{min=it},"Minimum pages",valid)
                            Text("–",color=MUTED)
                            CompactNumber(max,{max=it},"Maximum pages",valid)
                            Text("pages",color=MUTED,fontSize=12.sp)
                        }
                    }
                    if(!valid)Text("Enter a valid range from 0 to 1000.",color=ACCENT,fontSize=12.sp)
                    HorizontalDivider(color=LINE)
                    VelvetSwitch("Hide completed",hide){hide=it}
                }
                HorizontalDivider(color=LINE)
                Row(Modifier.padding(top=5.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                    TextButton(onClick={languages=emptySet();min="0";max="1000";hide=false;customOpen=false;resetAdvanced=true},modifier=Modifier.weight(1f)){Text("Reset",color=MUTED)}
                    VelvetAction("Apply filters",{if(valid){apply(draft(),resetAdvanced)}},Modifier.weight(3f),primary=true,enabled=valid)
                }
            }
        }
    }
}
@Composable private fun CompactFilterAction(label:String,icon:androidx.compose.ui.graphics.vector.ImageVector,onClick:()->Unit,
    modifier:Modifier,enabled:Boolean=true,active:Boolean=false,trailing:androidx.compose.ui.graphics.vector.ImageVector?=null){
    Row(modifier.heightIn(min=44.dp).clip(VELVET_RADIUS).background(if(active)ACTIVE else Color.Transparent)
        .clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
        Icon(icon,null,tint=if(enabled)ACCENT else MUTED,modifier=Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label,color=if(enabled)ACCENT else MUTED,fontSize=12.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f,fill=false))
        if(trailing!=null)Icon(trailing,null,tint=MUTED,modifier=Modifier.size(16.dp))
    }
}
@Composable private fun FlatFilterAction(label:String,icon:androidx.compose.ui.graphics.vector.ImageVector,onClick:()->Unit,enabled:Boolean=true){
    Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clip(VELVET_RADIUS).background(Color(0xFF231923)).clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Icon(icon,null,tint=if(enabled)ACCENT else MUTED,modifier=Modifier.size(20.dp))
        Text(label,color=if(enabled)ACCENT else MUTED,fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
        Icon(Icons.Outlined.ChevronRight,null,tint=MUTED,modifier=Modifier.size(19.dp))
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
