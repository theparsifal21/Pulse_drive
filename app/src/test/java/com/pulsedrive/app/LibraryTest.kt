package com.pulsedrive.app
import org.junit.Test
import org.junit.Assert.*
class LibraryTest {
 @Test fun accents(){assertEquals("keson allo",normalize("KÉSŐN ÁLLÓ"))}
 @Test fun duplicates(){assertTrue(matches(Song(title="TRÉFA",artist="BELANO, VINI"),Song(title="Trefa",artist="VINI")));assertFalse(matches(Song(title="SUV",artist="DESH"),Song(title="SUV 2",artist="DESH")))}
 @Test fun urls(){assertTrue(validAudioUrl("https://example.org/song.MP3?token=x"));assertFalse(validAudioUrl("https://example.org/page.html"));assertFalse(validAudioUrl("file:///song.mp3"))}
 @Test fun ocr(){assertEquals(listOf("MOKKA" to "DESH, Young Fly"),parseLines(listOf("Liked Songs","12:45","MOKKA","DESH, Young Fly","Home")))}
}
