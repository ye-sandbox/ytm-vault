package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.sync.PlaylistBrowseIdParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaylistBrowseIdParserTest {
    @Test
    fun normalizesPlaylistUrlsAndRawIds() {
        assertNull(PlaylistBrowseIdParser.parsePlaylistBrowseId("   "))
        assertEquals("VLPL12345", PlaylistBrowseIdParser.parsePlaylistBrowseId("VLPL12345"))
        assertEquals("VLPL12345", PlaylistBrowseIdParser.parsePlaylistBrowseId("PL12345"))
        assertEquals(
            "VLPLabcXYZ",
            PlaylistBrowseIdParser.parsePlaylistBrowseId("https://music.youtube.com/playlist?list=PLabcXYZ&si=token"),
        )
        assertEquals(
            "VLOLAK5uy_999",
            PlaylistBrowseIdParser.parsePlaylistBrowseId(
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=OLAK5uy_999#frag",
            ),
        )
        assertEquals("VLLM", PlaylistBrowseIdParser.parsePlaylistBrowseId("LM"))
    }

    @Test
    fun rejectsInvalidPlaylistInputs() {
        assertNull(PlaylistBrowseIdParser.parsePlaylistBrowseId("Istanbul sark g"))
        assertNull(PlaylistBrowseIdParser.parsePlaylistBrowseId("not a url"))
        assertNull(PlaylistBrowseIdParser.parsePlaylistBrowseId("https://example.com/playlist"))
        assertNull(PlaylistBrowseIdParser.parsePlaylistBrowseId("www.youtube.com/feed/library"))
        assertNull(PlaylistBrowseIdParser.parsePlaylistBrowseId("a"))
        assertNull(PlaylistBrowseIdParser.parsePlaylistBrowseId("PL123 😀"))
    }

    @Test
    fun extractsVideoIdsFromUrlsAndRawIds() {
        assertNull(PlaylistBrowseIdParser.parseVideoId(""))
        assertEquals("dQw4w9WgXcQ", PlaylistBrowseIdParser.parseVideoId("dQw4w9WgXcQ"))
        assertEquals(
            "dQw4w9WgXcQ",
            PlaylistBrowseIdParser.parseVideoId("https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=PL123"),
        )
        assertEquals(
            "dQw4w9WgXcQ",
            PlaylistBrowseIdParser.parseVideoId("https://youtu.be/dQw4w9WgXcQ?t=10"),
        )
        assertEquals(
            "dQw4w9WgXcQ",
            PlaylistBrowseIdParser.parseVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ?feature=share"),
        )
    }
}
