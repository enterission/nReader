package no.mangareader.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.ui.res.painterResource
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

@Composable internal fun EditorialHeader(destination:Destination,subtitle:String,onSearch:()->Unit,onCloseSearch:()->Unit,onSettings:()->Unit,builderOpen:Boolean=false,onBuilderBack:()->Unit={},tagBrowserOpen:Boolean=false,onTagBrowserBack:()->Unit={},tagBrowserTitle:String="Browse tags") {
    if(destination==Destination.SEARCH)return
    Surface(color=BG,modifier=Modifier.fillMaxWidth()) {
        Row(Modifier.statusBarsPadding().height(if(destination==Destination.HOME)44.dp else 48.dp).padding(start=10.dp,end=5.dp),verticalAlignment=Alignment.CenterVertically) {
            if(tagBrowserOpen&&!builderOpen&&destination==Destination.TAGS)
                IconButton(onClick=onTagBrowserBack,modifier=Modifier.size(44.dp)){Icon(Icons.Outlined.ArrowBack,"Back to Tags",tint=ACCENT)}
            if(destination==Destination.HOME) {
                Column(Modifier.weight(1f)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Image(painterResource(R.drawable.mangareader_icon_foreground),contentDescription=null,modifier=Modifier.size(23.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(color=Color(0xFFE69ABD))){append("n")}
                            append("Reader")
                        },color=INK,fontSize=18.sp,lineHeight=20.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-0.6).sp)
                    }
                    if(subtitle.startsWith("Offline"))Text(subtitle,fontSize=10.sp,color=MUTED,maxLines=1,modifier=Modifier.padding(start=26.dp))
                }
            } else Text(if(builderOpen)"Advanced search" else if(tagBrowserOpen&&destination==Destination.TAGS)tagBrowserTitle else destination.label,
                color=INK,fontWeight=FontWeight.Bold,fontSize=19.sp,letterSpacing=(-0.4).sp,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
            if(builderOpen)IconButton(onClick=onBuilderBack){Icon(Icons.Outlined.Close,"Cancel tag selection",tint=INK,modifier=Modifier.size(22.dp))}
            else if(destination!=Destination.SEARCH)IconButton(onClick=onSearch){Icon(Icons.Outlined.Search,"Search",tint=if(destination==Destination.HOME)ACCENT else INK,modifier=Modifier.size(22.dp))}
            else IconButton(onClick=onCloseSearch){Icon(Icons.Outlined.Close,"Close search",tint=INK,modifier=Modifier.size(22.dp))}
            if(!builderOpen)IconButton(onClick=onSettings){Icon(Icons.Outlined.Settings,"Settings",tint=MUTED,modifier=Modifier.size(21.dp))}
        }
    }
}

