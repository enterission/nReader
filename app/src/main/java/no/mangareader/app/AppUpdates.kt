package no.mangareader.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class AppRelease(val tag: String, val changes: String, val url: String, val hasApk: Boolean)
internal sealed interface UpdateResult {
    data object Idle : UpdateResult
    data object Checking : UpdateResult
    data object Latest : UpdateResult
    data object Unconfigured : UpdateResult
    data class Available(val release: AppRelease) : UpdateResult
    data class Failed(val message: String) : UpdateResult
}

/** A failed refresh never invalidates an already validated release notice. */
internal fun retainedRelease(previous:AppRelease?,checked:UpdateResult):AppRelease?=when(checked){
    is UpdateResult.Available->checked.release
    UpdateResult.Latest,UpdateResult.Unconfigured->null
    else->previous
}

/** Independent, unauthenticated GitHub client. No gallery/search/session data is read or forwarded. */
internal object GitHubUpdates {
    suspend fun check(repo: String, installed: String): UpdateResult = withContext(Dispatchers.IO) {
        val endpoint = ReleasePolicy.apiUrl(repo) ?: return@withContext UpdateResult.Unconfigured
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 10000
            connection.readTimeout = 12000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "nReader-UpdateChecker")
            val status = connection.responseCode
            if (status == 404) return@withContext UpdateResult.Failed("No published stable release was found. Check the repository.")
            if (status == 403 || status == 429) return@withContext UpdateResult.Failed("GitHub is limiting requests. Try again later.")
            if (status != 200) return@withContext UpdateResult.Failed("Update check failed (HTTP $status).")
            if (connection.contentType?.contains("json", ignoreCase = true) != true)
                return@withContext UpdateResult.Failed("Invalid release response.")
            val release = JSONObject(connection.inputStream.use { it.readBoundedUtf8(1024 * 1024) })
            val tag = release.optString("tag_name")
            if (release.optBoolean("draft", true) || release.optBoolean("prerelease", true) ||
                !ReleasePolicy.validTag(tag) || !ReleasePolicy.validTag(installed))
                return@withContext UpdateResult.Failed("No supported stable release was found.")
            if (!ReleasePolicy.isNewer(installed, tag)) return@withContext UpdateResult.Latest
            val url = ReleasePolicy.releaseUrl(repo, tag)
                ?: return@withContext UpdateResult.Failed("Invalid release tag.")
            val assets = release.optJSONArray("assets")
            val hasApk = assets != null && (0 until assets.length()).any {
                val asset = assets.optJSONObject(it)
                asset != null && ReleasePolicy.validApkAsset(asset.optString("name"),asset.optString("state"),asset.optLong("size"))
            }
            // Display as plain text only; never execute release markup or follow release-supplied links.
            UpdateResult.Available(AppRelease(tag, release.optString("body").take(16000), url, hasApk))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            UpdateResult.Failed("Could not check for updates. Try again later.")
        } finally {
            connection.disconnect()
        }
    }
}

internal class AppUpdateController(context: Context, private val scope: CoroutineScope) {
    private val prefs = context.getSharedPreferences("reader_updates", Context.MODE_PRIVATE)
    val configured = ReleasePolicy.validRepository(BuildConfig.UPDATE_REPOSITORY)
    private fun cachedResult():UpdateResult{
        if(!configured)return UpdateResult.Unconfigured
        if(prefs.getString("cached_repo",null)!=BuildConfig.UPDATE_REPOSITORY)return UpdateResult.Idle
        val tag=prefs.getString("cached_tag",null)?:return UpdateResult.Idle
        if(!ReleasePolicy.isNewer(BuildConfig.VERSION_NAME,tag))return UpdateResult.Idle
        val url=ReleasePolicy.releaseUrl(BuildConfig.UPDATE_REPOSITORY,tag)?:return UpdateResult.Idle
        return UpdateResult.Available(AppRelease(tag,prefs.getString("cached_changes","").orEmpty().take(16000),url,prefs.getBoolean("cached_apk",false)))
    }
    var result by mutableStateOf<UpdateResult>(cachedResult())
        private set
    var available by mutableStateOf((result as? UpdateResult.Available)?.release)
        private set
    var showDialog by mutableStateOf(false)
    fun check(automatic: Boolean = false) {
        if (!configured || result == UpdateResult.Checking) return
        val now = System.currentTimeMillis()
        val last = prefs.getLong("last_auto_attempt", 0L)
        if (automatic && now >= last && now - last < 24L * 60 * 60 * 1000 && last != 0L) return
        // Manual requests also count toward the 24-hour automatic cooldown.
        prefs.edit().putLong("last_auto_attempt", now).apply()
        result = UpdateResult.Checking
        scope.launch {
            result = try {
                GitHubUpdates.check(BuildConfig.UPDATE_REPOSITORY, BuildConfig.VERSION_NAME)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UpdateResult.Failed("Could not check for updates. Try again later.")
            }
            val checked=result
            available=retainedRelease(available,checked)
            when(checked){
                is UpdateResult.Available->{
                    prefs.edit().putString("cached_repo",BuildConfig.UPDATE_REPOSITORY)
                        .putString("cached_tag",checked.release.tag).putString("cached_changes",checked.release.changes)
                        .putBoolean("cached_apk",checked.release.hasApk).apply()
                    showDialog=true
                }
                UpdateResult.Latest->{showDialog=false;prefs.edit().remove("cached_repo").remove("cached_tag").remove("cached_changes").remove("cached_apk").apply()}
                else->Unit
            }
        }
    }
}
internal val LocalAppUpdates = staticCompositionLocalOf<AppUpdateController> { error("AppUpdateController missing") }

