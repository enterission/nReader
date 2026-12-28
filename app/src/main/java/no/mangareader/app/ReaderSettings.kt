package no.mangareader.app

import android.content.Context
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ReaderSettings(context:Context) {
    private val prefs=context.getSharedPreferences("reader_settings",Context.MODE_PRIVATE)
    var columns by mutableIntStateOf(if(prefs.getInt("columns",2)==4)4 else 2)
    var showTitles by mutableStateOf(prefs.getBoolean("titles",true))
    var showPages by mutableStateOf(prefs.getBoolean("pages",true))
    var saveHistory by mutableStateOf(prefs.getBoolean("history",true))
    var rtl by mutableStateOf(prefs.getBoolean("rtl",true))
    var vertical by mutableStateOf(prefs.getBoolean("vertical",false))
    var immersive by mutableStateOf(prefs.getBoolean("immersive",true))
    var awake by mutableStateOf(prefs.getBoolean("awake",true))
    var autoHide by mutableStateOf(prefs.getBoolean("auto_hide",true))
    var protectPreviews by mutableStateOf(prefs.getBoolean("protect",false))
    var autoUpdates by mutableStateOf(prefs.getBoolean("auto_updates",true))
    var deviceLock by mutableStateOf(prefs.getBoolean("lock",false))
    fun save(){prefs.edit().putInt("columns",columns).putBoolean("titles",showTitles).putBoolean("pages",showPages)
        .putBoolean("history",saveHistory).putBoolean("rtl",rtl).putBoolean("vertical",vertical).putBoolean("immersive",immersive)
        .putBoolean("awake",awake).putBoolean("auto_hide",autoHide).putBoolean("protect",protectPreviews).putBoolean("lock",deviceLock).putBoolean("auto_updates",autoUpdates).apply()}
}
internal val LocalReaderSettings=staticCompositionLocalOf<ReaderSettings>{error("ReaderSettings missing")}
private val authenticators=BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

