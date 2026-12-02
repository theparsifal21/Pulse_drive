package com.pulsedrive.app

import android.content.Context
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import android.media.MediaMetadataRetriever
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

@Entity data class Song(@PrimaryKey val id:String=UUID.randomUUID().toString(), val title:String, val artist:String="", val album:String="", val uri:String="", val artwork:String="", val duration:Long=0, val favorite:Boolean=false, val added:Long=System.currentTimeMillis(), val played:Long=0, val playCount:Int=0, val downloadUrl:String="", val downloadId:Long=-1, val size:Long=0, val format:String="")
@Entity data class Playlist(@PrimaryKey val name:String)
@Entity(primaryKeys=["name","songId"]) data class PlaylistSong(val name:String,val songId:String)
@Dao interface LibraryDao {
 @Query("SELECT * FROM Song ORDER BY title COLLATE NOCASE") fun observe():Flow<List<Song>>
 @Query("SELECT * FROM Song") suspend fun all():List<Song>
 @Query("SELECT * FROM Song WHERE id=:id") suspend fun get(id:String):Song?
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun put(song:Song)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun seed(song:Song)
 @Query("DELETE FROM Song WHERE id=:id") suspend fun deleteSong(id:String)
 @Query("DELETE FROM PlaylistSong WHERE songId=:id") suspend fun deleteMemberships(id:String)
 @Transaction suspend fun delete(id:String){deleteMemberships(id);deleteSong(id)}
 @Query("SELECT * FROM Playlist ORDER BY name") fun playlists():Flow<List<Playlist>>
 @Query("SELECT * FROM PlaylistSong") fun memberships():Flow<List<PlaylistSong>>
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun playlist(p:Playlist)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun member(p:PlaylistSong)
}
@Database(entities=[Song::class,Playlist::class,PlaylistSong::class],version=1,exportSchema=false)
abstract class LibraryDb:RoomDatabase(){abstract fun dao():LibraryDao
 companion object { @Volatile private var instance:LibraryDb?=null
 fun get(c:Context)=instance ?: synchronized(this){instance ?: Room.databaseBuilder(c.applicationContext,LibraryDb::class.java,"pulse.db").build().also{instance=it}} }
}
fun normalize(s:String)=Normalizer.normalize(s,Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+")," ").trim()
fun matches(a:Song,b:Song):Boolean = normalize(a.title)==normalize(b.title) && (a.artist.isBlank() || b.artist.isBlank() || normalize(a.artist)==normalize(b.artist) || normalize(a.artist).split(" ").intersect(normalize(b.artist).split(" ").toSet()).isNotEmpty())
suspend fun merge(dao:LibraryDao,s:Song){ val old=dao.all().firstOrNull{ (s.uri.isNotBlank() && it.uri==s.uri) || matches(it,s) }; if(old==null) dao.put(s) else if(s.uri.isNotBlank()) dao.put(old.copy(uri=s.uri,album=s.album.ifBlank{old.album},duration=s.duration,artwork=s.artwork.ifBlank{old.artwork},size=s.size,format=s.format)) }
suspend fun seedCatalog(c:Context,dao:LibraryDao){val prefs=c.getSharedPreferences("catalog_seed",Context.MODE_PRIVATE);if(prefs.getBoolean("initialized",false))return;LibraryDb.get(c).withTransaction { val a=JSONArray(c.assets.open("catalog.json").bufferedReader().use{it.readText()}); for(i in 0 until a.length()){val o=a.getJSONObject(i); val s=Song(id=o.getString("id"),title=o.getString("title"),artist=o.getString("artist")); if(dao.all().none{it.id==s.id || matches(it,s)}) dao.seed(s)} };prefs.edit().putBoolean("initialized",true).commit()}
fun metadata(c:Context,u:Uri):Song? { val r=MediaMetadataRetriever(); return try {r.setDataSource(c,u); val duration=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null; if(duration<=0) return null; val title=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: (u.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Audio"); val art=r.embeddedPicture?.let{bytes-> val f=java.io.File(c.cacheDir,"art-${u.toString().hashCode()}.jpg");f.writeBytes(bytes); f.absolutePath}.orEmpty(); Song(title=title,artist=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),album=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty(),uri=u.toString(),artwork=art,duration=duration,format=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty(),size=runCatching{c.contentResolver.openAssetFileDescriptor(u,"r")?.use{it.length} ?: 0}.getOrDefault(0)) }catch(e:Exception){null}finally{runCatching{r.release()}} }
suspend fun scan(c:Context,dao:LibraryDao){for(volume in MediaStore.getExternalVolumeNames(c)){val base=MediaStore.Audio.Media.getContentUri(volume); c.contentResolver.query(base,arrayOf(MediaStore.Audio.Media._ID),null,null,null)?.use{while(it.moveToNext()){ val u=ContentUris.withAppendedId(base,it.getLong(0)); metadata(c,u)?.let{song->merge(dao,song)} }}}}
