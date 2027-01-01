package no.mangareader.app

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private const val BACKUP_LIMIT=4*1024*1024
private const val BACKUP_FORMAT="mangareader-local-backup"
private val appearanceBooleans=setOf("titles","pages","history","rtl","vertical","immersive","awake","auto_hide","auto_updates","volume_paging","trim_margins","tap_zones")
private val tapActionKeys=setOf("tap_left","tap_right")
private val demoSets=setOf("favorites","favorite_tags","blocked_tags")
private val demoStrings=setOf("favorite_order","history")
private val liveArrays=setOf("favorites","history","tag_favorites","blocked_tags")
private fun validId(id:String,live:Boolean)=if(live)id.matches(Regex("net:[1-9][0-9]{0,18}"))&&id.substringAfter(':').toLongOrNull()!=null else id.matches(Regex("[A-Za-z0-9_-]{1,40}"))
private fun validText(value:Any?,max:Int):String {
    require(value is String && value.length<=max && value.none{it.isISOControl()})
    return value
}
private fun validInt(value:Any?,maximum:Int):Int{
    require(value is Number)
    val n=value.toLong()
    require(value.toDouble()==n.toDouble()&&n in 0L..maximum.toLong())
    return n.toInt()
}
private fun validLong(value:Any?):Long{
    require(value is Number)
    val n=value.toLong()
    require(value.toDouble()==n.toDouble()&&n>0)
    return n
}
private fun checkedGalleryRows(array:JSONArray):JSONArray{
    require(array.length()<=10000)
    val seen=mutableSetOf<String>()
    return JSONArray().apply{
        for(i in 0 until array.length()){
            val o=array.getJSONObject(i)
            val id=validText(o.get("id"),32);require(validId(id,true)&&seen.add(id))
            val path=validText(o.get("thumbnail"),4096)
            // The app's existing CDN URL validator is applied again at use.
            val row=JSONObject().put("id",id).put("title",validText(o.get("title"),2048))
                .put("pages",validInt(o.get("pages"),10000)).put("thumbnail",path)
                .put("language",validText(o.opt("language")?:"",100))
            if(o.has("tag_ids")){
                val tags=o.getJSONArray("tag_ids");require(tags.length()<=MAX_SAVED_TAG_IDS)
                row.put("tag_ids",JSONArray((0 until tags.length()).map{validLong(tags.get(it))}.distinct()))
            }
            put(row)
        }
    }
}
private fun checkedTagRows(array:JSONArray):JSONArray{
    require(array.length()<=10000)
    val seen=mutableSetOf<Long>()
    return JSONArray().apply{
        for(i in 0 until array.length()){
            val o=array.getJSONObject(i)
            val id=validLong(o.get("id"));require(seen.add(id))
            val type=validText(o.get("type"),32);require(type.matches(Regex("[a-zA-Z_]+")))
            put(JSONObject().put("id",id).put("type",type).put("name",validText(o.get("name"),256)).put("count",validInt(o.get("count"),Int.MAX_VALUE)))
        }
    }
}
private fun checkedSort(value:Any?):String{
    val name=validText(value,32);require(FavoriteSort.entries.any{it.name==name});return name
}
private fun pref(context:Context,name:String)=context.getSharedPreferences(name,Context.MODE_PRIVATE)
private fun exportBackup(context:Context):String{
    val settings=JSONObject()
    val reader=pref(context,"reader_settings").all
    appearanceBooleans.forEach{k->(reader[k] as? Boolean)?.let{settings.put(k,it)}}
    tapActionKeys.forEach{k->(reader[k] as? String)?.let{settings.put(k,TapAction.parse(it).name)}}
    settings.put("columns",(reader["columns"] as? Int ?: 2).coerceIn(1,4))
    val demo=JSONObject()
    val library=pref(context,"reader_library").all
    demoSets.forEach{k->demo.put(k,JSONArray((library[k] as? Set<*>)?.filterIsInstance<String>()?:emptyList<String>()))}
    demoStrings.forEach{k->demo.put(k,library[k] as? String ?: "")}
    demo.put("favorite_sort",library["favorite_sort"] as? String ?: "RECENT")
    val demoPositions=JSONObject()
    library.forEach{(k,v)->if(k.startsWith("page_")&&v is Int)demoPositions.put(k.removePrefix("page_"),v)}
    demo.put("positions",demoPositions)
    val live=JSONObject()
    val data=pref(context,"reader_live").all
    liveArrays.forEach{k->live.put(k,JSONArray(data[k] as? String ?: "[]"))}
    live.put("favorite_sort",data["favorite_sort"] as? String ?: "RECENT")
    val livePositions=JSONObject()
    data.forEach{(k,v)->if(k.startsWith("position_")&&v is Int)livePositions.put(k.removePrefix("position_"),v)}
    live.put("positions",livePositions)
    val extras=parseExtras(JSONObject(pref(context,EXTRAS_PREF).getString(EXTRAS_KEY,extrasJson(ExtrasData()).toString())!!))
    return JSONObject().put("format",BACKUP_FORMAT).put("version",1).put("settings",settings).put("demo",demo).put("live",live).put("extras",extrasJson(extras)).toString()
}
private fun validatedPositions(obj:JSONObject,live:Boolean):Map<String,Int>{
    require(obj.length()<=20000)
    return obj.keys().asSequence().associateWith{id->require(validId(id,live));validInt(obj.get(id),10000)}
}
private fun restorePreferenceSnapshot(store:SharedPreferences,snapshot:Map<String,*>):Boolean{
    val editor=store.edit().clear()
    snapshot.forEach{(k,v)->when(v){
        is String->editor.putString(k,v)
        is Boolean->editor.putBoolean(k,v)
        is Int->editor.putInt(k,v)
        is Long->editor.putLong(k,v)
        is Float->editor.putFloat(k,v)
        is Set<*>->editor.putStringSet(k,v.filterIsInstance<String>().toSet())
        else->Unit
    }}
    return editor.commit()
}
private fun restoreBackup(context:Context,text:String){
    val root=JSONObject(text)
    require(root.getString("format")==BACKUP_FORMAT&&root.getInt("version")==1)
    val settings=root.getJSONObject("settings")
    val demo=root.getJSONObject("demo")
    val live=root.getJSONObject("live")
    // Validate all values before touching any prefs. Ignore unknown fields, never
    // read or modify credential, app-lock, token or arbitrary preference namespaces.
    val booleans=appearanceBooleans.filter{settings.has(it)}.associateWith{k->val v=settings.get(k);require(v is Boolean);v}
    val actions=tapActionKeys.filter{settings.has(it)}.associateWith{k->val v=settings.getString(k);require(TapAction.entries.any{it.name==v});v}
    val columns=validInt(settings.get("columns"),4);require(columns>=1)
    val incomingExtras=if(root.has("extras")){
        val incoming=root.getJSONObject("extras")
        val parsed=parseExtras(incoming)
        // Old backups did not know about collections; keep newer local collections intact.
        if(incoming.has("collections"))parsed else parsed.copy(collections=parseExtras(JSONObject(pref(context,EXTRAS_PREF).getString(EXTRAS_KEY,extrasJson(ExtrasData()).toString())!!)).collections)
    }else null
    if(incomingExtras!=null)parseExtras(extrasJson(incomingExtras))
    val safeDemoSets=demoSets.associateWith{k->
        val a=demo.getJSONArray(k);require(a.length()<=10000)
        (0 until a.length()).map{validText(a.get(it),256)}.also{if(k=="favorites")require(it.all{id->validId(id,false)})}.toSet()
    }
    val cleanDemoFavorites=cleanFavoriteTags(safeDemoSets.getValue("favorite_tags").toList(),safeDemoSets.getValue("blocked_tags").toList()){it}.toSet()
    val safeDemoStrings=demoStrings.associateWith{k->
        val s=validText(demo.get(k),200000);require(s.split(",").filter{it.isNotBlank()}.all{id->validId(id,false)});s
    }
    val demoSort=checkedSort(demo.get("favorite_sort"))
    val liveSort=checkedSort(live.get("favorite_sort"))
    val dp=validatedPositions(demo.getJSONObject("positions"),false)
    val lp=validatedPositions(live.getJSONObject("positions"),true)
    val safeLive=liveArrays.associateWith{k->val a=live.getJSONArray(k);(if(k=="favorites"||k=="history")checkedGalleryRows(a)else checkedTagRows(a)).toString()}
    fun tagRows(json:String):List<JSONObject>{val a=JSONArray(json);return (0 until a.length()).map{a.getJSONObject(it)}}
    val cleanLiveFavorites=JSONArray(cleanFavoriteTags(tagRows(safeLive.getValue("tag_favorites")),tagRows(safeLive.getValue("blocked_tags"))){it.getLong("id")}).toString()
    val rp=pref(context,"reader_settings").edit().putInt("columns",columns)
    booleans.forEach{(k,v)->rp.putBoolean(k,v)}
    actions.forEach{(k,v)->rp.putString(k,v)}
    val demoPrefs=pref(context,"reader_library")
    val de=demoPrefs.edit().putString("favorite_sort",demoSort)
    demoPrefs.all.keys.filter{it.startsWith("page_")}.forEach{de.remove(it)}
    safeDemoSets.forEach{(k,v)->de.putStringSet(k,if(k=="favorite_tags")cleanDemoFavorites else v)}
    safeDemoStrings.forEach{(k,v)->de.putString(k,v)}
    dp.forEach{(k,v)->de.putInt("page_"+k,v)}
    val livePrefs=pref(context,"reader_live")
    val le=livePrefs.edit().putString("favorite_sort",liveSort).remove("sync_enabled").remove("sync_baseline").remove("sync_last").remove("sync_account").remove("sync_pending_removals")
    livePrefs.all.keys.filter{it.startsWith("position_")}.forEach{le.remove(it)}
    safeLive.forEach{(k,v)->le.putString(k,if(k=="tag_favorites")cleanLiveFavorites else v)}
    lp.forEach{(k,v)->le.putInt("position_"+k,v)}
    val writes=mutableListOf(pref(context,"reader_settings") to rp,demoPrefs to de,livePrefs to le)
    if(incomingExtras!=null){
        val store=pref(context,EXTRAS_PREF)
        writes.add(store to store.edit().putString(EXTRAS_KEY,extrasJson(incomingExtras).toString()))
    }
    // Validation precedes every commit. If a commit fails, restore the in-memory
    // pre-import snapshot of every attempted store, including the failed one.
    val snapshots=writes.map{(store,_)->store.all.toMap()}
    var attempted=0
    try{
        writes.forEach{(_,editor)->attempted++;check(editor.commit()){"Storage write failed"}}
    }catch(e:Exception){
        val restored=writes.take(attempted).indices.map{i->runCatching{restorePreferenceSnapshot(writes[i].first,snapshots[i])}.getOrDefault(false)}.all{it}
        if(!restored)throw IllegalStateException("Storage write and recovery failed",e)
        throw e
    }
}

