package no.mangareader.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.material.icons.outlined.Sync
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
internal val SOFT_ROSE_BG = Color(0xFF35222F)
internal val SOFT_ROSE_BORDER = Color(0xFF694356)
internal val SOFT_ROSE_INK = Color(0xFFE39ABB)
internal val HEADER_ACTION_BG = Color(0xFF211A26)
internal val HEADER_ACTION_INK = Color(0xFFBAAABE)

/** Shared compact header surface; the surrounding IconButton retains its 44dp hit target. */
internal fun Modifier.headerActionSurface(): Modifier {
    val shape = RoundedCornerShape(8.dp)
    return size(34.dp, 30.dp).clip(shape).background(HEADER_ACTION_BG).border(1.dp, LINE, shape)
}

internal fun libraryHeaderShowsGallery(section:LibrarySection,openCollection:Boolean)=when(section){
    LibrarySection.FAVORITES,LibrarySection.DOWNLOADS->true
    LibrarySection.COLLECTIONS->openCollection
    LibrarySection.BOOKMARKS->false
}
internal fun boxedCatalogueHeader(destination:Destination)=when(destination){
    Destination.HOME,Destination.LATEST,Destination.FAVORITES,Destination.HISTORY,Destination.TAGS->true
    else->false
}
internal fun catalogueHeaderShowsGallery(destination:Destination,favoriteGalleryVisible:Boolean)=
    boxedCatalogueHeader(destination)&&destination!=Destination.TAGS&&(destination!=Destination.FAVORITES||favoriteGalleryVisible)

