package no.mangareader.app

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Guide(val icon:String,val label:String,val help:String)
private val guideItems=listOf(
    Guide("★","Favorite","Save this tag in Favorite tags for quick access."),
    Guide("+","Include","Require this tag in the current search. Combine multiple tags."),
    Guide("−","Exclude","Remove titles containing this tag from the current search."),
    Guide("⊘","Block","Hide titles with this tag from discovery and search until you unblock it.")
)
@Composable internal fun TagGuide(){
    var chosen by remember{mutableIntStateOf(-1)}
    Column(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text("Customize search",color=MUTED,fontSize=11.sp,fontWeight=FontWeight.Medium)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            guideItems.forEachIndexed{i,g->
                val shape=RoundedCornerShape(5.dp)
                Column(Modifier.weight(1f).heightIn(min=52.dp).clip(shape)
                    .background(if(chosen==i)ACTIVE else PANEL).border(1.dp,if(chosen==i)ACCENT else LINE,shape)
                    .selectable(chosen==i,onClick={chosen=if(chosen==i)-1 else i},role=Role.Button).padding(3.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                    Text(g.icon,fontSize=20.sp,color=when(i){0->GOLD;3->MUTED;else->ACCENT})
                    Text(g.label,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
        }
        if(chosen>=0)Surface(color=PANEL,shape=RoundedCornerShape(5.dp)){Text(guideItems[chosen].help,fontSize=12.sp,modifier=Modifier.padding(8.dp))}
    }
}
@Composable internal fun TagIndexControls(sort:TagSort,letter:String,onSort:(TagSort)->Unit,onLetter:(String)->Unit){
    var showAlphabet by remember{mutableStateOf(false)}
    var showSort by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("All tags",fontSize=15.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            Box{
                TextButton(onClick={showSort=true},contentPadding=PaddingValues(horizontal=8.dp)){Text(sort.label+" ▾",fontSize=12.sp)}
                DropdownMenu(expanded=showSort,onDismissRequest={showSort=false}){
                    TagSort.entries.forEach{v->DropdownMenuItem(text={Text(v.label)},onClick={onSort(v);showSort=false})}
                }
            }
            OutlinedButton(onClick={showAlphabet=!showAlphabet},contentPadding=PaddingValues(horizontal=8.dp)){Text((if(letter=="All")"Letter" else letter)+" ▾",fontSize=12.sp)}
        }
        if(showAlphabet)tagLetters.chunked(7).forEach{row->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                row.forEach{l->
                    val shape=RoundedCornerShape(4.dp)
                    Box(Modifier.weight(1f).heightIn(min=38.dp).clip(shape).background(if(letter==l)ACTIVE else PANEL)
                        .border(1.dp,if(letter==l)ACCENT else LINE,shape).selectable(letter==l,onClick={onLetter(l);showAlphabet=false},role=Role.RadioButton),
                        contentAlignment=Alignment.Center){Text(l,fontSize=12.sp,color=if(letter==l)ACCENT else INK)}
                }
                repeat(7-row.size){Spacer(Modifier.weight(1f))}
            }
        }
    }
}
/** Measure the exact chip widths and build complete rows; never clip a partially visible favorite. */
internal val INCLUDE_COLOR=Color(0xFFB5D5BF)
internal val EXCLUDE_COLOR=Color(0xFFE4ACB9)
private val INCLUDE_BG=Color(0xFF263A30)
private val EXCLUDE_BG=Color(0xFF40232F)
@Composable internal fun selectionColors(positive:Boolean)=FilterChipDefaults.filterChipColors(selectedContainerColor=if(positive)INCLUDE_BG else EXCLUDE_BG,selectedLabelColor=if(positive)INCLUDE_COLOR else EXCLUDE_COLOR)
@Composable private fun SelectionChip(label:String,positive:Boolean,onRemove:()->Unit){
    val shape=RoundedCornerShape(4.dp)
    Box(Modifier.clip(shape).background(if(positive)INCLUDE_BG else EXCLUDE_BG).clickable(onClick=onRemove).padding(horizontal=7.dp,vertical=7.dp)){
        Text((if(positive)"+ " else "− ")+label+" ×",color=if(positive)INCLUDE_COLOR else EXCLUDE_COLOR,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun <T> FavoriteTagWrap(tags:List<T>,label:(T)->String,selected:(T)->Boolean,tap:(T)->Unit){
    var expanded by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().padding(vertical=3.dp)){
        Row(Modifier.fillMaxWidth().heightIn(min=38.dp).clickable{expanded=!expanded}.padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
            Text("★ Favorite tags (${tags.size})",color=INK,fontSize=13.sp,modifier=Modifier.weight(1f))
            Icon(Icons.Outlined.ExpandMore,if(expanded)"Collapse favorites" else "Expand favorites",tint=MUTED,modifier=Modifier.size(17.dp))
        }
        if(expanded){
            if(tags.isEmpty())Text("Star a tag to save it here.",color=MUTED,fontSize=11.sp)
            else FlowRow(Modifier.fillMaxWidth().heightIn(max=180.dp).verticalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                tags.forEach{t->FilterChip(selected(t),{tap(t)},label={Text("★ "+label(t),fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)},colors=selectionColors(true))}
            }
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun <T> SelectedTagsRow(inc:List<T>,exc:List<T>,name:(T)->String,remove:(T,Boolean)->Unit,onAdd:()->Unit,onRandom:()->Unit,randomEnabled:Boolean=true){
    var expanded by remember{mutableStateOf(false)}
    Column(Modifier.padding(horizontal=10.dp,vertical=4.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
            OutlinedButton(onClick=onAdd,contentPadding=PaddingValues(horizontal=10.dp,vertical=3.dp)){Text("+ Add tags",color=ACCENT,fontSize=12.sp,fontWeight=FontWeight.SemiBold)}
            if(inc.isNotEmpty()||exc.isNotEmpty()){
                Row(Modifier.heightIn(min=38.dp).clickable{expanded=!expanded}.padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Text("+${inc.size}",color=INCLUDE_COLOR,fontSize=12.sp)
                    Text("−${exc.size}",color=EXCLUDE_COLOR,fontSize=12.sp)
                    Icon(Icons.Outlined.ExpandMore,"Show selected tags",tint=MUTED,modifier=Modifier.size(15.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(color=PANEL,shape=RoundedCornerShape(5.dp),modifier=Modifier.size(40.dp).border(1.dp,LINE,RoundedCornerShape(5.dp))){
                IconButton(onClick=onRandom,enabled=randomEnabled){Icon(Icons.Outlined.Casino,"Random manga matching filters",tint=if(randomEnabled)ACCENT else MUTED,modifier=Modifier.size(21.dp))}
            }
        }
        if(expanded&&(inc.isNotEmpty()||exc.isNotEmpty()))FlowRow(Modifier.fillMaxWidth().heightIn(max=118.dp).verticalScroll(rememberScrollState()).padding(top=4.dp),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            inc.forEach{t->SelectionChip(name(t),true){remove(t,true)}}
            exc.forEach{t->SelectionChip(name(t),false){remove(t,false)}}
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun <T> TagBuilderPanel(inc:List<T>,exc:List<T>,name:(T)->String,remove:(T,Boolean)->Unit,search:@Composable ()->Unit={}){
    Column(Modifier.fillMaxWidth()){
        Text("Build your search",fontSize=17.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(4.dp))
        search()
        Surface(color=PANEL,shape=RoundedCornerShape(6.dp),modifier=Modifier.fillMaxWidth().border(1.dp,LINE,RoundedCornerShape(6.dp))){
            Column(Modifier.padding(10.dp)){
                listOf(true to inc,false to exc).forEach{(positive,values)->
                    if(!positive)HorizontalDivider(color=LINE,modifier=Modifier.padding(vertical=8.dp))
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        Text(if(positive)"Include all" else "Exclude",color=if(positive)INCLUDE_COLOR else EXCLUDE_COLOR,fontSize=12.sp,modifier=Modifier.weight(1f))
                        Text("${values.size} selected",color=MUTED,fontSize=10.sp)
                    }
                    if(values.isEmpty())Text(if(positive)"Choose + on tags to require." else "Choose − to leave tags out.",color=MUTED,fontSize=11.sp,modifier=Modifier.padding(top=4.dp))
                    else FlowRow(Modifier.fillMaxWidth().heightIn(max=112.dp).verticalScroll(rememberScrollState()).padding(top=5.dp),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        values.forEach{t->SelectionChip(name(t),positive){remove(t,positive)}}
                    }
                }
            }
        }
    }
}
@Composable internal fun TagBuilderActions(count:Int,clear:()->Unit,apply:()->Unit,cancel:(()->Unit)?=null){
    Column(Modifier.fillMaxWidth()){
        Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            OutlinedButton(onClick=clear,modifier=Modifier.weight(1f)){Text("Clear",fontSize=12.sp)}
            Button(onClick=apply,modifier=Modifier.weight(2f),contentPadding=PaddingValues(horizontal=5.dp)){Text("Show results"+if(count>0)" ("+count+" tags)" else "",fontSize=12.sp,maxLines=1)}
        }
        if(cancel!=null)TextButton(onClick=cancel,modifier=Modifier.fillMaxWidth().heightIn(min=32.dp)){Text("Cancel",color=MUTED,fontSize=12.sp)}
    }
}
@Composable internal fun BrowseAllTags(expanded:Boolean,onToggle:()->Unit){
    OutlinedButton(onClick=onToggle,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(5.dp)){
        Text("Browse all tags",fontSize=13.sp,modifier=Modifier.weight(1f));Text(if(expanded)"−" else "+",color=ACCENT)
    }
}
