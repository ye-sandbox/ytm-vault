package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.downloader.AudioMetadataTagger
import dev.yesandbox.ytmvault.downloader.AudioTagMetadata
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioMetadataTaggerTest {
    private val tagger = AudioMetadataTagger()

    @Test
    fun embedsVorbisCommentsAndCoverIntoOggOpus() {
        val opusHeadPacket = "OpusHead".encodeToByteArray() + ByteArray(11)
        val opusTagsPacket =
            "OpusTags".encodeToByteArray() +
                byteArrayOf(4, 0, 0, 0) +
                "test".encodeToByteArray() +
                byteArrayOf(0, 0, 0, 0)
        val audioPacket = byteArrayOf(1, 2, 3, 4, 5)
        val input =
            buildOggPage(opusHeadPacket, seq = 0) +
                buildOggPage(opusTagsPacket, seq = 1) +
                buildOggPage(audioPacket, seq = 2)

        val cover = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val output =
            tagger.embedTags(
                audioBytes = input,
                extension = "opus",
                metadata =
                    AudioTagMetadata(
                        title = "Vault Song",
                        artists = listOf("Artist A", "Artist B"),
                        album = "Vault Album",
                        year = 2024,
                        genre = "Synthwave",
                        isrc = "USRC17607839",
                        coverBytes = cover,
                    ),
            )

        val text = output.decodeToString()
        assertTrue(text.contains("OpusHead"))
        assertTrue(text.contains("OpusTags"))
        assertTrue(text.contains("TITLE=Vault Song"))
        assertTrue(text.contains("ARTIST=Artist A"))
        assertTrue(text.contains("ARTIST=Artist B"))
        assertTrue(text.contains("ALBUM=Vault Album"))
        assertTrue(text.contains("DATE=2024"))
        assertTrue(text.contains("GENRE=Synthwave"))
        assertTrue(text.contains("ISRC=USRC17607839"))
        assertTrue(text.contains("METADATA_BLOCK_PICTURE="))
        assertEquals('O'.code.toByte(), output[0])
        assertEquals('g'.code.toByte(), output[1])
    }

    @Test
    fun embedsIlstAtomsAndShiftsStcoWhenMoovPrecedesMdat() {
        val ftyp = wrapBox("ftyp", "isom".encodeToByteArray() + ByteArray(4))
        val stco = wrapBox("stco", byteArrayOf(0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 100))
        val stbl = wrapBox("stbl", stco)
        val minf = wrapBox("minf", stbl)
        val mdia = wrapBox("mdia", minf)
        val trak = wrapBox("trak", mdia)
        val moov = wrapBox("moov", trak)
        val mdat = wrapBox("mdat", ByteArray(16))
        val input = ftyp + moov + mdat

        val output =
            tagger.embedTags(
                audioBytes = input,
                extension = "m4a",
                metadata =
                    AudioTagMetadata(
                        title = "M4A Track",
                        artists = listOf("M4A Artist"),
                        album = "M4A Album",
                        year = 2023,
                        genre = "Electronic",
                        coverBytes = byteArrayOf(1, 2, 3, 4),
                    ),
            )

        val delta = output.size - input.size
        assertTrue(delta > 0)
        val text = output.decodeToString()
        assertTrue(text.contains("ilst"))
        assertTrue(text.contains("M4A Track"))
        assertTrue(text.contains("M4A Artist"))
        assertTrue(text.contains("M4A Album"))
        assertTrue(text.contains("2023"))
        assertTrue(text.contains("Electronic"))
        assertTrue(text.contains("covr"))

        val stcoIndex = text.indexOf("stco")
        assertTrue(stcoIndex > 0)
        val offsetPos = stcoIndex + 4 + 8
        val updatedChunkOffset =
            ((output[offsetPos].toInt() and 0xFF) shl 24) or
                ((output[offsetPos + 1].toInt() and 0xFF) shl 16) or
                ((output[offsetPos + 2].toInt() and 0xFF) shl 8) or
                (output[offsetPos + 3].toInt() and 0xFF)
        assertEquals(100 + delta, updatedChunkOffset)
    }

    @Test
    fun returnsNonContainerBytesUnmodified() {
        val raw = "not-an-audio-container".encodeToByteArray()
        val out = tagger.embedTags(raw, "opus", AudioTagMetadata(title = "X", artists = listOf("Y")))
        assertContentEquals(raw, out)
    }

    private fun buildOggPage(
        payload: ByteArray,
        seq: Int,
    ): ByteArray {
        val header = ByteArray(28 + payload.size)
        "OggS".encodeToByteArray().copyInto(header, 0)
        header[14] = 1 // serial
        header[18] = seq.toByte()
        header[26] = 1 // 1 segment
        header[27] = payload.size.toByte()
        payload.copyInto(header, 28)
        return header
    }

    private fun wrapBox(
        type: String,
        payload: ByteArray,
    ): ByteArray {
        val total = 8 + payload.size
        val out = ByteArray(total)
        out[0] = ((total ushr 24) and 0xFF).toByte()
        out[1] = ((total ushr 16) and 0xFF).toByte()
        out[2] = ((total ushr 8) and 0xFF).toByte()
        out[3] = (total and 0xFF).toByte()
        type.encodeToByteArray().copyInto(out, 4, 0, 4)
        payload.copyInto(out, 8)
        return out
    }
}
