package no.mangareader.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private class CoverShimmerClock {
    val phase=mutableFloatStateOf(0f)
    var users by mutableIntStateOf(0)
}
private val LocalCoverShimmer=staticCompositionLocalOf<CoverShimmerClock?>{null}
@Composable internal fun SharedCoverShimmer(content:@Composable ()->Unit){
    val clock=remember{CoverShimmerClock()}
    CoverShimmerDriver(clock.phase,clock.users>0)
    CompositionLocalProvider(LocalCoverShimmer provides clock,content=content)
}
@Composable private fun CoverShimmerDriver(value:MutableFloatState,pending:Boolean){
    val context=LocalContext.current
    val active=LocalMediaActive.current
    val scale=remember(context,active){runCatching{android.provider.Settings.Global.getFloat(context.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)}.getOrDefault(1f)}
    LaunchedEffect(active,scale,pending){
        value.floatValue=0f
        if(active&&scale>0f&&pending){
            delay(100)
            val period=(1_400_000_000L*scale).toLong().coerceAtLeast(1L)
            while(true)withFrameNanos{nanos->value.floatValue=(nanos%period).toFloat()/period}
        }
    }
}
@Composable internal fun rememberCoverShimmer():State<Float>{
    val shared=LocalCoverShimmer.current
    if(shared!=null){
        DisposableEffect(shared){shared.users++;onDispose{shared.users--}}
        return shared.phase
    }
    val local=remember{mutableFloatStateOf(0f)}
    CoverShimmerDriver(local,true)
    return local
}
/** Draw-only phase, no layout work; soft diagonal band at a stable, dark base shade. */
@Composable internal fun LoadingCover(modifier:Modifier,pulse:State<Float>?=null){
    val phase=pulse?:rememberCoverShimmer()
    Box(modifier.clip(RoundedCornerShape(3.dp)).drawWithCache{
        val width=size.width.coerceAtLeast(1f)
        val height=size.height
        val band=width*.58f
        val gradient=Brush.linearGradient(
            colors=listOf(Color.Transparent,Color(0xFF603B5B).copy(alpha=.80f),Color.Transparent),
            start=Offset(-band,0f),end=Offset(band,width*.77f))
        onDrawBehind{
            drawRect(Color(0xFF251E2C))
            val center=(-2.0f+phase.value*4.7f)*width
            // Translate the cached gradient, but keep the rectangle covering the same viewport.
            translate(left=center){drawRect(gradient,topLeft=Offset(-center,0f),size=androidx.compose.ui.geometry.Size(width,height))}
        }
    })
}
/** All skeleton shapes share the cover clock; no per-row animation or layout on a frame. */
@Composable private fun LoadingBone(modifier:Modifier,pulse:State<Float>){
    LoadingCover(modifier,pulse)
}

@Composable internal fun TagLoadingRows(trending:Boolean=false,builder:Boolean=false){
    val pulse=rememberCoverShimmer()
    BoxWithConstraints(Modifier.fillMaxWidth().semantics{contentDescription="Loading tags"}){
        val narrow=builder&&(maxWidth<235.dp||LocalDensity.current.fontScale>1.45f)
        Column(Modifier.fillMaxWidth()){
            repeat(8){i->
                Row(Modifier.fillMaxWidth().heightIn(min=if(trending)62.dp else if(builder)48.dp else 56.dp)
                    .padding(horizontal=5.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    LoadingBone(Modifier.size(19.dp),pulse)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                        LoadingBone(Modifier.fillMaxWidth(listOf(.58f,.43f,.71f,.51f)[i%4]).height(12.dp),pulse)
                        LoadingBone(Modifier.width(if(trending)106.dp else 64.dp).height(8.dp),pulse)
                    }
                    if(trending){
                        LoadingBone(Modifier.width(35.dp).height(10.dp),pulse)
                        LoadingBone(Modifier.size(13.dp),pulse)
                    }else if(!narrow){
                        LoadingBone(Modifier.size(18.dp),pulse)
                        Spacer(Modifier.width(12.dp))
                        LoadingBone(Modifier.size(18.dp),pulse)
                    }
                }
                if(narrow)Row(Modifier.fillMaxWidth().height(44.dp).padding(end=16.dp),
                    horizontalArrangement=Arrangement.spacedBy(26.dp,Alignment.End),verticalAlignment=Alignment.CenterVertically){
                    repeat(2){LoadingBone(Modifier.size(18.dp),pulse)}
                }
                HorizontalDivider(color=LINE.copy(alpha=if(trending)1f else .6f))
            }
        }
    }
}

/** Metadata only. Keep real preview title, ID, cover and page count wherever available. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun DetailLoadingMetadata(pulse:State<Float>?=null){
    val phase=pulse?:rememberCoverShimmer()
    Column(Modifier.fillMaxWidth().padding(horizontal=6.dp).semantics{contentDescription="Loading gallery details"},
        verticalArrangement=Arrangement.spacedBy(7.dp)){
        repeat(2){i->
            Row(Modifier.fillMaxWidth().heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(12.dp)){
                LoadingBone(Modifier.width(45.dp).height(10.dp),phase)
                LoadingBone(Modifier.fillMaxWidth(if(i==0).42f else .58f).height(12.dp),phase)
            }
        }
        LoadingBone(Modifier.width(34.dp).height(10.dp),phase)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            listOf(76,58,96,82,48).forEach{width->LoadingBone(Modifier.width(width.dp).height(32.dp),phase)}
        }
    }
}

/** ID search has no gallery preview; use the real compact header, no fake title or controls. */
@Composable internal fun DetailLoadingScreen(back:()->Unit){
    val pulse=rememberCoverShimmer()
    Scaffold(containerColor=BG,topBar={CompactBackHeader("Details",back)}){padding->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)){
            val coverHeight=minOf((maxWidth-16.dp)/.70f,(maxHeight-74.dp).coerceAtLeast(160.dp),680.dp)
            LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=8.dp,top=4.dp,end=8.dp,bottom=20.dp),
                verticalArrangement=Arrangement.spacedBy(7.dp)){
                item{
                    LoadingCover(Modifier.fillMaxWidth().height(coverHeight),pulse)
                    Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        LoadingBone(Modifier.weight(1f).height(48.dp),pulse)
                        LoadingBone(Modifier.width(47.dp).height(40.dp),pulse)
                        LoadingBone(Modifier.width(47.dp).height(40.dp),pulse)
                    }
                }
                item{
                    Column(Modifier.fillMaxWidth().padding(horizontal=6.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        LoadingBone(Modifier.fillMaxWidth(.72f).height(18.dp),pulse)
                        LoadingBone(Modifier.fillMaxWidth(.5f).height(12.dp),pulse)
                        HorizontalDivider(color=LINE)
                    }
                }
                item{DetailLoadingMetadata(pulse)}
            }
        }
    }
}
