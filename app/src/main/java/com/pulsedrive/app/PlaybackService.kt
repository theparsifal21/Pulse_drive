package com.pulsedrive.app
import android.app.PendingIntent
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.flow.first
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.*

class PlaybackService:MediaSessionService(){
 private var session:MediaSession?=null
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
 private val power=object:BroadcastReceiver(){override fun onReceive(context:Context?,intent:Intent?){val action=intent?.action;scope.launch{val prefs=this@PlaybackService.prefs.data.first();val p=session?.player ?: return@launch;when(action){Intent.ACTION_POWER_CONNECTED->if(prefs[booleanPreferencesKey("auto_resume")]==true && p.mediaItemCount>0)p.play();Intent.ACTION_POWER_DISCONNECTED->if(prefs[booleanPreferencesKey("auto_pause")]!=false){p.pause();save()}}}}}
 override fun onCreate(){super.onCreate(); val player=ExoPlayer.Builder(this).build().apply{setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true);setHandleAudioBecomingNoisy(true)}
 session=MediaSession.Builder(this,player).setSessionActivity(PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
 player.addListener(object:Player.Listener{override fun onMediaItemTransition(mediaItem:androidx.media3.common.MediaItem?,reason:Int){val id=mediaItem?.mediaId ?: return;scope.launch(Dispatchers.IO){val d=LibraryDb.get(this@PlaybackService).dao();d.get(id)?.let{d.put(it.copy(played=System.currentTimeMillis(),playCount=it.playCount+1))}}}})
 ContextCompat.registerReceiver(this,power,IntentFilter().apply{addAction(Intent.ACTION_POWER_CONNECTED);addAction(Intent.ACTION_POWER_DISCONNECTED)},ContextCompat.RECEIVER_EXPORTED)
 scope.launch{while(isActive){save();delay(3000)}} }
 private fun save(){val p=session?.player ?: return; if(p.mediaItemCount==0)return;getSharedPreferences("session",MODE_PRIVATE).edit().putString("id",p.currentMediaItem?.mediaId).putLong("position",p.currentPosition).putString("queue",(0 until p.mediaItemCount).joinToString(","){p.getMediaItemAt(it).mediaId}).apply()}
 override fun onGetSession(controllerInfo:MediaSession.ControllerInfo)=session
 override fun onDestroy(){unregisterReceiver(power);save();scope.cancel();session?.run{player.release();release()};session=null;super.onDestroy()}
}