@Composable internal fun UpdateSettings() {
    val updates = LocalAppUpdates.current
    val settings = LocalReaderSettings.current
    val result=updates.result
    val (icon,status,tint)=when(result){
        UpdateResult.Latest->Triple(Icons.Outlined.CheckCircle,"You're up to date",VELVET_GREEN)
        is UpdateResult.Available->Triple(Icons.Outlined.Download,"Version "+result.release.tag.removePrefix("v")+" available",VELVET_GREEN)
        UpdateResult.Checking->Triple(Icons.Outlined.Sync,"Checking for updates…",ACCENT)
        UpdateResult.Unconfigured->Triple(Icons.Outlined.Info,"Update source not configured",MUTED)
        is UpdateResult.Failed->Triple(Icons.Outlined.Info,result.message,MUTED)
        UpdateResult.Idle->Triple(Icons.Outlined.Info,"Not checked yet",MUTED)
    }
    SettingsHero(icon,"v"+BuildConfig.VERSION_NAME,status,tint)
    VelvetAction("Check for updates",{updates.check()},Modifier.fillMaxWidth(),icon=Icons.Outlined.Sync,primary=true,
        enabled=updates.configured&&result!=UpdateResult.Checking)
    updates.available?.let{release->
        if(result !is UpdateResult.Available)Text("Version ${release.tag.removePrefix("v")} available · last confirmed",color=VELVET_GREEN,style=MaterialTheme.typography.bodySmall)
        SettingsAction("What's new",{updates.showDialog=true},Modifier.fillMaxWidth(),Icons.Outlined.Info)
    }
    HorizontalDivider(color=LINE)
    VelvetSwitch("Check automatically",settings.autoUpdates,enabled=updates.configured){settings.autoUpdates=it;settings.save()}
    Text("At most once a day when the app opens. Checks use GitHub without your API key.", color=MUTED,style=MaterialTheme.typography.bodySmall)
}

@Composable internal fun UpdateAvailableDialog(controller: AppUpdateController) {
    val release = controller.available ?: return
    if (!controller.showDialog) return
    val ctx = LocalContext.current
    var openError by remember(release.url) { mutableStateOf(false) }
    VelvetConfirmation(
        onDismissRequest = { controller.showDialog = false },
        title = { Text("Update available") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("v${BuildConfig.VERSION_NAME} → ${release.tag}", color = ACCENT, fontWeight = FontWeight.SemiBold)
                Text("What's new", fontWeight = FontWeight.SemiBold)
                Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    Text(release.changes.ifBlank { "No release notes provided." }, style = MaterialTheme.typography.bodyMedium)
                }
                Text(if (release.hasApk) "Opens the official GitHub release. Download ${ReleasePolicy.APK_ASSET_NAME} there and confirm installation in Android. If Android rejects an update, do not uninstall the existing app to bypass that check."
                    else "This release has no published Android APK yet.", color = MUTED, style = MaterialTheme.typography.bodySmall)
                if (openError) Text("No browser could open the release.", color = ACCENT)
            }
        },
        confirmButton = {
            ConfirmAction(if(release.hasApk)"Download update" else "View release",{
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.url)).addCategory(Intent.CATEGORY_BROWSABLE))
                    controller.showDialog = false
                } catch (_: Exception) { openError = true }
            })
        },
        dismissButton = { TextButton(onClick={controller.showDialog=false}){Text("Later")} }
    )
}