@Composable internal fun EditorialHeader(destination:Destination,subtitle:String,onSearch:()->Unit,onCloseSearch:()->Unit,onSettings:()->Unit,builderOpen:Boolean=false,onBuilderBack:()->Unit={},tagBrowserOpen:Boolean=false,onTagBrowserBack:()->Unit={},tagBrowserTitle:String="Browse tags",onLatestBack:()->Unit={},favoriteGalleryVisible:Boolean=false) {
    if(destination==Destination.SEARCH)return
    val boxedActions=boxedCatalogueHeader(destination)
    Surface(color=BG,modifier=Modifier.fillMaxWidth()) {
        Row(Modifier.statusBarsPadding().height(48.dp).padding(start=10.dp,end=5.dp),verticalAlignment=Alignment.CenterVertically) {
            if(tagBrowserOpen&&!builderOpen&&destination==Destination.TAGS)
                IconButton(onClick=onTagBrowserBack,modifier=Modifier.size(44.dp)){Icon(Icons.Outlined.ArrowBack,"Back to Tags",tint=ACCENT)}
            if(destination==Destination.LATEST)IconButton(onClick=onLatestBack,modifier=Modifier.size(44.dp)){Icon(Icons.Outlined.ArrowBack,"Back to Tags",tint=ACCENT)}
            if(destination==Destination.HOME||destination==Destination.LATEST) {
                Column(Modifier.weight(1f)){
                    BoxWithConstraints(Modifier.fillMaxWidth()){
                    val home=destination==Destination.HOME
                    val large=home&&maxWidth>=154.dp*LocalDensity.current.fontScale.coerceAtLeast(1f)
                    val medium=home&&maxWidth>=125.dp*LocalDensity.current.fontScale.coerceAtLeast(1f)
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Image(painterResource(R.drawable.mangareader_icon_foreground),contentDescription=null,modifier=Modifier.size(if(large)36.dp else if(medium)32.dp else if(home)27.dp else 23.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(color=Color(0xFFE69ABD))){append("n")}
                            append("Reader")
                        },color=INK,fontSize=if(large)27.sp else if(medium)24.sp else if(home)21.sp else 18.sp,lineHeight=if(large)30.sp else if(medium)27.sp else if(home)24.sp else 20.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-0.6).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                    }
                    if(destination==Destination.LATEST)Text(subtitle,fontSize=10.sp,lineHeight=12.sp,color=MUTED,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(start=26.dp))
                }
            } else Text(if(builderOpen)"Advanced search" else if(tagBrowserOpen&&destination==Destination.TAGS)tagBrowserTitle else destination.label,
                color=INK,fontWeight=FontWeight.Bold,fontSize=19.sp,letterSpacing=(-0.4).sp,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
            if(catalogueHeaderShowsGallery(destination,favoriteGalleryVisible))GalleryCycleButton(boxed=true)
            if(builderOpen)IconButton(onClick=onBuilderBack){Icon(Icons.Outlined.Close,"Cancel tag selection",tint=INK,modifier=Modifier.size(22.dp))}
            else if(destination!=Destination.SEARCH)IconButton(onClick=onSearch,modifier=if(boxedActions)Modifier.size(44.dp)else Modifier){
                Box(if(boxedActions)Modifier.headerActionSurface()else Modifier,contentAlignment=Alignment.Center){
                    Icon(Icons.Outlined.Search,"Search",tint=if(boxedActions)HEADER_ACTION_INK else INK,modifier=Modifier.size(22.dp))
                }
            }
            else IconButton(onClick=onCloseSearch){Icon(Icons.Outlined.Close,"Close search",tint=INK,modifier=Modifier.size(22.dp))}
            if(!builderOpen)IconButton(onClick=onSettings,modifier=if(boxedActions)Modifier.size(44.dp)else Modifier){
                Box(if(boxedActions)Modifier.headerActionSurface()else Modifier,contentAlignment=Alignment.Center){
                    Icon(Icons.Outlined.Settings,"Settings",tint=if(boxedActions)HEADER_ACTION_INK else MUTED,modifier=Modifier.size(21.dp))
                }
            }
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
                Destination.entries.filter{it!=Destination.SEARCH&&it!=Destination.LATEST}.forEach { item->
                    val active=item==selected||(selected==Destination.LATEST&&item==Destination.TAGS)
                    val color=if(active)ACCENT else MUTED
                    val interaction=remember{MutableInteractionSource()}
                    val pressed by interaction.collectIsPressedAsState()
                    Box(Modifier.weight(1f).fillMaxHeight().selectable(active,interactionSource=interaction,indication=null,onClick={onSelect(item)},role=Role.Tab)) {

                        Column(Modifier.align(Alignment.Center).padding(top=3.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)){
                            Box(Modifier.size(44.dp,28.dp).clip(VELVET_RADIUS).background(if(pressed)Color(0xFF51334A) else if(active)ACTIVE else Color.Transparent),contentAlignment=Alignment.Center){Icon(item.icon,null,tint=color,modifier=Modifier.size(22.dp))}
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
                        Text(option.tabLabel,color=if(selected)ACCENT else MUTED,fontSize=13.sp,
                            fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.Center).offset(y=(-3).dp))
                        if(selected)Box(Modifier.align(Alignment.BottomCenter).padding(bottom=5.dp).fillMaxWidth(.68f).height(2.dp).clip(RoundedCornerShape(1.dp)).background(ACCENT))
                    }
                }
            }
        }
    }
}
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable internal fun EditorialSearchField(value:String,onChange:(String)->Unit,placeholder:String,onSubmit:()->Unit,
    autoFocus:Boolean=false,showSubmit:Boolean=false,onAutoFocusConsumed:()->Unit={},modifier:Modifier=Modifier,onClear:()->Unit={onChange("")},catalogSearch:Boolean=false) {
    val requester=remember { FocusRequester() }
    val keyboard=LocalSoftwareKeyboardController.current
    val shape=RoundedCornerShape(if(catalogSearch)12.dp else 8.dp)
    LaunchedEffect(autoFocus){
        if(autoFocus){requester.requestFocus();keyboard?.show();onAutoFocusConsumed()}
    }
    Box(modifier.padding(horizontal=4.dp,vertical=3.dp).fillMaxWidth().height(44.dp)){
        Box(Modifier.matchParentSize().padding(vertical=if(catalogSearch)4.dp else 0.dp)
            .clip(shape).background(HEADER_ACTION_BG).border(1.dp,LINE,shape))
        Row(Modifier.matchParentSize().padding(start=2.dp,end=2.dp),verticalAlignment=Alignment.CenterVertically){
            if(showSubmit)IconButton(onClick={onSubmit();keyboard?.hide()},modifier=Modifier.size(40.dp)){Icon(Icons.Outlined.Search,"Search",tint=HEADER_ACTION_INK,modifier=Modifier.size(18.dp))}
            else Icon(Icons.Outlined.Search,null,tint=HEADER_ACTION_INK,modifier=Modifier.size(18.dp))
            Spacer(Modifier.width(3.dp))
            BasicTextField(value=value,onValueChange=onChange,singleLine=true,
                modifier=Modifier.weight(1f).focusRequester(requester),textStyle=MaterialTheme.typography.bodyMedium.copy(color=INK,fontSize=14.sp),
                cursorBrush=SolidColor(ACCENT),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                keyboardActions=KeyboardActions(onSearch={onSubmit();keyboard?.hide()}),
                decorationBox={inner->Box(if(catalogSearch)Modifier.fillMaxWidth().heightIn(min=44.dp) else Modifier,contentAlignment=Alignment.CenterStart){if(value.isEmpty())Text(placeholder,color=MUTED,fontSize=if(placeholder==UNIFIED_SEARCH_HINT)11.sp else 13.sp,maxLines=1,overflow=TextOverflow.Ellipsis);inner()}})
            if(value.isNotEmpty())IconButton(onClick=onClear,modifier=Modifier.size(40.dp)){Icon(Icons.Outlined.Close,"Clear search",tint=HEADER_ACTION_INK,modifier=Modifier.size(17.dp))}
        }
    }
}


