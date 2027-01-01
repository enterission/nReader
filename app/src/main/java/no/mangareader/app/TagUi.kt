package no.mangareader.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun TagGuide(){
    Text("Tap a tag to include it, or − to exclude it.",color=MUTED,fontSize=11.sp,modifier=Modifier.padding(horizontal=4.dp,vertical=5.dp))
}
@Composable internal fun TagIndexControls(sort:TagSort,letter:String,onSort:(TagSort)->Unit,onLetter:(String)->Unit){
    var showAlphabet by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().padding(vertical=5.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Box(Modifier.fillMaxWidth()){
            HorizontalDivider(Modifier.align(Alignment.BottomCenter),color=LINE)
            Row(Modifier.fillMaxWidth()){
                TagSort.entries.forEach{option->
                    val selected=option==sort
                    Box(Modifier.weight(1f).heightIn(min=44.dp)
                        .selectable(selected,role=Role.Tab,onClick={showAlphabet=false;onSort(option)}),
                        contentAlignment=Alignment.Center){
                        Text(option.label,fontSize=13.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Medium,color=if(selected)ACCENT else MUTED)
                        if(selected)Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(ACCENT))
                    }
                }
            }
        }
        if(sort==TagSort.NAME){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("Jump to letter",fontSize=12.sp,color=MUTED,modifier=Modifier.weight(1f))
                VelvetAction(if(letter=="All")"All letters" else letter,{showAlphabet=!showAlphabet},trailing=if(showAlphabet)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,modifier=Modifier.width(132.dp),compact=true)
            }
            if(showAlphabet)BoxWithConstraints(Modifier.fillMaxWidth()){
                val columns=if(maxWidth>=335.dp)7 else if(maxWidth>=287.dp)6 else 5
                Column(Modifier.fillMaxWidth().clip(VELVET_RADIUS).background(PANEL).padding(4.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    tagLetters.filter{it!="All"}.chunked(columns).forEach{row->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                            row.forEach{l->
                                val shape=RoundedCornerShape(4.dp)
                                Box(Modifier.weight(1f).heightIn(min=44.dp).clip(shape).background(if(letter==l)ACCENT else BG)
                                    .border(1.dp,if(letter==l)ACCENT else LINE,shape).selectable(letter==l,onClick={onLetter(l);showAlphabet=false},role=Role.RadioButton),
                                    contentAlignment=Alignment.Center){Text(l,fontSize=12.sp,color=if(letter==l)BG else INK,fontWeight=FontWeight.SemiBold)}
                            }
                            repeat(columns-row.size){Spacer(Modifier.weight(1f))}
                        }
                    }
                    VelvetAction("All letters",{onLetter("All");showAlphabet=false},Modifier.fillMaxWidth(),primary=letter=="All")
                }
            }
        }
    }
}

