package no.mangareader.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val LINE = Color(0xFF382E41)
internal val INK = Color(0xFFF1EDF4)

@Composable internal fun EditorialHeader(destination:Destination,subtitle:String,onSearch:()->Unit,onCloseSearch:()->Unit,onSettings:()->Unit,builderOpen:Boolean=false,onBuilderBack:()->Unit={}) {
    Surface(color=BG,modifier=Modifier.fillMaxWidth()) {
        Row(Modifier.statusBarsPadding().height(56.dp).padding(start=13.dp,end=5.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if(destination==Destination.HOME) {
                    Text(buildAnnotatedString {
                        append("Manga")
                        withStyle(SpanStyle(color=ACCENT)){append("Reader")}
                    },color=INK,fontSize=22.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-0.8).sp)
                    Text(subtitle,fontSize=10.sp,color=MUTED,maxLines=1)
                } else Text(destination.label,color=INK,fontWeight=FontWeight.Bold,fontSize=22.sp,letterSpacing=(-0.4).sp)
            }
            if(builderOpen)IconButton(onClick=onBuilderBack){Icon(Icons.Outlined.Close,"Cancel tag selection",tint=INK,modifier=Modifier.size(22.dp))}
            else if(destination!=Destination.SEARCH)IconButton(onClick=onSearch){Icon(Icons.Outlined.Search,"Search",tint=INK,modifier=Modifier.size(22.dp))}
            else IconButton(onClick=onCloseSearch){Icon(Icons.Outlined.Close,"Close search",tint=INK,modifier=Modifier.size(22.dp))}
            IconButton(onClick=onSettings){Icon(Icons.Outlined.Settings,"Settings",tint=INK,modifier=Modifier.size(21.dp))}
        }
    }
}

@Composable internal fun EditorialNavigation(selected:Destination,onSelect:(Destination)->Unit) {
    Surface(color=BG,modifier=Modifier.fillMaxWidth()) {
        Column {
            HorizontalDivider(color=LINE)
            Row(Modifier.navigationBarsPadding().height(55.dp).padding(horizontal=3.dp)) {
                Destination.entries.filter{it!=Destination.SEARCH}.forEach { item->
                    val active=item==selected
                    val color=if(active)ACCENT else MUTED
                    Box(Modifier.weight(1f).fillMaxHeight().selectable(active,onClick={onSelect(item)},role=Role.Tab)) {
                        if(active)Box(Modifier.align(Alignment.TopCenter).fillMaxWidth(0.40f).height(2.dp).background(ACCENT))
                        Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                            Icon(item.icon,null,tint=color,modifier=Modifier.size(22.dp))
                            Text(item.label,color=color,fontSize=10.sp,fontWeight=if(active)FontWeight.SemiBold else FontWeight.Medium,maxLines=1)
                        }
                    }
                }
            }
        }
    }
}

@Composable internal fun EditorialFeeds(feed:Feed,onChange:(Feed)->Unit) {
    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tabWidth=maxOf((56.dp*LocalDensity.current.fontScale.coerceAtLeast(1f)),(maxWidth-16.dp)/Feed.entries.size.toFloat())
            Row(Modifier.fillMaxWidth().height(48.dp).horizontalScroll(rememberScrollState()).padding(horizontal=8.dp)) {
                Feed.entries.forEach{option->
                    val selected=feed==option
                    Box(Modifier.width(tabWidth).fillMaxHeight().selectable(selected,onClick={onChange(option)},role=Role.Tab)) {
                        Text(option.tabLabel,color=if(selected)INK else MUTED,fontSize=13.sp,
                            fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.Center))
                        if(selected)Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.78f).height(2.dp).background(ACCENT))
                    }
                }
            }
        }
        HorizontalDivider(color=LINE)
    }
}
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable internal fun EditorialSearchField(value:String,onChange:(String)->Unit,placeholder:String,onSubmit:()->Unit,
    autoFocus:Boolean=false,showSubmit:Boolean=false,onAutoFocusConsumed:()->Unit={},modifier:Modifier=Modifier,onClear:()->Unit={onChange("")}) {
    val requester=remember { FocusRequester() }
    val keyboard=LocalSoftwareKeyboardController.current
    val shape=RoundedCornerShape(5.dp)
    LaunchedEffect(autoFocus){
        if(autoFocus){requester.requestFocus();keyboard?.show();onAutoFocusConsumed()}
    }
    Row(modifier.padding(horizontal=10.dp,vertical=5.dp).fillMaxWidth().height(43.dp)
        .clip(shape).background(PANEL).border(1.dp,LINE,shape).padding(start=11.dp,end=3.dp),
        verticalAlignment=Alignment.CenterVertically) {
        if(showSubmit)IconButton(onClick={onSubmit();keyboard?.hide()},modifier=Modifier.size(28.dp)){Icon(Icons.Outlined.Search,"Search",tint=ACCENT,modifier=Modifier.size(18.dp))}
        else Icon(Icons.Outlined.Search,null,tint=MUTED,modifier=Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        BasicTextField(value=value,onValueChange=onChange,singleLine=true,
            modifier=Modifier.weight(1f).focusRequester(requester),textStyle=MaterialTheme.typography.bodyMedium.copy(color=INK,fontSize=14.sp),
            cursorBrush=SolidColor(ACCENT),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            keyboardActions=KeyboardActions(onSearch={onSubmit();keyboard?.hide()}),
            decorationBox={inner->Box{if(value.isEmpty())Text(placeholder,color=MUTED,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis);inner()}})
        if(value.isNotEmpty())IconButton(onClick=onClear,modifier=Modifier.size(34.dp)){Icon(Icons.Outlined.Close,"Clear search",tint=MUTED,modifier=Modifier.size(17.dp))}
    }
}
