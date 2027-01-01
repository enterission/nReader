package no.mangareader.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val VELVET_BORDER=Color(0xFF514459)
internal val VELVET_ACCENT_BORDER=Color(0xFF915C80)
internal val VELVET_LABEL=Color(0xFFE5B3D0)
internal val VELVET_GREEN=Color(0xFF8BD5A2)
internal val VELVET_RADIUS=RoundedCornerShape(6.dp)

@Composable internal fun VelvetAction(label:String,onClick:()->Unit,modifier:Modifier=Modifier,
    icon:ImageVector?=null,trailing:ImageVector?=null,primary:Boolean=false,accent:Boolean=false,
    enabled:Boolean=true,compact:Boolean=false,destructive:Boolean=false,leadingAlign:Boolean=false){
    val bg=when{!enabled->BG;primary->ACCENT;accent->ACTIVE;else->PANEL}
    val fg=when{!enabled->MUTED;primary->BG;destructive->EXCLUDE_COLOR;accent->VELVET_LABEL;else->INK}
    val border=when{!enabled->LINE;primary->ACCENT;accent->VELVET_ACCENT_BORDER;else->VELVET_BORDER}
    Row(modifier.heightIn(min=if(compact)44.dp else 46.dp).clip(VELVET_RADIUS).background(bg).border(1.dp,border,VELVET_RADIUS)
        .clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=if(compact)9.dp else 12.dp,vertical=6.dp),
        horizontalArrangement=if(leadingAlign||trailing!=null)Arrangement.Start else Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
        if(icon!=null){Icon(icon,null,tint=if(primary||!enabled)fg else if(destructive)EXCLUDE_COLOR else ACCENT,modifier=Modifier.size(18.dp));Spacer(Modifier.width(7.dp))}
        Text(label,color=fg,fontSize=if(compact)12.sp else 14.sp,fontWeight=FontWeight.SemiBold,
            modifier=if(trailing!=null)Modifier.weight(1f)else Modifier, maxLines=2,overflow=TextOverflow.Ellipsis)
        if(trailing!=null){Spacer(Modifier.width(6.dp));Icon(trailing,null,tint=if(!enabled)MUTED else if(primary)BG else ACCENT,modifier=Modifier.size(18.dp))}
    }
}

