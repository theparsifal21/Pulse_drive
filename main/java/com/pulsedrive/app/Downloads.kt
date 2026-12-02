package com.pulsedrive.app
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.work.*
import java.io.File
import java.util.concurrent.TimeUnit

fun validAudioUrl(value:String):Boolean {val u=runCatching{java.net.URI(value)}.getOrNull() ?: return false;return u.scheme.equals("https",true) && !u.host.isNullOrBlank() && u.path.orEmpty().substringAfterLast('.').lowercase() in setOf("mp3","flac","wav","aac","m4a","ogg","opus")}
class Downloads(private val c:Context){private val dm=c.getSystemService(DownloadManager::class.java);private val dao=LibraryDb.get(c).dao()
 suspend fun start(s:Song,url:String,wifi:Boolean){require(s.downloadId<0 || status(s)=="Failed"){"Cancel the existing download first"};require(validAudioUrl(url)){"Use a direct HTTPS audio file URL"};val ext=Uri.parse(url).lastPathSegment!!.substringAfterLast('.');val req=DownloadManager.Request(Uri.parse(url)).setTitle(s.title).setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setAllowedOverMetered(!wifi).setAllowedOverRoaming(false).setDestinationInExternalFilesDir(c,Environment.DIRECTORY_MUSIC,"${s.id}-${System.currentTimeMillis()}.$ext");if(wifi)req.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI);if(s.downloadId>=0)dm.remove(s.downloadId);val id=dm.enqueue(req);dao.put(s.copy(downloadId=id,downloadUrl=url)); schedule(c)}
 suspend fun cancel(s:Song){val managed=if(s.downloadId>=0)dm.getUriForDownloadedFile(s.downloadId)?.toString() else null;if(s.downloadId>=0)dm.remove(s.downloadId);dao.put(s.copy(downloadId=-1,uri=if(s.uri==managed)"" else s.uri))}
 fun status(s:Song):String{if(s.downloadId<0)return if(s.uri.isBlank())"Not downloaded" else "Available";return dm.query(DownloadManager.Query().setFilterById(s.downloadId))?.use{if(!it.moveToFirst())"Failed" else when(it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))){DownloadManager.STATUS_PENDING->"Queued";DownloadManager.STATUS_PAUSED->"Waiting";DownloadManager.STATUS_RUNNING->{val total=it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));val n=it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));"Downloading ${if(total>0)n*100/total else 0}%"};DownloadManager.STATUS_SUCCESSFUL->if(s.uri==dm.getUriForDownloadedFile(s.downloadId)?.toString())"Downloaded" else "Validating";else->"Failed"}} ?: "Failed"}
 suspend fun reconcile():Boolean{var pending=false;for(s in dao.all().filter{it.downloadId>=0}){dm.query(DownloadManager.Query().setFilterById(s.downloadId))?.use{if(it.moveToFirst())when(it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))){DownloadManager.STATUS_SUCCESSFUL->{val uri=dm.getUriForDownloadedFile(s.downloadId);if(uri!=null && s.uri!=uri.toString()){val m=metadata(c,uri);if(m!=null)dao.put(s.copy(uri=uri.toString(),duration=m.duration,artwork=m.artwork,size=m.size,format=m.format))else{dm.remove(s.downloadId);dao.put(s.copy(downloadId=-1))}}};DownloadManager.STATUS_FAILED->Unit;else->pending=true}}};return pending}
 companion object{fun schedule(c:Context){WorkManager.getInstance(c).enqueueUniqueWork("downloads",ExistingWorkPolicy.KEEP,OneTimeWorkRequestBuilder<DownloadWorker>().setBackoffCriteria(BackoffPolicy.LINEAR,15,TimeUnit.SECONDS).build())}}
}
class DownloadWorker(c:Context,p:WorkerParameters):CoroutineWorker(c,p){override suspend fun doWork()=if(Downloads(applicationContext).reconcile())Result.retry() else Result.success()}
