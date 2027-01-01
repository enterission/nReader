package no.mangareader.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

// Membership is separate from favorites, downloads and reading progress.
// Only validated relative thumbnail paths and bounded metadata are persisted, never media URLs.
internal data class CollectionGallery(val id:String,val title:String,val path:String,val pages:Int,
    val tagIds:Set<Long>,val names:Set<String>,val palette:Int,val language:String){
    fun gallery(cdn:ApiCdn?)=Gallery(id,title,"",names.toList(),pages,0,0,0,0,0,palette,
        thumbnailUrl=cdn?.url(path,true),thumbnailPath=path,live=offlineId(id)!=null,tagIds=tagIds,language=language)
}
internal data class MangaCollection(val id:String,val name:String,val live:Boolean,val entries:List<CollectionGallery> = emptyList())
internal const val MAX_COLLECTIONS=100
internal const val MAX_COLLECTION_MEMBERS=5000
internal fun collectionSnapshot(g:Gallery):CollectionGallery {
    fun clean(s:String,n:Int)=s.filterNot{it.isISOControl()}.take(n)
    return CollectionGallery(g.id,clean(g.title,2048),if(g.live)clean(g.thumbnailPath,4096)else "",g.pages,
        g.tagIds.takeIf{it.size<=MAX_SAVED_TAG_IDS}?.filter{it>0}?.toSet().orEmpty(),g.tags.map{clean(it,256)}.take(2048).toSet(),g.palette.coerceIn(0,5),clean(g.language,100))
}
internal fun validCollectionGalleryId(id:String,live:Boolean)=if(live)id.matches(Regex("net:[1-9][0-9]{0,18}"))&&id.substringAfter(':').toLongOrNull()!=null else extrasValidId(id)&&offlineId(id)==null
internal fun validCollectionName(name:String)=name.isNotBlank()&&name.length<=80&&name.none{it.isISOControl()}
internal fun applyMembership(rows:List<MangaCollection>,g:CollectionGallery,selected:Set<String>):List<MangaCollection> =
    rows.map{row->
        if(row.live!=(offlineId(g.id)!=null))row
        else{
            val existing=row.entries.firstOrNull{it.id==g.id}
            when{
                row.id in selected&&existing==null->row.copy(entries=listOf(g)+row.entries)
                row.id in selected&&existing!=g->row.copy(entries=row.entries.map{if(it.id==g.id)g else it})
                row.id !in selected&&existing!=null->row.copy(entries=row.entries.filterNot{it.id==g.id})
                else->row
            }
        }
    }

internal fun collectionsJson(rows:List<MangaCollection>)=JSONArray().apply{
    rows.forEach{row->put(JSONObject().put("id",row.id).put("name",row.name).put("live",row.live).put("entries",JSONArray().apply{
        row.entries.forEach{e->put(JSONObject().put("id",e.id).put("title",e.title).put("path",e.path).put("pages",e.pages)
            .put("tagIds",JSONArray(e.tagIds.toList())).put("names",JSONArray(e.names.toList())).put("palette",e.palette).put("language",e.language))}
    }))}
}
internal fun parseCollections(array:JSONArray):List<MangaCollection>{
    require(array.length()<=MAX_COLLECTIONS)
    fun text(o:JSONObject,key:String,max:Int):String{val v=o.get(key);require(v is String&&v.length<=max&&v.none{it.isISOControl()});return v}
    fun number(o:JSONObject,key:String,max:Int):Int{val v=o.get(key);require(v is Number&&v.toDouble()==v.toLong().toDouble()&&v.toLong() in 0L..max.toLong());return v.toInt()}
    var total=0
    val rows=(0 until array.length()).map{i->
        val o=array.getJSONObject(i);val id=text(o,"id",40);require(id.matches(Regex("[a-zA-Z0-9_-]{1,40}")))
        val name=text(o,"name",80);require(validCollectionName(name))
        val live=o.get("live");require(live is Boolean)
        val items=o.getJSONArray("entries");total+=items.length();require(total<=MAX_COLLECTION_MEMBERS)
        val entries=(0 until items.length()).map{j->
            val e=items.getJSONObject(j);val gid=text(e,"id",40);require(validCollectionGalleryId(gid,live))
            val pages=number(e,"pages",10000);require(pages>0)
            val tags=e.getJSONArray("tagIds");val names=e.getJSONArray("names");require(tags.length()<=2048&&names.length()<=2048)
            val ids=(0 until tags.length()).map{k->val v=tags.get(k);require(v is Number&&v.toLong()>0&&v.toDouble()==v.toLong().toDouble());v.toLong()}.toSet()
            val labels=(0 until names.length()).map{k->val v=names.get(k);require(v is String&&v.length<=256&&v.none{it.isISOControl()});v}.toSet()
            CollectionGallery(gid,text(e,"title",2048),text(e,"path",4096),pages,ids,labels,number(e,"palette",5),text(e,"language",100))
        }
        require(entries.distinctBy{it.id}.size==entries.size)
        MangaCollection(id,name,live,entries)
    }
    require(rows.distinctBy{it.id}.size==rows.size&&rows.distinctBy{it.live to it.name.lowercase(java.util.Locale.ROOT)}.size==rows.size)
    return rows
}

