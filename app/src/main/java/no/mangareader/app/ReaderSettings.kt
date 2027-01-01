package no.mangareader.app

import android.content.Context
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import android.os.SystemClock
import android.os.Build
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalDensity

internal class ReaderSettings(context:Context) {
    private val prefs=context.getSharedPreferences("reader_settings",Context.MODE_PRIVATE)
    private val newInstall=prefs.all.isEmpty()&&listOf("reader_credentials","reader_library","reader_live","reader_updates").all{context.getSharedPreferences(it,Context.MODE_PRIVATE).all.isEmpty()}
    var columns by mutableIntStateOf(prefs.getInt("columns",2).coerceIn(1,4))
    var showTitles by mutableStateOf(prefs.getBoolean("titles",true))
    var showPages by mutableStateOf(prefs.getBoolean("pages",true))
    var saveHistory by mutableStateOf(prefs.getBoolean("history",true))
    var rtl by mutableStateOf(prefs.getBoolean("rtl",newInstall))
    var vertical by mutableStateOf(prefs.getBoolean("vertical",false))
    var immersive by mutableStateOf(prefs.getBoolean("immersive",true))
    var awake by mutableStateOf(prefs.getBoolean("awake",true))
    var autoHide by mutableStateOf(prefs.getBoolean("auto_hide",true))
    var volumePaging by mutableStateOf(prefs.getBoolean("volume_paging",false))
    var trimMargins by mutableStateOf(prefs.getBoolean("trim_margins",false))
    var tapZones by mutableStateOf(prefs.getBoolean("tap_zones",false))
    var tapLeft by mutableStateOf(TapAction.parse(prefs.getString("tap_left",null)))
    var tapRight by mutableStateOf(TapAction.parse(prefs.getString("tap_right",null)))
    var autoUpdates by mutableStateOf(prefs.getBoolean("auto_updates",true))
    var showCounter by mutableStateOf(prefs.getBoolean("show_counter",true))
    // New installs only: opt in by default if the exact Android authentication
    // mechanism is available. An upgrade never overwrites an existing choice.
    private val canLock=runCatching{BiometricManager.from(context).canAuthenticate(authenticators)==BiometricManager.BIOMETRIC_SUCCESS}.getOrDefault(false)
    var deviceLock by mutableStateOf(prefs.getBoolean("lock",newInstall&&canLock))
    init {
        if(!prefs.contains("lock")||!prefs.contains("rtl"))prefs.edit().apply{
            if(!prefs.contains("lock"))putBoolean("lock",deviceLock)
            if(!prefs.contains("rtl"))putBoolean("rtl",rtl)
        }.apply()
    }
    var hideAppPreviews by mutableStateOf(prefs.getBoolean("hide_app_previews",true))
    var lockDelay by mutableIntStateOf(validLockDelay(prefs.getInt("lock_delay",5)))
    fun save(){prefs.edit().putInt("columns",columns).putBoolean("titles",showTitles).putBoolean("pages",showPages)
        .putBoolean("history",saveHistory).putBoolean("rtl",rtl).putBoolean("vertical",vertical).putBoolean("immersive",immersive)
        .putBoolean("awake",awake).putBoolean("auto_hide",autoHide).remove("protect").putBoolean("lock",deviceLock).putInt("lock_delay",lockDelay).putBoolean("hide_app_previews",hideAppPreviews).putBoolean("auto_updates",autoUpdates).putBoolean("show_counter",showCounter).putBoolean("volume_paging",volumePaging).putBoolean("trim_margins",trimMargins).putBoolean("tap_zones",tapZones).putString("tap_left",tapLeft.name).putString("tap_right",tapRight.name).apply()}
}
internal val LocalReaderSettings=staticCompositionLocalOf<ReaderSettings>{error("ReaderSettings missing")}
internal val LocalAppLocked=staticCompositionLocalOf{false}
internal class BackupAccess {
    var resumed by mutableStateOf(false)
    var locked by mutableStateOf(true)
    val allowed get()=resumed&&!locked
}
internal val LocalBackupAccess=staticCompositionLocalOf<BackupAccess>{error("Backup access missing")}
private val authenticators=BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable internal fun AppEntry(){
    val ctx=LocalContext.current
    val settings=remember{ReaderSettings(ctx)}
    // The optional counter loads only when a counter surface is opened.
    val privateCounter=remember(ctx.applicationContext){PrivateCounter(ctx.applicationContext)}
    var loadedExtras by remember(ctx.applicationContext){mutableStateOf<LibraryExtras?>(null)}
    LaunchedEffect(ctx.applicationContext){
        loadedExtras=withContext(Dispatchers.IO){LibraryExtras(ctx.applicationContext)}
    }
    val activity=ctx as? FragmentActivity
    val updateScope=rememberCoroutineScope()
    val updates=remember{AppUpdateController(ctx.applicationContext,updateScope)}
    var credentialScreen by remember{mutableStateOf(true)}
    var locked by remember{mutableStateOf(settings.deviceLock)}
    var authError by remember{mutableStateOf("")}
    var prompting by remember{mutableStateOf(false)}
    var foregroundEntry by remember{mutableIntStateOf(0)}
    var foreground by remember{mutableStateOf(true)}
    val backupAccess=remember{BackupAccess()}
    var stoppedAt by remember{mutableStateOf<Long?>(null)}
    val keyboard=LocalSoftwareKeyboardController.current
    val focusManager=LocalFocusManager.current
    LaunchedEffect(locked,settings.deviceLock){
        if(locked&&settings.deviceLock){keyboard?.hide();focusManager.clearFocus(force=true)}
    }
    fun unlock(){
        if(activity==null || prompting)return
        if(BiometricManager.from(ctx).canAuthenticate(authenticators)!=BiometricManager.BIOMETRIC_SUCCESS){authError="Set up a screen lock or biometric in Android settings.";return}
        prompting=true;authError=""
        val prompt=BiometricPrompt(activity,ContextCompat.getMainExecutor(ctx),object:BiometricPrompt.AuthenticationCallback(){
            override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){prompting=false;locked=false;backupAccess.locked=false;stoppedAt=null;authError=""}
            override fun onAuthenticationError(errorCode:Int,errString:CharSequence){prompting=false;authError=errString.toString()}
            override fun onAuthenticationFailed(){authError="Not recognized. Try again."}
        })
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Unlock nReader")
            .setSubtitle("Use your device's screen lock or biometric").setAllowedAuthenticators(authenticators).build())
    }
    DisposableEffect(activity){
        backupAccess.locked=locked&&settings.deviceLock
        val observer=LifecycleEventObserver{_,event->
            when(event){
                Lifecycle.Event.ON_PAUSE -> {backupAccess.resumed=false}
                Lifecycle.Event.ON_RESUME -> {backupAccess.locked=locked&&settings.deviceLock;backupAccess.resumed=true}
                Lifecycle.Event.ON_STOP -> {
                    foreground=false;backupAccess.resumed=false;stoppedAt=SystemClock.elapsedRealtime()
                    if(settings.deviceLock&&settings.lockDelay==0){
                        locked=true;backupAccess.locked=true
                        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
                Lifecycle.Event.ON_START -> {
                    foreground=true;foregroundEntry++
                    val away=stoppedAt
                    stoppedAt=null
                    if(settings.deviceLock && away!=null && lockAfterAbsence(away,SystemClock.elapsedRealtime(),settings.lockDelay)){
                        locked=true;backupAccess.locked=true
                        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
                else -> Unit
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose{activity?.lifecycle?.removeObserver(observer)}
    }
    SideEffect{
        backupAccess.locked=locked&&settings.deviceLock
        if(Build.VERSION.SDK_INT>=33)activity?.setRecentsScreenshotEnabled(!settings.hideAppPreviews)
        if(credentialScreen||(locked&&settings.deviceLock))activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    LaunchedEffect(settings.autoUpdates,locked,settings.deviceLock,foregroundEntry,foreground){
        if(foreground&&settings.autoUpdates && (!locked || !settings.deviceLock)){delay(8000);updates.check(automatic=true)}
    }
    val libraryExtras=loadedExtras
    if(libraryExtras==null){StartupSignature(foreground);return}
    CompositionLocalProvider(LocalReaderSettings provides settings, LocalAppUpdates provides updates,LocalPrivateCounter provides privateCounter,LocalLibraryExtras provides libraryExtras){
        // Retain the active session in memory but remove the reader's visual/accessibility
        // content while the full-screen authentication dialog is active.
        val hideReader=locked && settings.deviceLock
        val privacyModifier=if(hideReader) Modifier.alpha(0f).clearAndSetSemantics{} else Modifier
        CompositionLocalProvider(LocalMediaActive provides (foreground&&!hideReader),LocalAppLocked provides hideReader,LocalBackupAccess provides backupAccess){
            Box(Modifier.fillMaxSize().then(privacyModifier)){
                AppContent(onCredentialScreenChanged={credentialScreen=it;if(it)activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)},allowRestore=!hideReader)
            }
        }
        if(hideReader){
            Dialog(onDismissRequest={},properties=DialogProperties(dismissOnBackPress=false,dismissOnClickOutside=false,usePlatformDefaultWidth=false,decorFitsSystemWindows=false,securePolicy=SecureFlagPolicy.SecureOn)){
                Surface(color=BG,modifier=Modifier.fillMaxSize()){
                    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal=26.dp,vertical=16.dp)){
                        val roomy=maxHeight>=480.dp&&LocalDensity.current.fontScale<=1.3f
                        val safeHeight=maxHeight
                        Column(if(roomy)Modifier.fillMaxSize() else Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
                        if(roomy)Spacer(Modifier.weight(.9f)) else Spacer(Modifier.height(14.dp))
                        val appIcon=remember(ctx){
                            ContextCompat.getDrawable(ctx,R.drawable.nreader_lock_signature)?.let{drawable->
                                val bitmap=android.graphics.Bitmap.createBitmap(384,384,android.graphics.Bitmap.Config.ARGB_8888)
                                drawable.setBounds(0,0,384,384)
                                drawable.draw(android.graphics.Canvas(bitmap))
                                bitmap.asImageBitmap()
                            }
                        }
                        if(appIcon!=null)LockSignature(appIcon,roomy,foreground)
                        Spacer(Modifier.height(12.dp))
                        Text("App locked",color=INK,fontWeight=FontWeight.Medium)
                        Text("App lock can be disabled in Settings.",color=MUTED,fontSize=12.sp,lineHeight=16.sp,
                            modifier=Modifier.padding(top=5.dp,bottom=12.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                        if(roomy)Spacer(Modifier.weight(1.1f)) else Spacer(Modifier.height(20.dp))
                        Button(onClick={unlock()},enabled=!prompting,shape=RoundedCornerShape(8.dp),modifier=Modifier.widthIn(max=310.dp).fillMaxWidth().heightIn(min=58.dp)){
                            Icon(Icons.Outlined.Fingerprint,null,modifier=Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Unlock",fontWeight=FontWeight.SemiBold)
                        }
                        Text("Use your biometrics or device PIN",color=MUTED,fontSize=12.sp,modifier=Modifier.padding(top=12.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                        if(authError.isNotBlank())Text(authError,color=ACCENT,modifier=Modifier.padding(top=10.dp))
                        if(roomy)Spacer(Modifier.height(safeHeight*.10f))
                        }
                    }
                }
            }
        } else {
            UpdateAvailableDialog(updates)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun SettingsScreen(back:()->Unit,clearHistory:()->Unit,disconnect:(()->Unit)?=null,syncBusy:Boolean=false,accountSync:(@Composable ()->Unit)?=null,onConnectApi:(()->Unit)?=null,onOfflineDemo:(()->Unit)?=null,onReturnLive:(()->Unit)?=null,connectionNote:String="",counterLive:Boolean=false,
    counterGallery:(CounterEntry)->Gallery?={it.gallery()},onCounterOpen:((Gallery)->Unit)?=null,readingStats:Pair<Int,Int> = 0 to 0,onManageDownloads:(()->Unit)?=null){
    val settings=LocalReaderSettings.current
    val ctx=LocalContext.current
    var note by remember{mutableStateOf("")}
    var clear by remember{mutableStateOf(false)}
    var forgetKey by remember{mutableStateOf(false)}
    var expanded by rememberSaveable{mutableStateOf<String?>(null)}
    val settingsScroll=rememberScrollState()
    LaunchedEffect(expanded){
        expanded=when(expanded){
            "Appearance","Reader"->"Display & reader"
            "Hidden manga"->"Hidden hentai"
            "Reading statistics","Fap counter"->"Statistics"
            "Storage & cache","Backup"->"Data & storage"
            else->expanded
        }
        settingsScroll.scrollTo(0)
    }
    val extras=LocalLibraryExtras.current
    val hiddenCount=extras.data.hidden.count{(offlineId(it.id)!=null)==counterLive}
    var backupBusy by remember{mutableStateOf(false)}
    val privacyScope=rememberCoroutineScope()
    val updates=LocalAppUpdates.current
    val updateAvailable=updates.available!=null
    fun toggle(name:String){if(!syncBusy&&!backupBusy)expanded=if(expanded==name)null else name}
    fun goBack(){if(!syncBusy&&!backupBusy){if(expanded=="Most fapped")expanded="Statistics" else if(expanded!=null)expanded=null else back()}}
    fun visible(name:String)=expanded==null||expanded==name
    if(forgetKey && disconnect!=null)VelvetConfirmation(
        onDismissRequest={forgetKey=false},destructive=true,
        title={Text("Disconnect API?")},
        text={Text("Your saved API key will be removed from this device. You can continue browsing the public catalog. Account sync will be off. Favorites and reading history are kept.")},
        confirmButton={ConfirmAction("Disconnect & forget",{forgetKey=false;disconnect()},destructive=true)},
        dismissButton={TextButton(onClick={forgetKey=false}){Text("Cancel")}}
    )
    BackHandler { goBack() }
    if(clear) VelvetConfirmation(onDismissRequest={clear=false},destructive=true,title={Text("Clear reading history?")},
        text={Text("This removes all saved reading history and positions. Favorites, bookmarks, collections, downloads, counter and image cache are kept.")},
        confirmButton={ConfirmAction("Clear",{clear=false;backupBusy=true
            privacyScope.launch{
                try{
                    val success=withContext(Dispatchers.IO){
                        listOf("reader_library","reader_live").map{name->
                            val historyPrefs=ctx.getSharedPreferences(name,Context.MODE_PRIVATE)
                            val editor=historyPrefs.edit().remove("history")
                            historyPrefs.all.keys.filter{it.startsWith("page_")||it.startsWith("position_")}.forEach{editor.remove(it)}
                            editor.commit()
                        }.all{it}
                    }
                    clearHistory()
                    note=if(success)"History cleared." else "Could not confirm all history was cleared. Please try again."
                }finally{backupBusy=false}
            }
        },destructive=true)},dismissButton={TextButton(onClick={clear=false}){Text("Cancel")}})
    Scaffold(containerColor=BG,topBar={Column{
        CompactBackHeader(expanded?:"Settings",{goBack()},enabled=!syncBusy&&!backupBusy)
        if(expanded!=null)HorizontalDivider(color=LINE)
    }}){p->
        Box(Modifier.padding(p).fillMaxSize()){
        Column(Modifier.fillMaxSize().verticalScroll(settingsScroll)
            .padding(horizontal=if(expanded==null)10.dp else 18.dp)
            .padding(top=if(expanded==null)6.dp else 22.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            if(syncBusy){
                SettingsGroup("Connection & sync",Icons.Outlined.Sync,"Synchronizing favorites",true,{},enabled=false){accountSync?.invoke()}
                return@Column
            }
            SettingsGroup("Display & reader",Icons.Outlined.GridView,"Gallery layout, reading mode and controls",expanded=="Display & reader",{toggle("Display & reader")},visible=visible("Display & reader"),enabled=!backupBusy){
                SettingsSectionLabel("Gallery layout")
                GalleryLayoutChoices(settings.columns){settings.columns=it;settings.save()}
                HorizontalDivider(color=LINE)
                VelvetSwitch("Show titles",settings.showTitles){settings.showTitles=it;settings.save()}
                VelvetSwitch("Show page count",settings.showPages){settings.showPages=it;settings.save()}
                HorizontalDivider(color=LINE)
                SettingsSectionLabel("Reading controls")
                VelvetSwitch("Start with controls hidden",settings.immersive){settings.immersive=it;settings.save()}
                VelvetSwitch("Keep screen awake",settings.awake){settings.awake=it;settings.save()}
                VelvetSwitch("Auto-hide reading controls",settings.autoHide){settings.autoHide=it;settings.save()}
                VelvetSwitch("Volume buttons turn pages",settings.volumePaging){settings.volumePaging=it;settings.save()}
                if(settings.volumePaging)Text("Volume up: previous page. Volume down: next page. Only while reading.",fontSize=12.sp,color=MUTED)
                VelvetSwitch("Trim white margins",settings.trimMargins){settings.trimMargins=it;settings.save()}
                VelvetSwitch("Tap zones",settings.tapZones){settings.tapZones=it;settings.save()}
                if(settings.tapZones){
                    TapZoneChoice("Left zone",settings.tapLeft){settings.tapLeft=it;settings.save()}
                    TapZoneChoice("Right zone",settings.tapRight){settings.tapRight=it;settings.save()}
                    Text("Center: show or hide controls. Double-tap still zooms.",fontSize=12.sp,color=MUTED)
                }
                HorizontalDivider(color=LINE)
                SettingsSectionLabel("Default reading mode")
                ReaderModeChoices(listOf("Swipe","Scroll"),listOf(Icons.Outlined.Swipe,Icons.Outlined.ViewDay),if(settings.vertical)1 else 0){settings.vertical=it==1;settings.save()}
                if(!settings.vertical){
                    HorizontalDivider(color=LINE)
                    SettingsSectionLabel("Reading direction")
                    ReaderModeChoices(listOf("LTR","RTL"),listOf(Icons.Outlined.ArrowBack,Icons.Outlined.ArrowForward),if(settings.rtl)1 else 0){settings.rtl=it==1;settings.save()}
                    Text("LTR: left to right. RTL: right to left.",fontSize=12.sp,color=MUTED)
                }
            }
            SettingsGroup("Privacy",Icons.Outlined.Security,"App lock, screen privacy and reading history",expanded=="Privacy",{toggle("Privacy")},visible=visible("Privacy"),enabled=!backupBusy){
                SettingsHero(Icons.Outlined.Security,"App lock","Protect access to nReader")
                VelvetSwitch("Device PIN or biometric lock",settings.deviceLock){enabled->
                    if(!enabled||BiometricManager.from(ctx).canAuthenticate(authenticators)==BiometricManager.BIOMETRIC_SUCCESS){settings.deviceLock=enabled;settings.save();note=""}
                    else note="Set up a supported screen lock or biometric in Android settings first."
                }
                if(settings.deviceLock){
                    Text("Auto-lock delay",fontSize=12.sp,color=MUTED)
                    val selected=LOCK_DELAYS.indexOf(settings.lockDelay)
                    SettingsChoices(listOf("Immediately","5 s","15 s"),selected){settings.lockDelay=LOCK_DELAYS[it];settings.save()}
                    SettingsChoices(listOf("30 s","1 min","5 min"),selected-3){settings.lockDelay=LOCK_DELAYS[it+3];settings.save()}
                }
                HorizontalDivider(color=LINE)
                SettingsSectionLabel("Screen privacy")
                VelvetSwitch("Hide app previews",settings.hideAppPreviews,enabled=Build.VERSION.SDK_INT>=33,
                    description=if(Build.VERSION.SDK_INT>=33)"Hide content in recent apps. Screenshots and recordings remain unchanged." else "Available on Android 13 and later."){settings.hideAppPreviews=it;settings.save()}
                HorizontalDivider(color=LINE)
                SettingsSectionLabel("Reading history")
                VelvetSwitch("Save reading history",settings.saveHistory,description="Turning this off stops new history and progress. Existing data is kept."){settings.saveHistory=it;settings.save()}
                SettingsAction("Clear reading history",{clear=true},Modifier.fillMaxWidth(),Icons.Outlined.History,destructive=true)
                if(note.isNotBlank())Text(note,color=MUTED,fontSize=12.sp)
            }
            SettingsGroup("Hidden hentai",Icons.Outlined.VisibilityOff,"$hiddenCount hidden",expanded=="Hidden hentai",{toggle("Hidden hentai")},visible=visible("Hidden hentai"),enabled=!backupBusy){HiddenGalleryList(counterLive)}
            SettingsGroup("Data & storage",Icons.Outlined.Storage,"Downloads, cache and backup",expanded=="Data & storage",{toggle("Data & storage")},visible=visible("Data & storage"),enabled=!backupBusy){
                StorageCachePanel(onManageDownloads)
                HorizontalDivider(color=LINE,modifier=Modifier.padding(vertical=8.dp))
                SettingsSectionLabel("Backup")
                BackupSettings{backupBusy=it}
            }
            SettingsGroup("Statistics",Icons.Outlined.BarChart,"Reading activity and personal counter",expanded=="Statistics",{toggle("Statistics")},visible=visible("Statistics"),enabled=!backupBusy){
                SettingsSectionLabel("Reading statistics")
                Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                        Text(readingStats.first.toString(),color=ACCENT,fontSize=28.sp,fontWeight=FontWeight.Bold)
                        Text("Hentai started",color=MUTED,fontSize=12.sp)
                    }
                    Box(Modifier.width(1.dp).height(42.dp).background(LINE))
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                        Text(readingStats.second.toString(),color=INK,fontSize=28.sp,fontWeight=FontWeight.Bold)
                        Text("Completed",color=MUTED,fontSize=12.sp)
                    }
                }
                Text("Based on retained reading history on this device. Clearing history resets these statistics.",color=MUTED,fontSize=12.sp)
                HorizontalDivider(color=LINE,modifier=Modifier.padding(vertical=8.dp))
                SettingsSectionLabel("Fap counter")
                CounterOverview(counterLive,counterGallery,onCounterOpen,false,{expanded="Most fapped"})
            }
            if(disconnect!=null||onConnectApi!=null)SettingsGroup("Connection & sync",Icons.Outlined.Key,if(disconnect!=null)"API key saved" else if(onReturnLive!=null)"Offline demo" else "API not connected",expanded=="Connection & sync",{toggle("Connection & sync")},visible=visible("Connection & sync"),enabled=!backupBusy){
                if(disconnect!=null){
                    SettingsHero(Icons.Outlined.Key,"API key saved","Account connection",ACCENT)
                    Text("Your API key is stored locally with encryption. It is used automatically when opened; account access depends on the provider.",color=MUTED,style=MaterialTheme.typography.bodySmall)
                    if(accountSync!=null){HorizontalDivider(color=LINE);accountSync();HorizontalDivider(color=LINE)}
                    SettingsAction("Disconnect & forget API key",{forgetKey=true},Modifier.fillMaxWidth(),Icons.Outlined.KeyOff,destructive=true)
                }else if(onConnectApi!=null){
                    SettingsHero(Icons.Outlined.Link,"Connect your account","API key not connected")
                    VelvetAction("Connect API key",onConnectApi,Modifier.fillMaxWidth(),icon=Icons.Outlined.Key,primary=true)
                    HorizontalDivider(color=LINE)
                    SettingsSectionLabel("Favorite synchronization")
                    Text(if(onReturnLive!=null)"Return to live browsing or connect your own API key." else "Connect your nhentai.net API key to sync favorites with your account. You can continue using nReader without connecting an account.",color=MUTED,style=MaterialTheme.typography.bodySmall)
                }
                if(connectionNote.isNotBlank())Text(connectionNote,color=ACCENT,style=MaterialTheme.typography.bodySmall)
                if(onReturnLive!=null)SettingsAction("Return to live browsing",onReturnLive,Modifier.fillMaxWidth())
                if(BuildConfig.DEBUG&&onOfflineDemo!=null)SettingsAction("Offline demo",onOfflineDemo,Modifier.fillMaxWidth())
            }
            if(expanded=="Most fapped")CounterOverview(counterLive,counterGallery,onCounterOpen,true,{})
            SettingsGroup("Updates",Icons.Outlined.Download,if(updateAvailable)"New version available" else "Version ${BuildConfig.VERSION_NAME}",expanded=="Updates",{toggle("Updates")},status=updateAvailable,visible=visible("Updates"),enabled=!backupBusy){UpdateSettings()}
        }
        }
    }
}
@Composable internal fun FavoriteSyncSettings(enabled:Boolean,busy:Boolean,note:String,last:Long,onToggle:(Boolean)->Unit,onSync:()->Unit,onCancel:()->Unit){
    var confirm by remember{mutableStateOf(false)}
    VelvetSwitch("Sync favorites",enabled,enabled=!busy,description="Synchronize with your nhentai account"){if(it)confirm=true else onToggle(false)}
    if(enabled){
        Text(if(last==0L)"Not synchronized yet" else "Last sync · "+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date(last)),color=MUTED,style=MaterialTheme.typography.bodySmall)
        if(note.isNotBlank())Text(note,color=if(busy)MUTED else ACCENT,style=MaterialTheme.typography.bodySmall)
        if(busy){LinearProgressIndicator(Modifier.fillMaxWidth());SettingsAction("Cancel sync",onCancel,Modifier.fillMaxWidth())}
        else SettingsAction("Sync now",onSync,Modifier.fillMaxWidth(),Icons.Outlined.Sync,accent=true)
        Text("Manual sync. First sync combines both lists; later syncs apply additions and removals. History stays on this device.",color=MUTED,style=MaterialTheme.typography.bodySmall)
    }
    if(confirm)VelvetConfirmation(onDismissRequest={confirm=false},title={Text("Sync favorites?")},
        text={Text("Sync now will send local favorite IDs to your nhentai account and import account favorites. The first sync preserves both lists. Later syncs mirror changes in either direction, including removals. Your reading history and progress remain local.")},
        confirmButton={ConfirmAction("Enable",{confirm=false;onToggle(true)})},
        dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
}

@Composable internal fun SettingsHero(icon:ImageVector,headline:String,subtitle:String,tint:Color=ACCENT){
    Column(Modifier.fillMaxWidth().padding(top=8.dp,bottom=12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){
        Icon(icon,null,tint=tint,modifier=Modifier.size(42.dp))
        Text(headline,color=INK,fontSize=24.sp,fontWeight=FontWeight.SemiBold,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        Text(subtitle,color=MUTED,fontSize=13.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
    }
}
@Composable internal fun SettingsSectionLabel(label:String){
    Text(label,color=ACCENT,fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.padding(top=4.dp,bottom=2.dp))
}
@Composable private fun ReaderModeChoices(labels:List<String>,icons:List<ImageVector>,selected:Int,onSelect:(Int)->Unit){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        labels.forEachIndexed{i,label->
            val active=i==selected
            Column(Modifier.weight(1f).heightIn(min=72.dp).clip(VELVET_RADIUS)
                .background(if(active)Color(0xFF261D2A)else Color.Transparent)
                .selectable(active,role=Role.RadioButton,onClick={onSelect(i)}).padding(8.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                Icon(icons[i],null,tint=if(active)ACCENT else MUTED,modifier=Modifier.size(24.dp))
                Text(label,color=if(active)ACCENT else MUTED,fontSize=12.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                Box(Modifier.width(28.dp).height(2.dp).background(if(active)ACCENT else Color.Transparent))
            }
        }
    }
}

@Composable private fun SettingsGroup(title:String,icon:ImageVector,subtitle:String,expanded:Boolean,onToggle:()->Unit,
    status:Boolean=false,enabled:Boolean=true,visible:Boolean=true,content:@Composable ColumnScope.()->Unit){
    if(!visible)return
    if(expanded){
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
    }else{
        Row(Modifier.fillMaxWidth().heightIn(min=60.dp).clip(VELVET_RADIUS)
            .clickable(enabled=enabled,role=Role.Button,onClick=onToggle).padding(horizontal=6.dp,vertical=9.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)){
            Icon(icon,null,tint=ACCENT,modifier=Modifier.size(21.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                Text(title,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
                Text(subtitle,fontSize=11.sp,color=if(status)VELVET_GREEN else MUTED)
            }
            if(status)Icon(Icons.Outlined.ArrowCircleDown,"New update available",tint=VELVET_GREEN,modifier=Modifier.size(20.dp))
            Icon(Icons.Outlined.ChevronRight,null,tint=MUTED,modifier=Modifier.size(20.dp))
        }
        HorizontalDivider(color=LINE)
    }
}

@Composable private fun GalleryLayoutChoices(value:Int,onChange:(Int)->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        (1..4).chunked(2).forEach{row->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                row.forEach{n->
                    val selected=n==value
                    Column(Modifier.weight(1f).heightIn(min=136.dp).clip(VELVET_RADIUS).background(if(selected)ACTIVE else BG)
                        .border(1.dp,if(selected)VELVET_ACCENT_BORDER else LINE,VELVET_RADIUS)
                        .selectable(selected,onClick={onChange(n)},role=Role.RadioButton).padding(10.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){
                        repeat(2){
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                                repeat(n){Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(3.dp))
                                    .background(if(selected)Color(0xFF654055) else Color(0xFF352631)))}
                            }
                        }
                        Text("$n ${if(n==1)"column" else "columns"}",fontSize=12.sp,color=if(selected)ACCENT else INK,fontWeight=FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable private fun SettingsChoices(labels:List<String>,selected:Int,onClick:(Int)->Unit){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val count=if(labels.size>3&&(maxWidth<310.dp||LocalDensity.current.fontScale>1.2f))3 else labels.size
        Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
            labels.indices.chunked(count).forEach{row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    row.forEach{i->
                        Box(Modifier.weight(1f).heightIn(min=44.dp).clip(VELVET_RADIUS)
                            .selectable(i==selected,onClick={onClick(i)},role=Role.RadioButton).padding(horizontal=2.dp),
                            contentAlignment=Alignment.Center){
                            Text(labels[i],color=if(i==selected)ACCENT else MUTED,fontSize=12.sp,fontWeight=if(i==selected)FontWeight.SemiBold else FontWeight.Normal)
                            if(i==selected)Box(Modifier.align(Alignment.BottomCenter).padding(bottom=4.dp).fillMaxWidth(.58f).height(2.dp).clip(RoundedCornerShape(1.dp)).background(ACCENT))
                        }
                    }
                }
            }
        }
    }
}


@Composable private fun LockSignature(image:ImageBitmap,roomy:Boolean,foreground:Boolean){
    val glow=remember{Animatable(.54f)}
    val context=LocalContext.current
    val animate=foreground&&runCatching{android.provider.Settings.Global.getFloat(context.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f}.getOrDefault(true)
    LaunchedEffect(animate){
        if(animate){while(true){glow.animateTo(.75f,tween(2800,easing=FastOutSlowInEasing));glow.animateTo(.36f,tween(2800,easing=FastOutSlowInEasing))}}
        else glow.snapTo(.54f)
    }
    Box(Modifier.size(if(roomy)184.dp else 142.dp),contentAlignment=Alignment.Center){
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()){
            val a=glow.value
            drawCircle(brush=Brush.radialGradient(0f to Color(0xFF9B466D).copy(alpha=a),.38f to Color(0xFF843656).copy(alpha=a*.78f),.78f to Color(0xFF6C294B).copy(alpha=a*.22f),1f to Color.Transparent,center=center,radius=size.minDimension*.50f))
        }
        Image(image,"nReader",modifier=Modifier.size(if(roomy)148.dp else 116.dp))
    }
}


// Soft Pulse: the original vector book, never the wordmark, supplies the expanding outline.
private const val STARTUP_BOOK_PATH="M29,35 C38,32.8 47,39 54,48.5 C61,38.5 73,34.5 78.5,27.5 L78.5,69.5 C68.5,68.1 60.5,73.1 54,80.5 C47.5,73.1 39.5,68.1 29,69.5 Z M35,46 C42.5,46.3 49,50.8 53,57.0 L53,77.0 C48,68.8 40.3,65.5 35,65.5 Z M72.5,45.5 C65.1,46.7 59.2,51 55,57 L55,77 C60.1,68.9 66.7,65.5 72.5,65.5 Z M23.5,41.5 Q25.8,39.7 27.5,40.5 L27.5,73 C37,71.2 47,75 51.5,80 C42.5,76.2 32,77.3 23.5,80.5 Z M80.2,40.5 Q82,40 84.5,41.5 L84.5,80.5 C76,77.3 65.5,76.2 56.5,80 C61,75 71,71.2 80.2,73 Z"
private val StartupOut=CubicBezierEasing(0f,0f,.58f,1f)
private val StartupGlowEase=CubicBezierEasing(.42f,0f,.58f,1f)
private fun startupEase(from:Float,to:Float,t:Float)=from+(to-from)*t.coerceIn(0f,1f)

/** Shown only while cold-start data is loading; no timer gates navigation. */
@Composable internal fun StartupSignature(foreground:Boolean=true){
    val context=LocalContext.current
    val phase=remember{Animatable(.12f)}
    val bookPath=remember{PathParser().parsePathString(STARTUP_BOOK_PATH).toPath()}
    val animate=foreground&&runCatching{android.provider.Settings.Global.getFloat(context.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f}.getOrDefault(true)
    LaunchedEffect(animate){
        if(animate){
            // Begin on the visible first beat, then continue at one pulse per two seconds.
            phase.snapTo(.12f)
            phase.animateTo(1f,tween(1760,easing=LinearEasing))
            while(true){phase.snapTo(0f);phase.animateTo(1f,tween(2000,easing=LinearEasing))}
        }else phase.snapTo(.65f)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(BG).padding(20.dp),contentAlignment=Alignment.Center){
        val size=minOf(240.dp,maxWidth,maxHeight)
        Box(Modifier.size(size),contentAlignment=Alignment.Center){
            // Cache radial brush and vector path; phase is read only in drawing, not composition.
            Box(Modifier.matchParentSize().drawWithCache{
                val glow=Brush.radialGradient(0f to Color(0xFFBA568D).copy(alpha=.48f),.45f to Color(0xFF963B75).copy(alpha=.25f),1f to Color.Transparent,center=Offset(this.size.width/2f,this.size.height/2f),radius=this.size.minDimension*.5f)
                onDrawBehind{
                    val p=phase.value
                    val envelope=if(p<=.12f)StartupGlowEase.transform(p/.12f)else if(p<.65f)1f-StartupGlowEase.transform((p-.12f)/.53f)else 0f
                    val opacity=if(animate)startupEase(.42f,1f,envelope)else .65f
                    val expansion=if(animate)startupEase(.89f,1.03f,envelope)else 1f
                    withTransform({scale(expansion,expansion,center)}){drawCircle(glow,radius=this.size.minDimension*.5f,alpha=opacity)}
                }
            })
            if(animate)androidx.compose.foundation.Canvas(Modifier.size(size*.81f)){
                val p=phase.value
                if(p<.65f){
                    val rise=p<=.12f
                    val t=StartupOut.transform(if(rise)p/.12f else (p-.12f)/.53f)
                    val opacity=if(rise)startupEase(0f,.85f,t)else startupEase(.85f,0f,t)
                    val expansion=if(rise)startupEase(1f,1.045f,t)else startupEase(1.045f,1.23f,t)
                    val sx=this.size.width/108f;val sy=this.size.height/108f
                    withTransform({
                        scale(sx,sy,Offset.Zero)
                        scale(expansion,expansion,Offset(54f,40f))
                        translate(2.7f,-12f)
                        scale(.95f,.95f,Offset.Zero)
                    }){
                        val pink=Color(0xFFE69ABD)
                        // Three soft concentric strokes approximate the preview feather
                        // without expensive per-frame blur or offscreen bitmap allocation.
                        drawPath(bookPath,pink.copy(alpha=opacity*.14f),style=Stroke(width=2.8f,join=StrokeJoin.Round))
                        drawPath(bookPath,pink.copy(alpha=opacity*.28f),style=Stroke(width=1.8f,join=StrokeJoin.Round))
                        drawPath(bookPath,pink.copy(alpha=opacity*.54f),style=Stroke(width=.9f,join=StrokeJoin.Round))
                    }
                }
            }
            Image(androidx.compose.ui.res.painterResource(R.drawable.nreader_lock_signature),"nReader",modifier=Modifier.size(size*.81f))
        }
    }
}

@Composable private fun TapZoneChoice(label:String,value:TapAction,onChange:(TapAction)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Text(label,color=INK,fontSize=13.sp,modifier=Modifier.weight(1f))
        VelvetSelect(value,TapAction.entries.toList(),{it.label},onChange,icon=Icons.Outlined.TouchApp,modifier=Modifier.widthIn(max=200.dp))
    }
}
