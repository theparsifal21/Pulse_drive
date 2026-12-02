package com.pulsedrive.app
import android.content.ComponentName
import android.content.Context
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
class SpotifyListener:NotificationListenerService()
object SpotifyControls {
 fun command(c:Context,action:Int):Boolean=runCatching {
  val manager=c.getSystemService(MediaSessionManager::class.java)
  val session=manager.getActiveSessions(ComponentName(c,SpotifyListener::class.java)).firstOrNull{it.packageName=="com.spotify.music"} ?: return false
  val controls=session.transportControls
  when(action){0->controls.skipToPrevious();1->if(session.playbackState?.state==PlaybackState.STATE_PLAYING)controls.pause()else controls.play();2->controls.skipToNext()}
  true
 }.getOrDefault(false)
}