/** Home-only tabs. Search keeps its existing Latest ranking. */
@Composable internal fun HomeFeeds(feed:Feed,personal:Boolean,onChange:(Feed)->Unit,onPersonal:()->Unit){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val scale=LocalDensity.current.fontScale.coerceAtLeast(1f)
        val tabWidth=maxOf(56.dp*scale,(maxWidth-16.dp)/5.25f)
        val options=listOf(Feed.TODAY,Feed.WEEKLY,Feed.MONTHLY,Feed.ALL_TIME)
        Row(Modifier.fillMaxWidth().height(44.dp).horizontalScroll(rememberScrollState()).padding(horizontal=8.dp)){
            options.forEach{option->
                HomeFeedTab(option.label,!personal&&feed==option,tabWidth,false){onChange(option)}
            }
            HomeFeedTab("For you",personal,tabWidth*1.25f,true,onPersonal)
        }
    }
}
@Composable private fun HomeFeedTab(label:String,selected:Boolean,width:androidx.compose.ui.unit.Dp,sparkle:Boolean,onClick:()->Unit){
    Box(Modifier.width(width).fillMaxHeight().selectable(selected,onClick=onClick,role=Role.Tab)){
        Row(Modifier.align(Alignment.Center).offset(y=(-3).dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
            Text(label,color=if(selected)ACCENT else MUTED,fontSize=13.sp,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,maxLines=1)
            if(sparkle)Icon(Icons.Outlined.AutoAwesome,null,tint=if(selected)ACCENT else MUTED,modifier=Modifier.size(12.dp))
        }
        if(selected)Box(Modifier.align(Alignment.BottomCenter).padding(bottom=5.dp).fillMaxWidth(.68f).height(2.dp).clip(RoundedCornerShape(1.dp)).background(ACCENT))
    }
}
@Composable internal fun HomeLanguageBar(languages:Set<String>,enabled:Boolean=true,onLanguage:(Set<String>)->Unit){
    Row(Modifier.fillMaxWidth()){
        listOf(Triple("all","All","All"),Triple("japanese","🇯🇵 JP","Japanese"),Triple("chinese","🇨🇳 CN","Chinese"),Triple("english","🇬🇧 EN","English")).forEach{(id,label,description)->
            val selected=if(id=="all")languages.isEmpty()else id in languages
            Box(Modifier.weight(1f).heightIn(min=44.dp).semantics{contentDescription=description}.selectable(selected=selected,enabled=enabled,role=Role.RadioButton,onClick={onLanguage(if(id=="all")emptySet()else setOf(id))}),contentAlignment=Alignment.Center){
                Text(label,color=if(selected)ACCENT else MUTED,fontSize=12.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(if(selected)ACCENT else LINE))
            }
        }
    }
}

/** Compact floating action above the existing bottom navigation; only the For you grid reserves space. */
@Composable internal fun PersonalRefreshButton(busy:Boolean,onRefresh:()->Unit,modifier:Modifier=Modifier){
    Surface(modifier=modifier.padding(bottom=12.dp).heightIn(min=44.dp),
        shape=RoundedCornerShape(24.dp),color=SOFT_ROSE_BG,
        border=androidx.compose.foundation.BorderStroke(1.dp,SOFT_ROSE_BORDER),shadowElevation=5.dp,
        onClick=onRefresh,enabled=!busy){
        Row(Modifier.padding(horizontal=20.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(8.dp)){
            if(busy)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp,color=MUTED)
            else Icon(Icons.Outlined.Sync,null,tint=SOFT_ROSE_INK,modifier=Modifier.size(18.dp))
            Text("Refresh",color=if(busy)MUTED else SOFT_ROSE_INK,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
        }
    }
}