@Composable internal fun CompactBackHeader(title:String,back:()->Unit,enabled:Boolean=true,actions:@Composable RowScope.()->Unit={}){
    Surface(color=BG,modifier=Modifier.fillMaxWidth()){
        Row(Modifier.statusBarsPadding().fillMaxWidth().heightIn(min=48.dp).padding(start=5.dp,end=5.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=back,enabled=enabled,modifier=Modifier.size(44.dp)){Icon(Icons.Outlined.ArrowBack,"Back",tint=if(enabled)INK else MUTED)}
            Text(title,color=INK,fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
            actions()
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

@Composable internal fun EditorialFeeds(feed:Feed,personal:Boolean=false,onChange:(Feed)->Unit) {
    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tabWidth=maxOf((56.dp*LocalDensity.current.fontScale.coerceAtLeast(1f)),(maxWidth-16.dp)/Feed.entries.size.toFloat())
            Row(Modifier.fillMaxWidth().height(44.dp).horizontalScroll(rememberScrollState()).padding(horizontal=8.dp)) {
                listOf(Feed.LATEST,Feed.TODAY,Feed.WEEKLY,Feed.MONTHLY,Feed.ALL_TIME).forEach{option->
                    val selected=!personal&&feed==option
                    Box(Modifier.width(tabWidth).fillMaxHeight().selectable(selected,onClick={onChange(option)},role=Role.Tab)) {
                        Text(option.tabLabel,color=if(selected)ACCENT else MUTED,fontSize=12.sp,
                            fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.Center).offset(y=(-3).dp))
                        if(selected)Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(ACCENT))
                    }
                }
            }
        }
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
    Row(modifier.padding(horizontal=4.dp,vertical=3.dp).fillMaxWidth().height(44.dp)
        .clip(shape).background(PANEL).border(1.dp,LINE,shape).padding(start=2.dp,end=2.dp),
        verticalAlignment=Alignment.CenterVertically) {
        if(showSubmit)IconButton(onClick={onSubmit();keyboard?.hide()},modifier=Modifier.size(40.dp)){Icon(Icons.Outlined.Search,"Search",tint=ACCENT,modifier=Modifier.size(18.dp))}
        else Icon(Icons.Outlined.Search,null,tint=MUTED,modifier=Modifier.size(18.dp))
        Spacer(Modifier.width(3.dp))
        BasicTextField(value=value,onValueChange=onChange,singleLine=true,
            modifier=Modifier.weight(1f).focusRequester(requester),textStyle=MaterialTheme.typography.bodyMedium.copy(color=INK,fontSize=14.sp),
            cursorBrush=SolidColor(ACCENT),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            keyboardActions=KeyboardActions(onSearch={onSubmit();keyboard?.hide()}),
            decorationBox={inner->Box{if(value.isEmpty())Text(placeholder,color=MUTED,fontSize=if(placeholder==UNIFIED_SEARCH_HINT)11.sp else 13.sp,maxLines=1,overflow=TextOverflow.Ellipsis);inner()}})
        if(value.isNotEmpty())IconButton(onClick=onClear,modifier=Modifier.size(40.dp)){Icon(Icons.Outlined.Close,"Clear search",tint=MUTED,modifier=Modifier.size(17.dp))}
    }
}


@Composable internal fun HomeFeedLabel(feed:Feed,personal:Boolean,onPersonal:()->Unit){
    Row(Modifier.fillMaxWidth().padding(start=10.dp,end=8.dp),verticalAlignment=Alignment.CenterVertically){
        Text(if(personal)"For you" else if(feed==Feed.LATEST)"Latest releases" else "Popular · "+feed.tabLabel,
            color=if(personal)INK else MUTED,fontSize=11.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
        val interaction=remember{MutableInteractionSource()}
        val pressed by interaction.collectIsPressedAsState()
        Box(Modifier.heightIn(min=44.dp).clickable(interactionSource=interaction,indication=null,role=Role.Button,onClick=onPersonal),contentAlignment=Alignment.Center){
            Row(Modifier.clip(VELVET_RADIUS).background(if(pressed||personal)ACTIVE else PANEL)
                .border(1.dp,if(personal)VELVET_ACCENT_BORDER else LINE,VELVET_RADIUS).padding(horizontal=7.dp,vertical=3.dp),
                horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
                Icon(Icons.Outlined.AutoAwesome,null,tint=ACCENT,modifier=Modifier.size(12.dp))
                Text(if(personal)"Refresh" else "For you",color=VELVET_LABEL,fontSize=11.sp,lineHeight=14.sp,fontWeight=FontWeight.Medium)
            }
        }
    }
}


/** One compact row; independent single-language selection and a refresh action. */
@Composable internal fun PersonalFeedBar(languages:Set<String>,busy:Boolean,onLanguage:(Set<String>)->Unit,onRefresh:()->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
            Icon(Icons.Outlined.AutoAwesome,null,tint=ACCENT,modifier=Modifier.size(13.dp))
            Text("For you",color=ACCENT,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        listOf("all" to "All","english" to "English","japanese" to "Japanese","chinese" to "Chinese").forEach{(id,label)->
            val selected=if(id=="all")languages.isEmpty()else id in languages
            val interaction=remember{MutableInteractionSource()}
            val pressed by interaction.collectIsPressedAsState()
            Box(Modifier.width(44.dp).heightIn(min=44.dp).semantics{contentDescription=label}.selectable(selected=selected,enabled=!busy,
                interactionSource=interaction,indication=null,role=Role.RadioButton,onClick={onLanguage(if(id=="all")emptySet()else setOf(id))}),
                contentAlignment=Alignment.Center){
                Box(Modifier.clip(VELVET_RADIUS).background(if(selected||pressed)ACTIVE else Color.Transparent)
                    .padding(horizontal=7.dp,vertical=5.dp)){
                    Text(languageFlag(id)?:label,color=if(selected)ACCENT else MUTED,fontSize=12.sp,maxLines=1)
                }
            }
        }
        IconButton(onClick=onRefresh,enabled=!busy,modifier=Modifier.size(44.dp)){
            Icon(Icons.Outlined.Refresh,"Refresh recommendations",tint=if(busy)MUTED else ACCENT,modifier=Modifier.size(18.dp))
        }
    }
}
