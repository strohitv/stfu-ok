package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.YouTubeInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** PS2 P8: a video or playlist given as an id or as a link (old W16 knew only v= and list=). */
class YouTubeInputTest {

    @Test
    fun aVideoIsAnIdOrAWatchShortOrShortsLink() {
        val id = "dQw4w9WgXcQ"
        assertEquals(id, YouTubeInput.videoId(id))
        assertEquals(id, YouTubeInput.videoId(" $id "))
        assertEquals(id, YouTubeInput.videoId("https://www.youtube.com/watch?v=$id&t=42s"))
        assertEquals(id, YouTubeInput.videoId("https://youtube.com/watch?feature=share&v=$id"))
        assertEquals(id, YouTubeInput.videoId("https://youtu.be/$id?si=abc"))
        assertEquals(id, YouTubeInput.videoId("https://www.youtube.com/shorts/$id"))
        assertNull(YouTubeInput.videoId(""))
        assertNull(YouTubeInput.videoId("https://www.youtube.com/watch?list=PL123"))
        assertNull(YouTubeInput.videoId("https://example.com/watch?v=$id"))
        assertNull(YouTubeInput.videoId("not an id"))
    }

    @Test
    fun aPlaylistIsAnIdOrALinkWithList() {
        val id = "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf"
        assertEquals(id, YouTubeInput.playlistId(id))
        assertEquals(id, YouTubeInput.playlistId("https://www.youtube.com/playlist?list=$id"))
        assertEquals(id, YouTubeInput.playlistId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=$id&index=2"))
        assertNull(YouTubeInput.playlistId(""))
        assertNull(YouTubeInput.playlistId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(YouTubeInput.playlistId("https://example.com/playlist?list=$id"))
        assertNull(YouTubeInput.playlistId("no id here"))
    }
}
