package no.mangareader.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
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
            connection.setRequestProperty("User-Agent", "MangaReader-UpdateChecker")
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
                asset != null && asset.optString("name") == "MangaReader.apk" && asset.optString("state") == "uploaded" &&
                    asset.optLong("size") > 0L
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
    var result by mutableStateOf<UpdateResult>(if (configured) UpdateResult.Idle else UpdateResult.Unconfigured)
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
            if (result is UpdateResult.Available) showDialog = true
        }
    }
}
internal val LocalAppUpdates = staticCompositionLocalOf<AppUpdateController> { error("AppUpdateController missing") }

@Composable internal fun UpdateSettings() {
    val updates = LocalAppUpdates.current
    val settings = LocalReaderSettings.current
    Text("Installed version · v${BuildConfig.VERSION_NAME}", color = MUTED)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Check automatically", modifier = Modifier.weight(1f).padding(top = 12.dp))
        Switch(checked = settings.autoUpdates, onCheckedChange = { settings.autoUpdates = it; settings.save() }, enabled = updates.configured)
    }
    Text("At most once a day when the app opens. Checks use GitHub without your API key.", color = MUTED, style = MaterialTheme.typography.bodySmall)
    val result = updates.result
    when (result) {
        UpdateResult.Unconfigured -> Text("Update source not configured in this build.", color = MUTED)
        UpdateResult.Idle -> Text("Not checked yet.", color = MUTED)
        UpdateResult.Checking -> Text("Checking for updates…", color = MUTED)
        UpdateResult.Latest -> Text("You're up to date.", color = MUTED)
        is UpdateResult.Failed -> Text(result.message, color = MUTED)
        is UpdateResult.Available -> {
            Text("Version ${result.release.tag.removePrefix("v")} available", color = ACCENT, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { updates.showDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("What's new") }
        }
    }
    OutlinedButton(onClick = { updates.check() }, enabled = updates.configured && result != UpdateResult.Checking,
        modifier = Modifier.fillMaxWidth()) { Text("Check for updates") }
}

@Composable internal fun UpdateAvailableDialog(controller: AppUpdateController) {
    val result = controller.result as? UpdateResult.Available ?: return
    if (!controller.showDialog) return
    val ctx = LocalContext.current
    val release = result.release
    var openError by remember(release.url) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { controller.showDialog = false },
        title = { Text("Update available") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("v${BuildConfig.VERSION_NAME} → ${release.tag}", color = ACCENT, fontWeight = FontWeight.SemiBold)
                Text("What's new", fontWeight = FontWeight.SemiBold)
                Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    Text(release.changes.ifBlank { "No release notes provided." }, style = MaterialTheme.typography.bodyMedium)
                }
                Text(if (release.hasApk) "Opens the official GitHub release. Download MangaReader.apk there and confirm installation in Android. If Android rejects an update, do not uninstall the existing app to bypass that check."
                    else "This release has no published Android APK yet.", color = MUTED, style = MaterialTheme.typography.bodySmall)
                if (openError) Text("No browser could open the release.", color = ACCENT)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.url)).addCategory(Intent.CATEGORY_BROWSABLE))
                    controller.showDialog = false
                } catch (_: Exception) { openError = true }
            }) { Text(if (release.hasApk) "Download update" else "View release") }
        },
        dismissButton = { TextButton(onClick = { controller.showDialog = false }) { Text("Later") } }
    )
}
