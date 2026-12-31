package no.mangareader.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal fun nextGalleryColumns(columns:Int)=columns.coerceIn(1,4)%4+1

@Composable internal fun GalleryCycleButton(beforeChange:()->Unit={}){
    val settings=LocalReaderSettings.current
    val columns=settings.columns
    IconButton(onClick={beforeChange();settings.columns=nextGalleryColumns(columns);settings.save()},modifier=Modifier.size(44.dp)
        .semantics{contentDescription="Gallery layout: $columns ${if(columns==1)"column" else "columns"}. Tap to change"}){
        Canvas(Modifier.size(24.dp,18.dp)){
            val gap=2.dp.toPx()
            val width=(size.width-gap*(columns-1))/columns
            repeat(columns){i->drawRoundRect(ACCENT,topLeft=Offset(i*(width+gap),0f),size=Size(width,size.height),cornerRadius=CornerRadius(1.5.dp.toPx()))}
        }
    }
}
