package no.mangareader.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged

internal data class TransferState(
    val token:Long=0L,val progress:OfflineProgress?=null,val id:String?=null,val note:String="",val completion:Long=0L,val completedEntry:OfflineEntry?=null
)
internal data class TransferSummary(val token:Long,val activeId:String?,val id:String?,val note:String,val completion:Long,val completedEntry:OfflineEntry?)
internal fun TransferState.summary()=TransferSummary(token,progress?.id,id,note,completion,completedEntry)
internal data class TransferRequest(val token:Long,val detail:ApiDetail)

/** Activity-independent in-process controller. Only the service owns the actual job.
 * All methods are called on Android's main thread. No gallery metadata in intents or notifications. */
internal object OfflineTransfer{
    private val mutable=MutableStateFlow(TransferState())
    val state=mutable.asStateFlow()
    // Only the small progress widget observes every page; the rest of the UI observes
    // semantic transitions instead of repeatedly reprocessing the whole library.
    val summary=state.map{it.summary()}.distinctUntilChanged()
    fun currentSummary()=mutable.value.summary()
    private var request:TransferRequest?=null
    private var cancelAction:(()->Unit)?=null
    private var cancelled=false
    fun start(context:Context,detail:ApiDetail):Boolean{
        if(mutable.value.progress!=null)return false
        val token=mutable.value.token+1
        request=TransferRequest(token,detail);cancelled=false;cancelAction=null
        mutable.value=mutable.value.copy(token=token,progress=OfflineProgress(detail.gallery.id,0,detail.gallery.pages),id=detail.gallery.id,note="")
        return try{
            ContextCompat.startForegroundService(context.applicationContext,Intent(context,OfflineTransferService::class.java))
            true
        }catch(_:Exception){
            finish(token,"Could not start background download. Try again while the app is open.",null)
            false
        }
    }
    fun take():TransferRequest?=request.also{request=null}
    fun attach(token:Long,action:()->Unit){
        if(mutable.value.token==token){cancelAction=action;if(cancelled)action()}
    }
    fun cancel(){
        if(mutable.value.progress==null)return
        cancelled=true;cancelAction?.invoke()
    }
    fun wasCancelled(token:Long)=mutable.value.token==token&&cancelled
    fun progress(token:Long,done:Int,total:Int){
        val old=mutable.value
        if(old.token==token&&old.progress!=null)mutable.value=old.copy(progress=OfflineProgress(old.progress.id,done,total))
    }
    fun finish(token:Long,note:String,completed:OfflineEntry?){
        val old=mutable.value
        if(old.token!=token)return
        request=null;cancelAction=null;cancelled=false
        mutable.value=old.copy(progress=null,note=note,completion=if(completed!=null)old.completion+1 else old.completion,completedEntry=completed?.asIndex()?:old.completedEntry)
    }
}

class OfflineTransferService:Service(){
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var job:Job?=null
    private var wakeLock:PowerManager.WakeLock?=null
    override fun onBind(intent:Intent?):IBinder?=null

    private fun ensureChannel(){
        val manager=requireNotNull(getSystemService(NotificationManager::class.java))
        manager.createNotificationChannel(NotificationChannel("private_downloads","Background downloads",NotificationManager.IMPORTANCE_LOW).apply{
            description="Generic nReader download status";setShowBadge(false);lockscreenVisibility=Notification.VISIBILITY_SECRET
        })
    }
    private fun notification(done:Int=0,total:Int=0):Notification{
        val launch=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this,"private_downloads")
            .setSmallIcon(R.drawable.ic_stat_download).setContentTitle("nReader").setContentText(if(total>0)"Downloading · ${done.coerceIn(0,total)}/$total" else "Downloading…")
            .setProgress(total.coerceAtLeast(0),done.coerceIn(0,total.coerceAtLeast(0)),total<=0)
            .setVisibility(Notification.VISIBILITY_SECRET).setOngoing(true).setOnlyAlertOnce(true)
            .setContentIntent(launch).build()
    }

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(job?.isActive==true)return START_NOT_STICKY
        val request=OfflineTransfer.take()
        try{
            ensureChannel()
            val info=notification(0,request?.detail?.gallery?.pages?:0)
            if(Build.VERSION.SDK_INT>=29)startForeground(408,info,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else startForeground(408,info)
        }catch(_:Exception){
            request?.let{OfflineTransfer.finish(it.token,"Could not show a background download service. Try again.",null)}
            stopSelfResult(startId);return START_NOT_STICKY
        }
        if(request==null){stopForeground(STOP_FOREGROUND_REMOVE);stopSelfResult(startId);return START_NOT_STICKY}
        val downloads=OfflineDownloads(applicationContext)
        job=scope.launch(start=CoroutineStart.LAZY){
            var note="Download paused. Tap Download again to resume."
            var completed:OfflineEntry?=null
            try{
                currentCoroutineContext().ensureActive()
                val pm=requireNotNull(getSystemService(PowerManager::class.java))
                wakeLock=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"nReader:privateDownload").apply{
                    setReferenceCounted(false);acquire(6L*60*60*1000)
                }
                completed=downloads.download(request.detail){done,total->
                    OfflineTransfer.progress(request.token,done,total)
                    // Replace the same private, silent foreground notification; no title or ID.
                    runCatching{getSystemService(NotificationManager::class.java)?.notify(408,notification(done,total))}
                }
                note="Available offline."
            }catch(_:CancellationException){
                if(OfflineTransfer.wasCancelled(request.token)){
                    // A deliberate cancel discards the prefix; interruption/OS timeout preserves it.
                    withContext(NonCancellable){runCatching{downloads.discardPartial(request.detail.gallery.id)}}
                    note="Download cancelled."
                }
            }catch(e:Exception){
                note=(e as? OfflineFailure)?.message?:"Download interrupted. Tap Download again to resume."
            }finally{
                releaseWakeLock()
                OfflineTransfer.finish(request.token,note,completed)
                stopForeground(STOP_FOREGROUND_REMOVE);stopSelfResult(startId)
            }
        }
        // A lazy job cancelled before execution would skip its finally block. Start first.
        job?.start()
        OfflineTransfer.attach(request.token){job?.cancel()}
        return START_NOT_STICKY
    }

    private fun releaseWakeLock(){wakeLock?.let{if(it.isHeld)it.release()};wakeLock=null}
    override fun onTimeout(startId:Int,fgsType:Int){
        job?.cancel();stopSelf()
    }
    override fun onDestroy(){
        job?.cancel();releaseWakeLock();scope.cancel()
        super.onDestroy()
    }
}