@Composable internal fun CollectionNameDialog(initial:String="",title:String,onDismiss:()->Unit,onSave:(String)->Boolean){
    var name by remember{mutableStateOf(initial)}
    var failed by remember{mutableStateOf(false)}
    VelvetConfirmation(onDismissRequest=onDismiss,title={Text(title)},text={
        Column{
            OutlinedTextField(name,{name=it.take(80);failed=false},label={Text("Collection name")},singleLine=true,modifier=Modifier.fillMaxWidth())
            if(failed)Text("Name already used or collection storage is full.",color=MUTED,fontSize=12.sp)
        }
    },confirmButton={TextButton(onClick={if(onSave(name.trim()))onDismiss()else failed=true},enabled=validCollectionName(name.trim())){Text("Save")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable internal fun AddToCollectionDialog(g:Gallery,onDismiss:()->Unit){
    val extras=LocalLibraryExtras.current
    val mediaActive=LocalMediaActive.current
    val rows=extras.data.collections.filter{it.live==g.live}
    var selected by remember(g.id){mutableStateOf(rows.filter{r->r.entries.any{it.id==g.id}}.map{it.id}.toSet())}
    var create by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    VelvetConfirmation(onDismissRequest=onDismiss,title={Text("Add to collection")},text={
        Column{
            LazyColumn(Modifier.fillMaxWidth().heightIn(max=260.dp)){
                items(rows,key={it.id}){row->
                    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(VELVET_RADIUS)
                        .toggleable(row.id in selected,role=Role.Checkbox,onValueChange={selected=if(it)selected+row.id else selected-row.id})
                        .padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Icon(Icons.Outlined.Folder,null,tint=ACCENT)
                        Text(row.name,modifier=Modifier.weight(1f),fontSize=14.sp)
                        Checkbox(row.id in selected,onCheckedChange=null)
                    }
                }
            }
            SettingsAction("New collection",{create=true},Modifier.fillMaxWidth(),Icons.Outlined.Add)
            if(failed)Text("Could not save collection membership.",color=MUTED,fontSize=12.sp)
        }
    },confirmButton={ConfirmAction("Done",{if(extras.setMembership(g,selected)){onDismiss()}else failed=true})},
        dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
    if(create&&mediaActive)CollectionNameDialog(title="New collection",onDismiss={create=false}){name->
        val id=extras.createCollection(name,g.live)
        if(id!=null){selected=selected+id;true}else false
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun CollectionLibrary(live:Boolean,selectedId:String?,onSelect:(String?)->Unit,
    resolve:(CollectionGallery)->Gallery?,favorites:Set<String>,positions:Map<String,Int>,
    onOpen:(Gallery)->Unit,onFavorite:(Gallery)->Unit,onRead:(Gallery)->Unit,onMark:(Gallery,Boolean)->Unit,canShow:((CollectionGallery)->Boolean)?=null){
    val extras=LocalLibraryExtras.current
    val rows=extras.data.collections.filter{it.live==live}
    val chosen=rows.firstOrNull{it.id==selectedId}
    var edit by remember{mutableStateOf(false)}
    var actionId by remember{mutableStateOf<String?>(null)}
    var editId by remember{mutableStateOf<String?>(null)}
    var removeId by remember{mutableStateOf<String?>(null)}
    var create by remember{mutableStateOf(false)}
    var remove by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("")}
    val mediaActive=LocalMediaActive.current
    LaunchedEffect(mediaActive){if(!mediaActive){edit=false;create=false;remove=false;actionId=null;editId=null;removeId=null}}
    if(create&&mediaActive)CollectionNameDialog(title="New collection",onDismiss={create=false}){extras.createCollection(it,live)!=null}
    val action=rows.firstOrNull{it.id==actionId}
    val editing=rows.firstOrNull{it.id==editId}
    val removing=rows.firstOrNull{it.id==removeId}
    if(mediaActive&&action!=null)VelvetConfirmation(onDismissRequest={actionId=null},title={Text(action.name)},text={
        Column{
            VelvetMenuRow("Rename collection",Icons.Outlined.Edit,{editId=action.id;edit=true;actionId=null})
            VelvetMenuRow("Delete collection",Icons.Outlined.DeleteOutline,{removeId=action.id;remove=true;actionId=null},EXCLUDE_COLOR)
        }
    },confirmButton={TextButton(onClick={actionId=null}){Text("Cancel")}},dismissButton={})
    if(edit&&editing!=null&&mediaActive)CollectionNameDialog(initial=editing.name,title="Rename collection",onDismiss={edit=false;editId=null}){extras.renameCollection(editing.id,it)}
    if(remove&&removing!=null&&mediaActive)VelvetConfirmation(onDismissRequest={remove=false;removeId=null},destructive=true,
        title={Text("Delete collection?")},text={Text("Only this collection is removed. Favorites, downloads, other collections and reading progress are kept.")},
        confirmButton={ConfirmAction("Delete",{if(extras.deleteCollection(removing.id)){if(selectedId==removing.id)onSelect(null);note=""}else note="Could not delete collection.";remove=false;removeId=null},true)},
        dismissButton={TextButton(onClick={remove=false;removeId=null}){Text("Cancel")}})
    if(chosen==null){
        Column(Modifier.fillMaxSize().padding(horizontal=10.dp)){
            LazyColumn(Modifier.weight(1f)){
                if(rows.isEmpty())item{Text("No collections yet.",color=MUTED,modifier=Modifier.padding(16.dp))}
                items(rows,key={it.id}){row->
                    val count=remember(row.entries,resolve,canShow){row.entries.count{entry->canShow?.invoke(entry)?: (resolve(entry)!=null)}}
                    Row(Modifier.fillMaxWidth().heightIn(min=60.dp).clip(VELVET_RADIUS).combinedClickable(role=Role.Button,onClick={onSelect(row.id)},onLongClick={actionId=row.id}).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Icon(Icons.Outlined.FolderOpen,null,tint=ACCENT,modifier=Modifier.size(30.dp))
                        Column(Modifier.weight(1f)){Text(row.name,fontWeight=FontWeight.Medium);Text("$count titles",fontSize=12.sp,color=MUTED)}
                        Icon(Icons.Outlined.ChevronRight,null,tint=ACCENT)
                    }
                    HorizontalDivider(color=LINE)
                }
            }
            if(note.isNotBlank())Text(note,color=MUTED,fontSize=12.sp)
            VelvetAction("New collection",{create=true},Modifier.fillMaxWidth().padding(top=6.dp,bottom=8.dp),icon=Icons.Outlined.Add,accent=true,compact=true)
        }
    }else{
        Row(Modifier.fillMaxWidth().padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick={onSelect(null)}){Icon(Icons.Outlined.ArrowBack,"Back to collections")}
            Text(chosen.name,modifier=Modifier.weight(1f),fontWeight=FontWeight.SemiBold,maxLines=2)
            IconButton(onClick={editId=chosen.id;edit=true}){Icon(Icons.Outlined.Edit,"Rename collection",tint=ACCENT)}
            IconButton(onClick={removeId=chosen.id;remove=true}){Icon(Icons.Outlined.DeleteOutline,"Delete collection",tint=MUTED)}
        }
        if(note.isNotBlank())Text(note,color=MUTED,fontSize=12.sp)
        key(chosen.id){
            GalleryGrid(chosen.entries.mapNotNull(resolve),favorites,positions,onOpen,onFavorite,
                "No visible titles in this collection",onRead=onRead,onMark=onMark,layoutInHeader=true,
                onRemoveCollection={g->if(!extras.removeFromCollection(chosen.id,g.id))note="Could not remove title."else note=""})
        }
    }
}
