package dev.yesandbox.ytmvault.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LrcParserTest {
    @Test
    fun parsesSyncedLrcLinesSortedByTimestampAndSkipsMetadata() {
        val raw =
            """
            [ar:Kavinsky]
            [ti:Nightcall]
            [00:25.500]I'm giving you a night call to tell you how I feel
            [00:10.25]There's something inside you
            [00:15.00][01:05.50]It's hard to explain
            """.trimIndent()

        val parsed = LrcParser.parse(syncedLrc = raw, plainLyrics = null)
        assertTrue(parsed.isSynced)
        assertEquals(4, parsed.lines.size)
        assertEquals(10_250L, parsed.lines[0].timestampMs)
        assertEquals("There's something inside you", parsed.lines[0].text)
        assertEquals(15_000L, parsed.lines[1].timestampMs)
        assertEquals("It's hard to explain", parsed.lines[1].text)
        assertEquals(25_500L, parsed.lines[2].timestampMs)
        assertEquals(65_500L, parsed.lines[3].timestampMs)
        assertEquals("It's hard to explain", parsed.lines[3].text)
    }

    @Test
    fun fallsBackToPlainLyricsWhenSyncedLrcIsAbsentOrHasNoTimestamps() {
        val parsed =
            LrcParser.parse(
                syncedLrc = "[ar:Artist]\nNot timestamped",
                plainLyrics = "Line one\n\nLine two",
            )
        assertFalse(parsed.isSynced)
        assertEquals(2, parsed.lines.size)
        assertNull(parsed.lines[0].timestampMs)
        assertEquals("Line one", parsed.lines[0].text)
        assertEquals("Line two", parsed.lines[1].text)
    }

    @Test
    fun findActiveLineIndexTracksPositionCorrectly() {
        val lines =
            LrcParser
                .parse(
                    syncedLrc =
                        """
                        [00:10.00]First
                        [00:20.00]Second
                        [00:30.00]Third
                        """.trimIndent(),
                ).lines

        assertEquals(-1, LrcParser.findActiveLineIndex(lines, 5_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 10_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 19_999L))
        assertEquals(1, LrcParser.findActiveLineIndex(lines, 20_000L))
        assertEquals(2, LrcParser.findActiveLineIndex(lines, 45_000L))
    }
}