@Composable internal fun BackupSettings(onBusyChange:(Boolean)->Unit={}){
    val context=LocalContext.current
    val activity=context as? FragmentActivity
    val scope=rememberCoroutineScope()
    var busy by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("")}
    var confirmImport by remember{mutableStateOf(false)}
    val active=LocalMediaActive.current
    val access=LocalBackupAccess.current
    suspend fun awaitAccess(){snapshotFlow{access.allowed}.first{it}}
    LaunchedEffect(active){if(!active)confirmImport=false}
    val exportLauncher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri:Uri?->
        if(uri!=null){
            busy=true;onBusyChange(true)
            scope.launch{
                try{
                    awaitAccess()
                    val bytes=withContext(Dispatchers.IO){exportBackup(context).toByteArray(Charsets.UTF_8).also{require(it.size<=BACKUP_LIMIT)}}
                    awaitAccess()
                    withContext(Dispatchers.IO){
                        context.contentResolver.openOutputStream(uri,"wt")?.use{it.write(bytes)}?:error("File unavailable")
                    }
                    awaitAccess()
                    note="Backup exported."
                }catch(e:CancellationException){throw e}catch(_:Exception){note="Could not export backup."}finally{busy=false;onBusyChange(false)}
            }
        }
    }
    val importLauncher=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
        if(uri!=null){
            busy=true;onBusyChange(true)
            scope.launch{
                try{
                    awaitAccess()
                    val text=withContext(Dispatchers.IO){context.contentResolver.openInputStream(uri)?.use{it.readBoundedUtf8(BACKUP_LIMIT)}?:error("File unavailable")}
                    awaitAccess()
                    withContext(Dispatchers.IO){restoreBackup(context,text)}
                    awaitAccess()
                    note="Backup restored. Reopening app…"
                    activity?.recreate()
                }catch(e:CancellationException){throw e}catch(_:Exception){note="Backup could not be restored. Check the file format and available storage."}finally{busy=false;onBusyChange(false)}
            }
        }
    }
    SettingsHero(Icons.Outlined.Save,"Your library","Private local backups")
    Text("Back up favorites, tags and creators, collections, bookmarks, hidden hentai, history and display settings. The file contains private reading data; keep it somewhere trusted. API keys and app-lock settings are never exported.",color=MUTED,style=MaterialTheme.typography.bodySmall)
    VelvetAction("Export backup",{exportLauncher.launch("nReader-backup.json")},Modifier.fillMaxWidth(),Icons.Outlined.FileUpload,primary=true,enabled=!busy)
    HorizontalDivider(color=LINE)
    SettingsAction("Import backup",{confirmImport=true},Modifier.fillMaxWidth(),Icons.Outlined.FileDownload,enabled=!busy)
    if(busy&&!access.allowed)Text("Waiting for app unlock…",color=MUTED,style=MaterialTheme.typography.bodySmall)
    if(note.isNotBlank())Text(note,color=MUTED,style=MaterialTheme.typography.bodySmall)
    if(confirmImport&&active)VelvetConfirmation(onDismissRequest={confirmImport=false},title={Text("Import backup?")},
        text={Text("This replaces your current favorites, tags, history and display settings, including collections, bookmarks and hidden hentai if the backup contains them. Older backups preserve registers they do not contain. Your API key and lock settings are kept. Account sync is disabled until you enable it again. Export your current data first if you want to keep it.")},
        confirmButton={ConfirmAction("Choose file",{confirmImport=false;importLauncher.launch(arrayOf("application/json","text/plain","application/octet-stream"))})},
        dismissButton={TextButton(onClick={confirmImport=false}){Text("Cancel")}})
}
