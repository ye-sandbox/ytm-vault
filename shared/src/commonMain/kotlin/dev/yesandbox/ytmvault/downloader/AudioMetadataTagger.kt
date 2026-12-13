package dev.yesandbox.ytmvault.downloader

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Metadata payload embedded into downloaded `.opus` and `.m4a` vault files.
 */
data class AudioTagMetadata(
    val title: String,
    val artists: List<String>,
    val album: String? = null,
    val year: Int? = null,
    val genre: String? = null,
    val isrc: String? = null,
    val coverBytes: ByteArray? = null,
    val coverMimeType: String = "image/jpeg",
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioTagMetadata) return false
        return title == other.title &&
            artists == other.artists &&
            album == other.album &&
            year == other.year &&
            genre == other.genre &&
            isrc == other.isrc &&
            coverMimeType == other.coverMimeType &&
            (coverBytes contentEquals other.coverBytes)
    }

    override fun hashCode(): Int {
        var result = title.hashCode()
        result = 31 * result + artists.hashCode()
        result = 31 * result + (album?.hashCode() ?: 0)
        result = 31 * result + (year ?: 0)
        result = 31 * result + (genre?.hashCode() ?: 0)
        result = 31 * result + (isrc?.hashCode() ?: 0)
        result = 31 * result + (coverBytes?.contentHashCode() ?: 0)
        result = 31 * result + coverMimeType.hashCode()
        return result
    }
}

/**
 * Pure-Kotlin metadata & cover art embedder for `.opus` (Ogg VorbisComment) and `.m4a` (MP4 `ilst`).
 * Falls back to returning the original bytes unmodified if the stream is not a valid container.
 */
class AudioMetadataTagger {
    fun embedTags(
        audioBytes: ByteArray,
        extension: String,
        metadata: AudioTagMetadata,
    ): ByteArray =
        when (extension.lowercase()) {
            "opus" -> OggOpusTagger.embed(audioBytes, metadata)
            "m4a", "mp4" -> Mp4Tagger.embed(audioBytes, metadata)
            else -> audioBytes
        }
}

private object OggOpusTagger {
    private val OGG_MAGIC = byteArrayOf('O'.code.toByte(), 'g'.code.toByte(), 'g'.code.toByte(), 'S'.code.toByte())
    private val OPUS_TAGS_MAGIC = "OpusTags".encodeToByteArray()
    private val CRC_TABLE = buildOggCrcTable()

