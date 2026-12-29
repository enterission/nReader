package no.mangareader.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun ApiKeyInstructions() {
    Surface(color=PANEL,shape=VELVET_RADIUS,border=androidx.compose.foundation.BorderStroke(1.dp,VELVET_ACCENT_BORDER),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            listOf("Log in to your account at www.nhentai.net.","Open your profile and select Settings.","Scroll down to API Keys.","Create a new API key, or use an existing one.","Copy the API key.","In nReader, open Settings > Connection & sync > Connect API key (if you are not already on the connection screen).","Paste the copied key and tap Connect API key.").forEachIndexed{i,step->
                Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    Text("${i+1}.",color=ACCENT,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                    Text(step,color=INK,fontSize=13.sp,modifier=Modifier.weight(1f))
                }
            }
            Row(Modifier.fillMaxWidth().clip(VELVET_RADIUS).background(BG).padding(9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                Icon(Icons.Outlined.Security,null,tint=VELVET_GREEN,modifier=Modifier.size(20.dp))
                Text("Your API key is encrypted and saved on this device. Never enter your account password or share your key.",color=MUTED,fontSize=12.sp,modifier=Modifier.weight(1f))
            }
        }
    }
}

@Composable internal fun ApiConnectionNotice(onConnect:()->Unit){
    Surface(color=androidx.compose.ui.graphics.Color(0xFF211A28),shape=VELVET_RADIUS,border=androidx.compose.foundation.BorderStroke(1.dp,androidx.compose.ui.graphics.Color(0xFF68445D)),modifier=Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=6.dp)){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            Text("Offline demo",fontWeight=FontWeight.SemiBold,fontSize=16.sp)
            Text("Fictional sample catalog. No live requests are made.",color=MUTED,fontSize=13.sp)
            VelvetAction("Return to live browsing",onConnect,Modifier.fillMaxWidth(),trailing=Icons.Outlined.ArrowForward,primary=true)
        }
    }
}