@Composable internal fun AppEntry(){
    val ctx=LocalContext.current
    val settings=remember{ReaderSettings(ctx)}
    val activity=ctx as? FragmentActivity
    val updateScope=rememberCoroutineScope()
    val updates=remember{AppUpdateController(ctx.applicationContext,updateScope)}
    var credentialScreen by remember{mutableStateOf(true)}
    var locked by remember{mutableStateOf(settings.deviceLock)}
    var authError by remember{mutableStateOf("")}
    var prompting by remember{mutableStateOf(false)}
    fun unlock(){
        if(activity==null || prompting)return
        if(BiometricManager.from(ctx).canAuthenticate(authenticators)!=BiometricManager.BIOMETRIC_SUCCESS){authError="Set up a screen lock or biometric in Android settings.";return}
        prompting=true;authError=""
        val prompt=BiometricPrompt(activity,ContextCompat.getMainExecutor(ctx),object:BiometricPrompt.AuthenticationCallback(){
            override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){prompting=false;locked=false;authError=""}
            override fun onAuthenticationError(errorCode:Int,errString:CharSequence){prompting=false;authError=errString.toString()}
            override fun onAuthenticationFailed(){authError="Not recognized. Try again."}
        })
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Unlock Manga Reader")
            .setSubtitle("Use your device's screen lock or biometric").setAllowedAuthenticators(authenticators).build())
    }
    DisposableEffect(activity){
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP && settings.deviceLock)locked=true}
        activity?.lifecycle?.addObserver(observer)
        onDispose{activity?.lifecycle?.removeObserver(observer)}
    }
    SideEffect{
        if(credentialScreen||settings.protectPreviews||settings.deviceLock)activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    LaunchedEffect(settings.autoUpdates,locked,settings.deviceLock){
        if(settings.autoUpdates && (!locked || !settings.deviceLock)) updates.check(automatic=true)
    }
    CompositionLocalProvider(LocalReaderSettings provides settings, LocalAppUpdates provides updates){
        // Retain the active session in memory but remove the reader's visual/accessibility
        // content while the full-screen authentication dialog is active.
        val hideReader=locked && settings.deviceLock
        val privacyModifier=if(hideReader) Modifier.alpha(0f).clearAndSetSemantics{} else Modifier
        Box(Modifier.fillMaxSize().then(privacyModifier)){
            AppContent(onCredentialScreenChanged={credentialScreen=it;if(it)activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)},allowRestore=!hideReader)
        }
        if(hideReader){
            Dialog(onDismissRequest={},properties=DialogProperties(dismissOnBackPress=false,dismissOnClickOutside=false,usePlatformDefaultWidth=false,decorFitsSystemWindows=false,securePolicy=SecureFlagPolicy.SecureOn)){
                Surface(color=BG,modifier=Modifier.fillMaxSize()){
                    Column(Modifier.fillMaxSize().padding(26.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                        Text("Manga Reader",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
                        Text("App locked",color=MUTED,modifier=Modifier.padding(vertical=12.dp))
                        Button(onClick={unlock()},enabled=!prompting){Text("Unlock")}
                        if(authError.isNotBlank())Text(authError,color=ACCENT,modifier=Modifier.padding(top=10.dp))
                    }
                }
            }
        } else {
            UpdateAvailableDialog(updates)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun SettingsScreen(back:()->Unit,clearHistory:()->Unit,disconnect:(()->Unit)?=null){
    val settings=LocalReaderSettings.current
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var note by remember{mutableStateOf("")}
    var clear by remember{mutableStateOf(false)}
    var forgetKey by remember{mutableStateOf(false)}
    if(forgetKey && disconnect!=null)AlertDialog(
        onDismissRequest={forgetKey=false},
        title={Text("Disconnect API?")},
        text={Text("Your saved API key will be removed from this device. You'll need to enter a key again to reconnect. Favorites and reading history are kept.")},
        confirmButton={TextButton(onClick={forgetKey=false;disconnect()}){Text("Disconnect & forget")}},
        dismissButton={TextButton(onClick={forgetKey=false}){Text("Cancel")}}
    )
    BackHandler(onBack=back)
    if(clear) AlertDialog(onDismissRequest={clear=false},title={Text("Clear reading history?")},text={Text("Saved reading positions are also removed. Your favorites are kept.")},confirmButton={TextButton(onClick={clear=false;clearHistory();listOf("reader_library","reader_live").forEach{name->
            val historyPrefs=ctx.getSharedPreferences(name,Context.MODE_PRIVATE)
            val editor=historyPrefs.edit().remove("history")
            historyPrefs.all.keys.filter{it.startsWith("page_")||it.startsWith("position_")}.forEach{editor.remove(it)}
            editor.apply()
        };note="History cleared."}){Text("Clear")}},dismissButton={TextButton(onClick={clear=false}){Text("Cancel")}})
    Scaffold(containerColor=BG,topBar={TopAppBar(title={Text("Settings",fontWeight=FontWeight.Bold)},navigationIcon={IconButton(onClick=back){Icon(Icons.Filled.ArrowBack,"Back")}})}){p->
        Column(Modifier.padding(p).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            SettingsGroup("Appearance"){
                Text("Gallery layout",fontSize=MaterialTheme.typography.bodyMedium.fontSize)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    FilterChip(selected=settings.columns==2,onClick={settings.columns=2;settings.save()},label={Text("Comfortable · 2")})
                    FilterChip(selected=settings.columns==4,onClick={settings.columns=4;settings.save()},label={Text("Compact · 4")})
                }
                ToggleSetting("Show manga titles",settings.showTitles){settings.showTitles=it;settings.save()}
                ToggleSetting("Show page count",settings.showPages){settings.showPages=it;settings.save()}
            }
            SettingsGroup("Reader"){
                ToggleSetting("Start with controls hidden",settings.immersive){settings.immersive=it;settings.save()}
                ToggleSetting("Keep screen awake",settings.awake){settings.awake=it;settings.save()}
                ToggleSetting("Auto-hide reading controls",settings.autoHide){settings.autoHide=it;settings.save()}
                Text("Reading direction")
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    FilterChip(settings.rtl,{settings.rtl=true;settings.save()},label={Text("Right to left")})
                    FilterChip(!settings.rtl,{settings.rtl=false;settings.save()},label={Text("Left to right")})
                }
                Text("Default reading mode")
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    FilterChip(!settings.vertical,{settings.vertical=false;settings.save()},label={Text("Swipe")})
                    FilterChip(settings.vertical,{settings.vertical=true;settings.save()},label={Text("Vertical scroll")})
                }
            }
            SettingsGroup("Privacy"){
                ToggleSetting("Save reading history",settings.saveHistory){settings.saveHistory=it;settings.save()}
                ToggleSetting("Protect app previews and screenshots",settings.protectPreviews){settings.protectPreviews=it;settings.save()}
                ToggleSetting("Device PIN or biometric lock",settings.deviceLock){enabled->
                    if(!enabled||BiometricManager.from(ctx).canAuthenticate(authenticators)==BiometricManager.BIOMETRIC_SUCCESS){settings.deviceLock=enabled;settings.save();note=""}
                    else note="Set up a supported screen lock or biometric in Android settings first."
                }
                OutlinedButton(onClick={clear=true},modifier=Modifier.fillMaxWidth()){Text("Clear reading history")}
                OutlinedButton(onClick={scope.launch{
                    note=try{ctx.imageLoader.memoryCache?.clear();withContext(Dispatchers.IO){ctx.imageLoader.diskCache?.clear()};"Image cache cleared."}catch(_:Exception){"Could not clear image cache."}
                }},modifier=Modifier.fillMaxWidth()){Text("Clear image cache")}
                if(note.isNotBlank())Text(note,color=MUTED)
            }
            SettingsGroup("Updates"){ UpdateSettings() }
            if(disconnect!=null)SettingsGroup("API connection"){
                Text("Your API key is stored locally with encryption. The app reconnects automatically when opened.",color=MUTED,style=MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick={forgetKey=true},modifier=Modifier.fillMaxWidth()){Text("Disconnect & forget API key")}
            }
        }
    }
}
@Composable private fun SettingsGroup(title:String,content:@Composable ColumnScope.()->Unit){
    Surface(color=PANEL,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(title,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
@Composable private fun ToggleSetting(label:String,value:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,modifier=Modifier.weight(1f));Switch(value,onChange)}
}