@Composable private fun TagSectionLabel(letter:String){
    // An opaque background prevents the pinned letter from showing other rows through it.
    Row(Modifier.fillMaxWidth().background(BG).padding(start=5.dp,end=4.dp,top=10.dp,bottom=5.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        Text(letter,color=ACCENT,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
        HorizontalDivider(Modifier.weight(1f),color=LINE)
    }
}

/** Preserve API order and stable tag keys. Alphabetical headers pin until the next section. */
@OptIn(ExperimentalFoundationApi::class)
internal fun <T> LazyListScope.tagRegisterItems(values:List<T>,sort:TagSort,name:(T)->String,key:(T)->String,
    row:@Composable (T)->Unit){
    if(sort==TagSort.POPULAR){
        items(values,key=key){row(it)}
    }else{
        tagSectionRuns(values,name).forEach{(letter,section)->
            stickyHeader(key="tag-letter-"+key(section.first())){TagSectionLabel(letter)}
            items(section,key=key){row(it)}
        }
    }
}

@Composable private fun TagNavigationArrow(enabled:Boolean,heavier:Boolean=false){
    val color=if(enabled)ACCENT else MUTED.copy(alpha=.45f)
    // 22dp with a slightly heavier, round-ended stroke, matching the approved drawing.
    Canvas(Modifier.size(22.dp)){
        val stroke=(if(heavier)3.2.dp else 2.3.dp).toPx()
        val x1=size.width*9f/24f; val x2=size.width*15f/24f
        val y1=size.height*6f/24f; val yc=size.height/2f; val y2=size.height*18f/24f
        drawLine(color,Offset(x1,y1),Offset(x2,yc),strokeWidth=stroke,cap=StrokeCap.Round)
        drawLine(color,Offset(x2,yc),Offset(x1,y2),strokeWidth=stroke,cap=StrokeCap.Round)
    }
}

@Composable internal fun TagRegisterRow(name:String,count:Int,blocked:Boolean,builder:Boolean,onOpen:()->Unit,
    kind:String?=null,included:Boolean=false,excluded:Boolean=false,compactSaved:Boolean=false,actions:@Composable RowScope.()->Unit){
    val formattedCount=remember(count){java.text.NumberFormat.getIntegerInstance().format(count)}
    val interaction=remember{MutableInteractionSource()}
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val narrow=builder&&(maxWidth<235.dp||LocalDensity.current.fontScale>1.45f)
        Column(Modifier.fillMaxWidth()){
            Row(Modifier.fillMaxWidth().heightIn(min=if(narrow||compactSaved||builder)48.dp else 56.dp).clip(VELVET_RADIUS)
                .background(if(builder&&included&&!blocked)INCLUDE_BG else if(builder&&excluded&&!blocked)EXCLUDE_BG else Color.Transparent),
                verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.weight(1f).heightIn(min=if(narrow||compactSaved||builder)48.dp else 56.dp)
                    .clip(VELVET_RADIUS)
                    .background(if(pressed||focused)ACTIVE else Color.Transparent)
                    .then(if(builder)Modifier.selectable(selected=included,enabled=!blocked,role=Role.Checkbox,onClick=onOpen)
                        else Modifier.clickable(interactionSource=interaction,indication=null,enabled=!blocked,role=Role.Button,onClick=onOpen))
                    .padding(start=4.dp,end=6.dp,top=7.dp,bottom=7.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    if(!builder&&!compactSaved)TagNavigationArrow(!blocked)
                    else if(builder)Icon(if(included)Icons.Outlined.CheckCircle else if(excluded)Icons.Outlined.RemoveCircleOutline else Icons.Outlined.AddCircleOutline,
                        contentDescription=if(blocked)"Blocked" else if(included)"Included" else if(excluded)"Excluded" else "Include",
                        tint=if(blocked)MUTED else if(included)INCLUDE_COLOR else if(excluded)EXCLUDE_COLOR else MUTED,modifier=Modifier.size(19.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                        Text(name,color=if(blocked)MUTED else INK,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                        Text(buildString{
                            append(formattedCount);append(" titles")
                            if(!kind.isNullOrBlank()){append(" · ");append(kind)}
                            if(blocked&&!compactSaved)append(" · Blocked")
                        },color=MUTED,fontSize=11.sp)
                    }
                    if(compactSaved&&!blocked)TagNavigationArrow(true,true)
                }
                if(!narrow)actions()
            }
            if(narrow)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,content=actions)
            if(!compactSaved)HorizontalDivider(color=LINE.copy(alpha=.6f))
        }
    }
}

/** Keep destructive tag hiding separate from the frequently used favorite/selection buttons. */
@Composable internal fun TagOptionsMenu(name:String,blocked:Boolean,onToggleBlock:()->Unit){
    var open by remember(name){mutableStateOf(false)}
    val locked=LocalAppLocked.current
    LaunchedEffect(locked){if(locked)open=false}
    Box{
        IconButton(onClick={open=true},modifier=Modifier.size(44.dp)){
            Icon(Icons.Outlined.MoreHoriz,"Options for $name",tint=if(blocked)ACCENT else MUTED,modifier=Modifier.size(20.dp))
        }
        DropdownMenu(expanded=open&&!locked,onDismissRequest={open=false}){
            DropdownMenuItem(text={Text(if(blocked)"Unblock tag" else "Block tag",color=ACCENT)},
                leadingIcon={Icon(Icons.Outlined.Block,null,tint=ACCENT)},
                onClick={open=false;onToggleBlock()})
        }
    }
}

/** Measure the exact chip widths and build complete rows; never clip a partially visible favorite. */
internal val INCLUDE_COLOR=Color(0xFFB5D5BF)
internal val EXCLUDE_COLOR=Color(0xFFE4ACB9)
private val INCLUDE_BG=Color(0xFF263A30)
private val EXCLUDE_BG=Color(0xFF40232F)
@Composable private fun SelectionChip(label:String,positive:Boolean,onRemove:()->Unit){
    val shape=RoundedCornerShape(4.dp)
    Box(Modifier.clip(shape).background(if(positive)INCLUDE_BG else EXCLUDE_BG).clickable(onClick=onRemove).padding(horizontal=7.dp,vertical=7.dp)){
        Text((if(positive)"+ " else "− ")+label+" ×",color=if(positive)INCLUDE_COLOR else EXCLUDE_COLOR,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@Composable private fun TagAccordion(label:String,count:Int,icon:ImageVector,tint:Color,expanded:Boolean,onToggle:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable(onClick=onToggle,role=Role.Button)
        .padding(horizontal=6.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        Icon(icon,null,tint=tint,modifier=Modifier.size(20.dp))
        Text(label,color=INK,fontWeight=FontWeight.Medium,fontSize=14.sp,modifier=Modifier.weight(1f))
        Text(count.toString(),color=MUTED,fontSize=12.sp)
        Icon(if(expanded)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null,tint=MUTED,modifier=Modifier.size(18.dp))
    }
}
@Composable internal fun TagIconButton(icon:ImageVector,description:String,selected:Boolean,selectedColor:Color,
    selectedBackground:Color,enabled:Boolean=true,idleColor:Color=MUTED,onClick:()->Unit){
    Box(Modifier.size(44.dp).selectable(selected,enabled=enabled,onClick=onClick,role=Role.Checkbox).padding(4.dp)
        .clip(VELVET_RADIUS).background(if(selected)selectedBackground else Color.Transparent),contentAlignment=Alignment.Center){
        Icon(icon,description,tint=if(!enabled)MUTED else if(selected)selectedColor else idleColor,
            modifier=Modifier.size(18.dp))
    }
}
@Composable internal fun TagSignButton(positive:Boolean,selected:Boolean,enabled:Boolean=true,onClick:()->Unit){
    TagIconButton(if(positive)Icons.Outlined.Add else Icons.Outlined.Remove,
        if(positive)"Include tag" else "Exclude tag",selected,
        if(positive)INCLUDE_COLOR else EXCLUDE_COLOR,if(positive)INCLUDE_BG else EXCLUDE_BG,
        enabled=enabled,idleColor=INK,onClick=onClick)
}


@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun <T> FavoriteTagWrap(tags:List<T>,label:(T)->String,selected:(T)->Boolean,tap:(T)->Unit){
    var expanded by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth()){
        TagAccordion("Favorite tags",tags.size,Icons.Outlined.StarBorder,GOLD,expanded){expanded=!expanded}
        if(expanded){
            if(tags.isEmpty())Text("Star a tag to save it here.",color=MUTED,fontSize=11.sp,modifier=Modifier.padding(horizontal=12.dp,vertical=6.dp))
            else Column(Modifier.fillMaxWidth().heightIn(max=180.dp).verticalScroll(rememberScrollState())){
                tags.forEach{t->
                    val active=selected(t)
                    Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clip(VELVET_RADIUS).background(if(active)INCLUDE_BG else Color.Transparent)
                        .selectable(active,onClick={tap(t)},role=Role.Checkbox).padding(horizontal=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Icon(if(active)Icons.Outlined.CheckCircle else Icons.Outlined.AddCircleOutline,null,tint=if(active)INCLUDE_COLOR else MUTED,modifier=Modifier.size(18.dp))
                        Text(label(t),fontSize=13.sp,color=INK,modifier=Modifier.weight(1f))
                        Icon(Icons.Outlined.StarBorder,null,tint=GOLD,modifier=Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun <T> SelectedTagsRow(inc:List<T>,exc:List<T>,name:(T)->String,remove:(T,Boolean)->Unit,onEdit:(()->Unit)?=null,onReset:(()->Unit)?=null){
    val count=inc.size+exc.size
    if(count==0&&onReset==null)return
    var expanded by remember{mutableStateOf(false)}
    Column(Modifier.padding(horizontal=10.dp,vertical=2.dp)){
        BoxWithConstraints(Modifier.fillMaxWidth()){
            val narrow=maxWidth<300.dp||LocalDensity.current.fontScale>1.3f
            Row(Modifier.fillMaxWidth().heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.weight(1f).heightIn(min=44.dp).then(if(count>0)Modifier.clickable(role=Role.Button){expanded=!expanded}else Modifier),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    if(count>0){
                        Icon(Icons.Outlined.LocalOffer,null,tint=ACCENT,modifier=Modifier.size(16.dp))
                        Text("Tags",color=INK,fontSize=12.sp,maxLines=1)
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(ACTIVE).padding(horizontal=7.dp,vertical=3.dp)){Text(count.toString(),color=ACCENT,fontSize=11.sp)}
                        Icon(if(expanded)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,"Show selected tags",tint=MUTED,modifier=Modifier.size(15.dp))
                    }
                }
                if(onReset!=null)Row(Modifier.heightIn(min=44.dp).widthIn(min=44.dp).clip(VELVET_RADIUS).clickable(role=Role.Button,onClick=onReset).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
                    Icon(Icons.Outlined.Refresh,"Reset filters",tint=ACCENT,modifier=Modifier.size(16.dp))
                    if(!narrow)Text("Reset",color=ACCENT,fontSize=12.sp,modifier=Modifier.padding(start=4.dp))
                }
                if(onEdit!=null&&count>0)Row(Modifier.heightIn(min=44.dp).widthIn(min=44.dp).clip(VELVET_RADIUS).clickable(role=Role.Button,onClick=onEdit).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
                    Icon(Icons.Outlined.Edit,"Edit active tags",tint=ACCENT,modifier=Modifier.size(15.dp))
                    if(!narrow)Text("Edit",color=ACCENT,fontSize=12.sp,modifier=Modifier.padding(start=4.dp))
                }
            }
        }
        if(expanded&&count>0)FlowRow(Modifier.fillMaxWidth().heightIn(max=118.dp).verticalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            inc.forEach{t->SelectionChip(name(t),true){remove(t,true)}}
            exc.forEach{t->SelectionChip(name(t),false){remove(t,false)}}
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun <T> TagBuilderPanel(inc:List<T>,exc:List<T>,name:(T)->String,remove:(T,Boolean)->Unit,search:@Composable ()->Unit={}){
    var includeOpen by remember{mutableStateOf(false)}
    var excludeOpen by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(3.dp)){
        search()
        BoxWithConstraints(Modifier.fillMaxWidth()){
            val stacked=maxWidth<260.dp||LocalDensity.current.fontScale>1.4f
            val includeColumn:@Composable (Modifier)->Unit={m->BuilderSelectionColumn(inc,true,includeOpen,{includeOpen=!includeOpen},name,remove,m)}
            val excludeColumn:@Composable (Modifier)->Unit={m->BuilderSelectionColumn(exc,false,excludeOpen,{excludeOpen=!excludeOpen},name,remove,m)}
            if(stacked)Column(verticalArrangement=Arrangement.spacedBy(4.dp)){includeColumn(Modifier.fillMaxWidth());excludeColumn(Modifier.fillMaxWidth())}
            else Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.Top){includeColumn(Modifier.weight(1f));excludeColumn(Modifier.weight(1f))}
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun <T> BuilderSelectionColumn(values:List<T>,positive:Boolean,open:Boolean,onToggle:()->Unit,name:(T)->String,remove:(T,Boolean)->Unit,modifier:Modifier){
    Column(modifier){
        BuilderSelectionButton(positive,values.size,open,onToggle,Modifier.fillMaxWidth())
        if(open){
            if(values.isEmpty())Text(if(positive)"No included tags" else "No excluded tags",fontSize=11.sp,color=MUTED,modifier=Modifier.padding(horizontal=5.dp,vertical=3.dp))
            else FlowRow(Modifier.fillMaxWidth().heightIn(max=100.dp).verticalScroll(rememberScrollState()).padding(vertical=3.dp),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                values.forEach{t->SelectionChip(name(t),positive){remove(t,positive)}}
            }
        }
    }
}
@Composable private fun BuilderSelectionButton(positive:Boolean,count:Int,expanded:Boolean,onToggle:()->Unit,modifier:Modifier){
    val tint=if(positive)INCLUDE_COLOR else EXCLUDE_COLOR
    Row(modifier.heightIn(min=44.dp).clip(VELVET_RADIUS).background(if(positive)INCLUDE_BG else EXCLUDE_BG)
        .clickable(role=Role.Button,onClick=onToggle).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
        Icon(if(positive)Icons.Outlined.Add else Icons.Outlined.Remove,null,tint=tint,modifier=Modifier.size(17.dp))
        Text(if(positive)"Include" else "Exclude",color=tint,fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
        Text(count.toString(),color=tint,fontSize=12.sp)
        Icon(if(expanded)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,if(expanded)"Collapse" else "Expand",tint=tint,modifier=Modifier.size(17.dp))
    }
}
@Composable internal fun TagBuilderActions(count:Int,clear:()->Unit,apply:()->Unit){
    Column(Modifier.fillMaxWidth()){
        Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            VelvetAction("Clear",clear,Modifier.weight(1f),compact=true)
            VelvetAction("Show results"+if(count>0)" ($count "+(if(count==1)"tag" else "tags")+")" else "",apply,Modifier.weight(2f),primary=true,compact=true)
        }
    }
}
@Composable internal fun BrowseAllTags(expanded:Boolean,onToggle:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clip(VELVET_RADIUS).clickable(role=Role.Button,onClick=onToggle).padding(horizontal=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        Icon(Icons.Outlined.LocalOffer,null,tint=ACCENT,modifier=Modifier.size(20.dp))
        Text(if(expanded)"Back to tag overview" else "Browse all tags",color=INK,fontWeight=FontWeight.Medium,fontSize=14.sp,modifier=Modifier.weight(1f))
        Icon(if(expanded)Icons.Outlined.ExpandLess else Icons.Outlined.ChevronRight,null,tint=ACCENT,modifier=Modifier.size(21.dp))
    }
    HorizontalDivider(color=LINE)
}

// Four grouped tag destinations, then two adjacent discovery actions. Small screens scroll.
@Composable internal fun TagOverviewMenus(availableHeight:Dp,onBrowse:()->Unit,onTrending:()->Unit,onFavorites:()->Unit,onBlocked:()->Unit,onAdvanced:()->Unit,onLatest:()->Unit){
    val rowHeight=(availableHeight*.133f).coerceIn(56.dp,82.dp)
    val topSpace=(availableHeight*.045f).coerceIn(12.dp,28.dp)
    val actionHeight=(availableHeight*.132f).coerceIn(60.dp,84.dp)
    val shape=RoundedCornerShape(11.dp)
    Column(Modifier.fillMaxWidth()){
        Spacer(Modifier.height(topSpace))
        Column(Modifier.fillMaxWidth().clip(shape).background(Color(0xFF1D1923)).border(1.dp,LINE,shape)){
            TagOverviewRow("Browse all tags",Icons.Outlined.LocalOffer,ACCENT,rowHeight,onBrowse)
            HorizontalDivider(Modifier.padding(start=55.dp,end=12.dp),color=LINE)
            TagOverviewRow("Trending tags",Icons.Outlined.TrendingUp,ACCENT,rowHeight,onTrending)
            HorizontalDivider(Modifier.padding(start=55.dp,end=12.dp),color=LINE)
            TagOverviewRow("Favorite tags",Icons.Outlined.StarBorder,GOLD,rowHeight,onFavorites)
            HorizontalDivider(Modifier.padding(start=55.dp,end=12.dp),color=LINE)
            TagOverviewRow("Blocked tags",Icons.Outlined.Block,MUTED,rowHeight,onBlocked)
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color=LINE)
        Spacer(Modifier.height(12.dp))
        TagDiscoveryAction("Advanced search",Icons.Outlined.PlaylistAdd,actionHeight,true,null,onAdvanced)
        Spacer(Modifier.height(8.dp))
        TagDiscoveryAction("Latest releases",Icons.Outlined.History,actionHeight,false,"Recently added hentai",onLatest)
    }
}
@Composable private fun TagOverviewRow(label:String,icon:ImageVector,tint:Color,height:Dp,onOpen:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=height).clickable(role=Role.Button,onClick=onOpen).padding(horizontal=14.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Icon(icon,null,tint=tint,modifier=Modifier.size(26.dp))
        Text(label,color=INK,fontSize=16.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
        Icon(Icons.Outlined.ChevronRight,null,tint=MUTED,modifier=Modifier.size(20.dp))
    }
}
@Composable private fun TagDiscoveryAction(label:String,icon:ImageVector,height:Dp,accented:Boolean,subtitle:String?,onOpen:()->Unit){
    val shape=RoundedCornerShape(9.dp)
    Row(Modifier.fillMaxWidth().heightIn(min=height).clip(shape).background(if(accented)Color(0xFF291E2C)else Color(0xFF211A26))
        .border(1.dp,if(accented)Color(0xFF56384B)else LINE,shape).clickable(role=Role.Button,onClick=onOpen)
        .padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Box(Modifier.size(28.dp),contentAlignment=Alignment.Center){Icon(icon,null,tint=ACCENT,modifier=Modifier.size(24.dp))}
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){
            Text(label,color=if(accented)ACCENT else INK,fontSize=15.sp,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center)
            if(subtitle!=null)Text(subtitle,color=MUTED,fontSize=12.sp,textAlign=TextAlign.Center)
        }
        Box(Modifier.size(28.dp),contentAlignment=Alignment.Center){Icon(Icons.Outlined.ChevronRight,null,tint=ACCENT,modifier=Modifier.size(21.dp))}
    }
}

/** Artists and groups are library destinations, not new top-level tabs. */
@Composable internal fun FavoriteCreatorButtons(artists:Int,groups:Int,onOpen:(String)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf(Triple("artist","Artists",artists),Triple("group","Groups",groups)).forEach{(kind,label,count)->
            Box(Modifier.weight(1f).heightIn(min=44.dp).clip(VELVET_RADIUS).clickable(role=Role.Button){onOpen(kind)},contentAlignment=Alignment.Center){
                Box(Modifier.matchParentSize().padding(vertical=5.dp).clip(VELVET_RADIUS).background(PANEL).border(1.dp,VELVET_BORDER,VELVET_RADIUS))
                Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=6.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Icon(if(kind=="artist")Icons.Outlined.Person else Icons.Outlined.Group,null,tint=ACCENT,modifier=Modifier.size(18.dp))
                    Text(label,color=INK,fontSize=13.sp,modifier=Modifier.weight(1f),maxLines=1)
                    Text(count.toString(),color=MUTED,fontSize=11.sp)
                    Icon(Icons.Outlined.ChevronRight,null,tint=ACCENT,modifier=Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable internal fun SavedCreatorRegister(kind:String,all:List<ApiTag>,blocked:Set<Long>,onBrowse:(ApiTag)->Unit,onUnstar:(ApiTag)->Unit){
    var query by remember(kind){mutableStateOf("")}
    val rows=remember(kind,all,blocked,query){all.filter{it.type==kind&&it.id !in blocked&&it.name.contains(query.trim(),true)}.distinctBy{it.id}.sortedBy{it.name.lowercase()}}
    Column(Modifier.fillMaxSize()){
        EditorialSearchField(query,{query=it},if(kind=="artist")"Search favorite artists…" else "Search favorite groups…",{})
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(horizontal=10.dp,vertical=4.dp)){
            items(rows,key={it.id}){t->
                TagRegisterRow(t.name,t.count,false,false,{onBrowse(t)},kind=t.type,compactSaved=true){
                    TagIconButton(Icons.Filled.Star,"Remove favorite "+t.name,true,GOLD,ACTIVE){onUnstar(t)}
                }
            }
            if(rows.isEmpty())item{Text(if(query.isBlank())"No favorite "+(if(kind=="artist")"artists" else "groups")+" yet." else "No matching creators.",color=MUTED,modifier=Modifier.padding(16.dp))}
        }
    }
}