@Composable internal fun <T> VelvetSelect(value:T,options:List<T>,label:(T)->String,onSelect:(T)->Unit,icon:ImageVector=Icons.Outlined.Sort,modifier:Modifier=Modifier,compact:Boolean=false){
    var open by remember{mutableStateOf(false)}
    val locked=LocalAppLocked.current
    LaunchedEffect(locked){if(locked)open=false}
    Box(modifier){
        Box(Modifier.clip(VELVET_RADIUS).clickable(role=Role.Button){open=true},contentAlignment=Alignment.Center){
            Box(Modifier.matchParentSize().padding(vertical=if(compact)5.dp else 0.dp).clip(VELVET_RADIUS).background(PANEL)
                .border(1.dp,if(open)VELVET_ACCENT_BORDER else VELVET_BORDER,VELVET_RADIUS))
            Row(Modifier.heightIn(min=44.dp).padding(horizontal=10.dp,vertical=8.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Icon(icon,null,tint=ACCENT,modifier=Modifier.size(16.dp))
                Text(label(value),fontSize=12.sp,color=INK,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
                Icon(if(open)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null,tint=MUTED,modifier=Modifier.size(16.dp))
            }
        }
        DropdownMenu(expanded=open&&!locked,onDismissRequest={open=false},modifier=Modifier.widthIn(min=180.dp,max=240.dp).background(PANEL)){
            options.forEach{option->
                val selected=option==value
                Row(Modifier.fillMaxWidth().padding(horizontal=5.dp,vertical=2.dp).heightIn(min=44.dp)
                    .clip(VELVET_RADIUS).background(if(selected)ACTIVE else PANEL)
                    .clickable(role=Role.Button){onSelect(option);open=false}.padding(horizontal=11.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(label(option),color=if(selected)ACCENT else INK,fontSize=13.sp,modifier=Modifier.weight(1f))
                    if(selected)Icon(Icons.Outlined.Check,"Selected",tint=ACCENT,modifier=Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable internal fun VelvetSwitch(label:String,checked:Boolean,enabled:Boolean=true,description:String?=null,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(value=checked,enabled=enabled,role=Role.Switch,onValueChange=onChange).padding(vertical=5.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
            Text(label,fontSize=14.sp,color=if(enabled)INK else MUTED)
            if(description!=null)Text(description,fontSize=11.sp,color=MUTED)
        }
        Box(Modifier.size(40.dp,24.dp).clip(RoundedCornerShape(12.dp)).background(if(checked&&enabled)Color(0xFFB46C8A)else Color(0xFF494049)).padding(3.dp)){
            Box(Modifier.align(if(checked)Alignment.CenterEnd else Alignment.CenterStart).size(18.dp).clip(RoundedCornerShape(9.dp)).background(if(enabled)INK else MUTED))
        }
    }
}

@Composable internal fun VelvetChip(label:String,onClick:()->Unit,accent:Boolean=false,modifier:Modifier=Modifier,selected:Boolean=false){
    Box(modifier.heightIn(min=40.dp).padding(vertical=2.dp).clip(VELVET_RADIUS).background(if(selected)ACTIVE else PANEL)
        .border(1.dp,if(selected)VELVET_ACCENT_BORDER else if(accent)VELVET_BORDER else LINE,VELVET_RADIUS).clickable(role=Role.Button,onClick=onClick)
        .padding(horizontal=9.dp,vertical=6.dp),contentAlignment=Alignment.CenterStart){
        Text(label,color=if(accent)ACCENT else INK,fontSize=12.sp)
    }
}

@Composable internal fun VelvetMenuRow(label:String,icon:ImageVector,onClick:()->Unit,color:Color=INK){
    Row(Modifier.fillMaxWidth().heightIn(min=46.dp).clip(VELVET_RADIUS)
        .clickable(role=Role.Button,onClick=onClick).padding(horizontal=12.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)){
        Icon(icon,null,tint=if(color==INK)ACCENT else color,modifier=Modifier.size(19.dp))
        Text(label,color=color,fontSize=14.sp,modifier=Modifier.weight(1f))
    }
}

/** Flat settings actions with clipped feedback and an accessible touch target. */
@Composable internal fun SettingsAction(label:String,onClick:()->Unit,modifier:Modifier=Modifier,
    icon:ImageVector?=null,trailing:ImageVector?=null,primary:Boolean=false,accent:Boolean=false,
    enabled:Boolean=true,compact:Boolean=false,destructive:Boolean=false,leadingAlign:Boolean=false){
    if(primary){VelvetAction(label,onClick,modifier,icon,trailing,primary=true,enabled=enabled,compact=compact);return}
    val fg=if(!enabled)MUTED else if(destructive)EXCLUDE_COLOR else ACCENT
    Row(modifier.heightIn(min=44.dp).clip(VELVET_RADIUS).clickable(enabled=enabled,role=Role.Button,onClick=onClick)
        .padding(horizontal=5.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        if(icon!=null)Icon(icon,null,tint=fg,modifier=Modifier.size(19.dp))
        Text(label,color=fg,fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
        Icon(trailing?:Icons.Outlined.ChevronRight,null,tint=fg,modifier=Modifier.size(18.dp))
    }
}
@Composable internal fun ConfirmAction(label:String,onClick:()->Unit,destructive:Boolean=false){
    if(destructive)TextButton(onClick=onClick,shape=VELVET_RADIUS,colors=ButtonDefaults.textButtonColors(
        containerColor=Color(0xFF542A38),contentColor=Color(0xFFF0B6C5))){Text(label,fontWeight=FontWeight.SemiBold)}
    else Button(onClick=onClick,shape=VELVET_RADIUS){Text(label,fontWeight=FontWeight.SemiBold)}
}
@Composable internal fun VelvetConfirmation(onDismissRequest:()->Unit,title:@Composable ()->Unit,text:@Composable ()->Unit,
    confirmButton:@Composable ()->Unit,dismissButton:@Composable ()->Unit,destructive:Boolean=false){
    val locked=LocalAppLocked.current
    LaunchedEffect(locked){if(locked)onDismissRequest()}
    if(locked)return
    AlertDialog(onDismissRequest=onDismissRequest,containerColor=Color(0xFF1B1620),shape=RoundedCornerShape(10.dp),
        title={Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Icon(if(destructive)Icons.Outlined.DeleteOutline else Icons.Outlined.Info,null,tint=if(destructive)Color(0xFFD98D9C)else ACCENT,modifier=Modifier.size(23.dp))
            Column(Modifier.weight(1f)){ProvideTextStyle(MaterialTheme.typography.titleMedium,content=title)}
        }},
        text={Column(verticalArrangement=Arrangement.spacedBy(14.dp)){text();HorizontalDivider(color=LINE)}},
        confirmButton=confirmButton,dismissButton=dismissButton)
}
