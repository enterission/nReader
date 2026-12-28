package no.mangareader.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val WARNING = Color(0xFFFFCC8B)

@Composable internal fun ApiKeyInstructions() {
    Surface(color=PANEL,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("API key required",color=WARNING,fontWeight=FontWeight.SemiBold)
            Text("Live browsing is unavailable until you connect your own API key.",
                style=MaterialTheme.typography.bodySmall,color=MUTED)
            Text("How to connect",fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.bodyMedium)
            Text("1. Sign in to your account on the official content provider website.",style=MaterialTheme.typography.bodySmall)
            Text("2. Open your account's API settings and create or copy your authorized API key.",style=MaterialTheme.typography.bodySmall)
            Text("3. Paste the key below and tap Connect.",style=MaterialTheme.typography.bodySmall)
            Text("Never enter your account password or share your key. If API key access is unavailable, the app can only run in demo mode.",
                style=MaterialTheme.typography.bodySmall,color=MUTED)
        }
    }
}

@Composable internal fun ApiConnectionNotice(onConnect:()->Unit){
    Surface(color=PANEL,shape=MaterialTheme.shapes.medium,
        modifier=Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=6.dp)){
        Row(Modifier.padding(start=12.dp,end=6.dp,top=5.dp,bottom=5.dp),
            verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(6.dp)){
            Column(Modifier.weight(1f)){
                Text("API key not connected",color=WARNING,fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.bodySmall)
                Text("You're browsing the offline demo.",color=MUTED,style=MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick=onConnect){Text("Connect API")}
        }
    }
}
