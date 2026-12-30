package no.mangareader.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Only composed for pending content. Delay the animation, not the content, to avoid flashing
 * on cache hits. One animation can be shared across a whole register or skeleton grid. */
@Composable internal fun rememberLoadingPulse(pending:Boolean=true): State<Float>{
    val value=remember{Animatable(0f)}
    val context=LocalContext.current
    val active=LocalMediaActive.current
    val animate=pending&&active&&runCatching{android.provider.Settings.Global.getFloat(context.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f}.getOrDefault(true)
    LaunchedEffect(animate){
        value.snapTo(0f)
        if(animate){
            delay(150)
            while(true){
                value.animateTo(1f,tween(1050,easing=FastOutSlowInEasing))
                value.animateTo(0f,tween(1050,easing=FastOutSlowInEasing))
            }
        }
    }
    return value.asState()
}
internal fun Modifier.loadingShade(pulse:State<Float>)=drawBehind{
    drawRect(lerp(PANEL,ACTIVE,pulse.value*.68f))
}
@Composable internal fun LoadingCover(modifier:Modifier,pulse:State<Float>?=null){
    val shade=pulse?:rememberLoadingPulse()
    Box(modifier.clip(RoundedCornerShape(3.dp)).loadingShade(shade))
}
@Composable internal fun TagLoadingRows(){
    val pulse=rememberLoadingPulse()
    Column(Modifier.fillMaxWidth().semantics{contentDescription="Loading tags"}){
        repeat(8){i->
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Box(Modifier.fillMaxWidth(if(i%2==0).57f else .72f).height(11.dp).clip(VELVET_RADIUS).loadingShade(pulse))
                    Box(Modifier.width(64.dp).height(8.dp).clip(VELVET_RADIUS).loadingShade(pulse))
                }
                Box(Modifier.size(18.dp).clip(VELVET_RADIUS).loadingShade(pulse))
                Spacer(Modifier.width(18.dp))
                Box(Modifier.size(18.dp).clip(VELVET_RADIUS).loadingShade(pulse))
            }
            androidx.compose.material3.HorizontalDivider(color=LINE)
        }
    }
}