    fun embed(
        audioBytes: ByteArray,
        metadata: AudioTagMetadata,
    ): ByteArray {
        val pages = parseOggPages(audioBytes)
        val tagsPageIndex = pages?.indexOfFirst { it.payload.startsWith(OPUS_TAGS_MAGIC) } ?: -1
        return if (pages == null || tagsPageIndex < 0) {
            audioBytes
        } else {
            val newTagsPayload = buildOpusTagsPacket(metadata)
            val template = pages[tagsPageIndex]
            val replacementPages =
                buildOggPagesForPacket(
                    packet = newTagsPayload,
                    serialNumber = template.serialNumber,
                    startingSequence = template.pageSequence,
                )

            val renumberedTail =
                pages.drop(tagsPageIndex + 1).mapIndexed { index, page ->
                    val newSeq = template.pageSequence + replacementPages.size + index
                    page.withSequence(newSeq)
                }

            val allPages = pages.take(tagsPageIndex) + replacementPages + renumberedTail
            concatArrays(allPages.map { it.raw })
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun buildOpusTagsPacket(metadata: AudioTagMetadata): ByteArray {
        val comments =
            buildList {
                add("TITLE=${metadata.title}")
                metadata.artists.filter { it.isNotBlank() }.forEach { artist ->
                    add("ARTIST=$artist")
                }
                metadata.album?.takeIf { it.isNotBlank() }?.let { album ->
                    add("ALBUM=$album")
                }
                metadata.year?.takeIf { it > 0 }?.let { year ->
                    add("DATE=$year")
                }
                metadata.genre?.takeIf { it.isNotBlank() }?.let { genre ->
                    add("GENRE=$genre")
                }
                metadata.isrc?.takeIf { it.isNotBlank() }?.let { isrc ->
                    add("ISRC=$isrc")
                }
                metadata.coverBytes?.takeIf { it.isNotEmpty() }?.let { cover ->
                    val block = buildFlacPictureBlock(cover, metadata.coverMimeType)
                    add("METADATA_BLOCK_PICTURE=${Base64.encode(block)}")
                }
            }

        val vendorBytes = "ytm-vault".encodeToByteArray()
        val commentBytes = comments.map { it.encodeToByteArray() }
        val totalSize =
            OPUS_TAGS_MAGIC.size +
                4 + vendorBytes.size +
                4 + commentBytes.sumOf { 4 + it.size }

        val buffer = ByteArray(totalSize)
        var pos = 0
        OPUS_TAGS_MAGIC.copyInto(buffer, pos)
        pos += OPUS_TAGS_MAGIC.size
        writeIntLE(buffer, pos, vendorBytes.size)
        pos += 4
        vendorBytes.copyInto(buffer, pos)
        pos += vendorBytes.size
        writeIntLE(buffer, pos, commentBytes.size)
        pos += 4
        commentBytes.forEach { entry ->
            writeIntLE(buffer, pos, entry.size)
            pos += 4
            entry.copyInto(buffer, pos)
            pos += entry.size
        }
        return buffer
    }

    private fun buildFlacPictureBlock(
        coverBytes: ByteArray,
        mimeType: String,
    ): ByteArray {
        val mimeBytes = mimeType.encodeToByteArray()
        val totalSize = 4 + 4 + mimeBytes.size + 4 + 4 + 4 + 4 + 4 + 4 + coverBytes.size
        val out = ByteArray(totalSize)
        var pos = 0
        writeIntBE(out, pos, 3) // Picture type 3 = Cover (front)
        pos += 4
        writeIntBE(out, pos, mimeBytes.size)
        pos += 4
        mimeBytes.copyInto(out, pos)
        pos += mimeBytes.size
        writeIntBE(out, pos, 0) // Description length
        pos += 4
        writeIntBE(out, pos, 0) // Width
        pos += 4
        writeIntBE(out, pos, 0) // Height
        pos += 4
        writeIntBE(out, pos, 0) // Color depth
        pos += 4
        writeIntBE(out, pos, 0) // Colors used
        pos += 4
        writeIntBE(out, pos, coverBytes.size)
        pos += 4
        coverBytes.copyInto(out, pos)
        return out
    }

    private class OggPage(
        val raw: ByteArray,
        val serialNumber: Int,
        val pageSequence: Int,
        val payload: ByteArray,
    ) {
        fun withSequence(newSeq: Int): OggPage {
            if (newSeq == pageSequence) return this
            val copy = raw.copyOf()
            writeIntLE(copy, 18, newSeq)
            writeIntLE(copy, 22, 0)
            val crc = computeOggCrc(copy)
            writeIntLE(copy, 22, crc)
            return OggPage(copy, serialNumber, newSeq, payload)
        }
    }

    private fun parseOggPages(bytes: ByteArray): List<OggPage>? {
        val pages = mutableListOf<OggPage>()
        var offset = 0
        var valid = true
        while (offset < bytes.size && valid) {
            val page = readSingleOggPage(bytes, offset)
            if (page == null) {
                valid = false
            } else {
                pages += page
                offset += page.raw.size
            }
        }
        return pages.takeIf { valid && it.isNotEmpty() }
    }

    private fun readSingleOggPage(
        bytes: ByteArray,
        offset: Int,
    ): OggPage? {
        val hasHeader =
            offset + 27 <= bytes.size &&
                bytes.sliceArray(offset until offset + 4).contentEquals(OGG_MAGIC)
        val segCount = if (hasHeader) bytes[offset + 26].toInt() and 0xFF else 0
        val headerEnd = offset + 27 + segCount
        if (!hasHeader || headerEnd > bytes.size) return null

        var payloadSize = 0
        for (i in 0 until segCount) {
            payloadSize += bytes[offset + 27 + i].toInt() and 0xFF
        }
        val pageEnd = headerEnd + payloadSize
        return if (pageEnd > bytes.size) {
            null
        } else {
            OggPage(
                raw = bytes.sliceArray(offset until pageEnd),
                serialNumber = readIntLE(bytes, offset + 14),
                pageSequence = readIntLE(bytes, offset + 18),
                payload = bytes.sliceArray(headerEnd until pageEnd),
            )
        }
    }

    private fun buildOggPagesForPacket(
        packet: ByteArray,
        serialNumber: Int,
        startingSequence: Int,
    ): List<OggPage> {
        val maxPagePayload = 255 * 255
        val pages = mutableListOf<OggPage>()
        var offset = 0
        var seq = startingSequence
        var continued = false

        while (offset < packet.size || pages.isEmpty()) {
            val remaining = packet.size - offset
            val chunkSize = minOf(remaining, maxPagePayload)
            val chunk = packet.sliceArray(offset until offset + chunkSize)
            val isLast = offset + chunkSize >= packet.size
            val segments = buildSegmentTable(chunkSize, terminateWithZero = isLast && chunkSize % 255 == 0)
            val raw = ByteArray(27 + segments.size + chunk.size)
            OGG_MAGIC.copyInto(raw, 0)
            raw[4] = 0 // version
            raw[5] = if (continued) 0x01 else 0x00
            for (i in 6..13) raw[i] = 0 // granule position 0 for header packet
            writeIntLE(raw, 14, serialNumber)
            writeIntLE(raw, 18, seq)
            writeIntLE(raw, 22, 0)
            raw[26] = segments.size.toByte()
            segments.copyInto(raw, 27)
            chunk.copyInto(raw, 27 + segments.size)
            writeIntLE(raw, 22, computeOggCrc(raw))
            pages += OggPage(raw, serialNumber, seq, chunk)
            offset += chunkSize
            seq++
            continued = true
        }
        return pages
    }

    private fun buildSegmentTable(
        payloadSize: Int,
        terminateWithZero: Boolean,
    ): ByteArray {
        val fullSegments = payloadSize / 255
        val remainder = payloadSize % 255
        val count = fullSegments + (if (remainder > 0 || payloadSize == 0) 1 else 0) + (if (terminateWithZero) 1 else 0)
        val table = ByteArray(count)
        for (i in 0 until fullSegments) {
            table[i] = 255.toByte()
        }
        var idx = fullSegments
        if (remainder > 0 || payloadSize == 0) {
            table[idx++] = remainder.toByte()
        }
        if (terminateWithZero) {
            table[idx] = 0
        }
        return table
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && sliceArray(0 until prefix.size).contentEquals(prefix)

    private fun computeOggCrc(data: ByteArray): Int {
        var crc = 0
        for (byte in data) {
            val index = ((crc ushr 24) xor (byte.toInt() and 0xFF)) and 0xFF
            crc = (crc shl 8) xor CRC_TABLE[index]
        }
        return crc
    }

    private fun buildOggCrcTable(): IntArray =
        IntArray(256) { i ->
            var r = i shl 24
            repeat(8) {
                r = if ((r and Int.MIN_VALUE) != 0) (r shl 1) xor 0x04C11DB7 else (r shl 1)
            }
            r
        }
}

private object Mp4Tagger {
    private val ATOM_MOOV = "moov".encodeToByteArray()
    private val ATOM_MDAT = "mdat".encodeToByteArray()
    private val ATOM_UDTA = "udta".encodeToByteArray()
    private val ATOM_META = "meta".encodeToByteArray()
    private val ATOM_ILST = "ilst".encodeToByteArray()

    fun embed(
        audioBytes: ByteArray,
        metadata: AudioTagMetadata,
    ): ByteArray {
        val topBoxes = parseBoxes(audioBytes, 0, audioBytes.size)
        val moovBox = topBoxes?.firstOrNull { it.type.contentEquals(ATOM_MOOV) }
        val existingMoovChildren =
            moovBox?.let { parseBoxes(audioBytes, it.payloadStart, it.end) }

        return if (topBoxes == null || moovBox == null || existingMoovChildren == null) {
            audioBytes
        } else {
            val mdatBox = topBoxes.firstOrNull { it.type.contentEquals(ATOM_MDAT) }
            val newIlst = buildIlstBox(metadata)
            val newMeta = wrapBox(ATOM_META, byteArrayOf(0, 0, 0, 0) + newIlst)
            val updatedMoovChildrenPayload =
                buildUpdatedMoovChildren(
                    audioBytes = audioBytes,
                    children = existingMoovChildren,
                    newMetaBox = newMeta,
                )
            val newMoov = wrapBox(ATOM_MOOV, updatedMoovChildrenPayload)
            val delta = newMoov.size - moovBox.size
            val moovBeforeMdat = mdatBox != null && moovBox.start < mdatBox.start
            val adjustedMoov =
                if (moovBeforeMdat && delta != 0) {
                    adjustChunkOffsets(newMoov, delta)
                } else {
                    newMoov
                }

            val out = ByteArray(audioBytes.size + delta)
            var pos = 0
            topBoxes.forEach { box ->
                if (box === moovBox) {
                    adjustedMoov.copyInto(out, pos)
                    pos += adjustedMoov.size
                } else {
                    audioBytes.copyInto(out, pos, box.start, box.end)
                    pos += box.size
                }
            }
            out
        }
    }

    private fun buildUpdatedMoovChildren(
        audioBytes: ByteArray,
        children: List<Mp4Box>,
        newMetaBox: ByteArray,
    ): ByteArray {
        val udtaBox = children.firstOrNull { it.type.contentEquals(ATOM_UDTA) }
        val newUdtaBox =
            if (udtaBox == null) {
                wrapBox(ATOM_UDTA, newMetaBox)
            } else {
                val udtaChildren = parseBoxes(audioBytes, udtaBox.payloadStart, udtaBox.end).orEmpty()
                val keptChildren = udtaChildren.filterNot { it.type.contentEquals(ATOM_META) }
                val udtaPayload = concatBoxes(audioBytes, keptChildren) + newMetaBox
                wrapBox(ATOM_UDTA, udtaPayload)
            }

        val keptMoovChildren = children.filterNot { it.type.contentEquals(ATOM_UDTA) }
        return concatBoxes(audioBytes, keptMoovChildren) + newUdtaBox
    }

    private fun buildIlstBox(metadata: AudioTagMetadata): ByteArray {
        val items = mutableListOf<ByteArray>()
        items += buildTextAtom("\u00A9nam", metadata.title)
        val artistText = metadata.artists.filter { it.isNotBlank() }.joinToString(", ")
        if (artistText.isNotEmpty()) {
            items += buildTextAtom("\u00A9ART", artistText)
        }
        metadata.album?.takeIf { it.isNotBlank() }?.let { album ->
            items += buildTextAtom("\u00A9alb", album)
        }
        metadata.year?.takeIf { it > 0 }?.let { year ->
            items += buildTextAtom("\u00A9day", year.toString())
        }
        metadata.genre?.takeIf { it.isNotBlank() }?.let { genre ->
            items += buildTextAtom("\u00A9gen", genre)
        }
        metadata.coverBytes?.takeIf { it.isNotEmpty() }?.let { cover ->
            val typeIndicator = if (metadata.coverMimeType.contains("png", ignoreCase = true)) 14 else 13
            items += buildDataAtom("covr", typeIndicator, cover)
        }
        return wrapBox(ATOM_ILST, concatArrays(items))
    }

    private fun buildTextAtom(
        atomName: String,
        value: String,
    ): ByteArray = buildDataAtom(atomName, 1, value.encodeToByteArray())

    private fun buildDataAtom(
        atomName: String,
        typeIndicator: Int,
        payload: ByteArray,
    ): ByteArray {
        val dataHeader = ByteArray(8)
        writeIntBE(dataHeader, 0, typeIndicator)
        val dataBox = wrapBox("data".encodeToByteArray(), dataHeader + payload)
        return wrapBox(atomName.encodeToByteArray(throwOnInvalidSequence = false), dataBox)
    }

    private fun adjustChunkOffsets(
        moovBytes: ByteArray,
        delta: Int,
    ): ByteArray {
        val result = moovBytes.copyOf()
        adjustBoxOffsetsRecursive(result, 8, result.size, delta)
        return result
    }

    private fun adjustBoxOffsetsRecursive(
        bytes: ByteArray,
        start: Int,
        end: Int,
        delta: Int,
    ) {
        val boxes = parseBoxes(bytes, start, end) ?: return
        boxes.forEach { box ->
            val typeStr = box.type.decodeToString()
            when (typeStr) {
                "stco" -> {
                    if (box.payloadStart + 8 <= box.end) {
                        val count = readIntBE(bytes, box.payloadStart + 4)
                        var pos = box.payloadStart + 8
                        repeat(count) {
                            if (pos + 4 <= box.end) {
                                val oldOffset = readIntBE(bytes, pos)
                                writeIntBE(bytes, pos, oldOffset + delta)
                                pos += 4
                            }
                        }
                    }
                }

                "co64" -> {
                    if (box.payloadStart + 8 <= box.end) {
                        val count = readIntBE(bytes, box.payloadStart + 4)
                        var pos = box.payloadStart + 8
                        repeat(count) {
                            if (pos + 8 <= box.end) {
                                val oldOffset = readLongBE(bytes, pos)
                                writeLongBE(bytes, pos, oldOffset + delta)
                                pos += 8
                            }
                        }
                    }
                }

                "trak", "mdia", "minf", "stbl" -> adjustBoxOffsetsRecursive(bytes, box.payloadStart, box.end, delta)
            }
        }
    }

    private class Mp4Box(
        val start: Int,
        val end: Int,
        val payloadStart: Int,
        val type: ByteArray,
    ) {
        val size: Int get() = end - start
    }

    private fun parseBoxes(
        bytes: ByteArray,
        start: Int,
        end: Int,
    ): List<Mp4Box>? {
        val boxes = mutableListOf<Mp4Box>()
        var pos = start
        var valid = true
        while (pos < end && valid) {
            if (pos + 8 > end) {
                valid = false
            } else {
                val size = readIntBE(bytes, pos)
                if (size < 8 || pos + size > end) {
                    valid = false
                } else {
                    val type = bytes.sliceArray(pos + 4 until pos + 8)
                    boxes += Mp4Box(start = pos, end = pos + size, payloadStart = pos + 8, type = type)
                    pos += size
                }
            }
        }
        return boxes.takeIf { valid }
    }

    private fun concatBoxes(
        source: ByteArray,
        boxes: List<Mp4Box>,
    ): ByteArray = concatArrays(boxes.map { source.sliceArray(it.start until it.end) })
}

private fun wrapBox(
    type: ByteArray,
    payload: ByteArray,
): ByteArray {
    val out = ByteArray(8 + payload.size)
    writeIntBE(out, 0, out.size)
    type.copyInto(out, 4, 0, 4)
    payload.copyInto(out, 8)
    return out
}

private fun concatArrays(chunks: List<ByteArray>): ByteArray {
    val total = chunks.sumOf { it.size }
    val out = ByteArray(total)
    var pos = 0
    chunks.forEach { chunk ->
        chunk.copyInto(out, pos)
        pos += chunk.size
    }
    return out
}

private fun readIntLE(
    bytes: ByteArray,
    offset: Int,
): Int =
    (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 3].toInt() and 0xFF) shl 24)

private fun writeIntLE(
    bytes: ByteArray,
    offset: Int,
    value: Int,
) {
    bytes[offset] = (value and 0xFF).toByte()
    bytes[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    bytes[offset + 2] = ((value ushr 16) and 0xFF).toByte()
    bytes[offset + 3] = ((value ushr 24) and 0xFF).toByte()
}

private fun readIntBE(
    bytes: ByteArray,
    offset: Int,
): Int =
    ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)

private fun writeIntBE(
    bytes: ByteArray,
    offset: Int,
    value: Int,
) {
    bytes[offset] = ((value ushr 24) and 0xFF).toByte()
    bytes[offset + 1] = ((value ushr 16) and 0xFF).toByte()
    bytes[offset + 2] = ((value ushr 8) and 0xFF).toByte()
    bytes[offset + 3] = (value and 0xFF).toByte()
}

private fun readLongBE(
    bytes: ByteArray,
    offset: Int,
): Long {
    var result = 0L
    for (i in 0 until 8) {
        result = (result shl 8) or (bytes[offset + i].toLong() and 0xFFL)
    }
    return result
}

private fun writeLongBE(
    bytes: ByteArray,
    offset: Int,
    value: Long,
) {
    for (i in 0 until 8) {
        bytes[offset + i] = ((value ushr ((7 - i) * 8)) and 0xFFL).toByte()
    }
}
