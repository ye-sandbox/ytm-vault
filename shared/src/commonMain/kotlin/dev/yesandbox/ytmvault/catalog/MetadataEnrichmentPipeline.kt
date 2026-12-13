package dev.yesandbox.ytmvault.catalog

import dev.yesandbox.ytmvault.domain.CatalogTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.downloader.AudioMetadataTagger
import dev.yesandbox.ytmvault.downloader.AudioTagMetadata
import dev.yesandbox.ytmvault.portability.VaultBlobStore
import dev.yesandbox.ytmvault.repository.VaultRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Aggregated metadata enrichment result persisted for a track.
 */
data class EnrichedTrackMetadata(
    val videoId: String,
    val album: String? = null,
    val releaseYear: Int? = null,
    val genre: String? = null,
    val isrc: String? = null,
    val mbid: String? = null,
    val hdCoverUrl: String? = null,
    val metadataSource: String,
    val retaggedLocalAudio: Boolean = false,
)

/**
 * Multi-source metadata enrichment pipeline querying Deezer, MusicBrainz, and Cover Art Archive,
 * persisting enriched fields to SQLite, and optionally re-tagging local `/vault/audio/` files.
 */
@Suppress("LongParameterList")
class MetadataEnrichmentPipeline(
    private val repository: VaultRepository,
    private val deezerClient: DeezerPublicCatalogClient,
    private val musicBrainzEnricher: MusicBrainzEnricher,
    private val coverArtClient: CoverArtArchiveClient,
    private val blobStore: VaultBlobStore,
    private val tagger: AudioMetadataTagger,
    private val httpClient: HttpClient,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val isoTimestampFormatter: (Long) -> String = { millis ->
        Instant.fromEpochMilliseconds(millis).toString()
    },
) {
    /**
     * Enriches a single [videoId] from Deezer + MusicBrainz + Cover Art Archive and persists
     * the merged metadata into SQLite. When [retagLocalAudio] is true and the track already has
     * a local `/vault/audio/` file, re-embeds tags and HD cover art in-place.
     */
    suspend fun enrichTrack(
        videoId: String,
        retagLocalAudio: Boolean = true,
    ): EnrichedTrackMetadata? {
        val track = repository.getTrackByVideoId(videoId) ?: return null
        val enriched = buildAndPersistEnrichedMetadata(track)
        val retagged =
            if (retagLocalAudio && track.localAudioPath != null && enriched.metadataSource != SOURCE_NONE) {
                retagLocalAudioFile(track = track, enriched = enriched)
            } else {
                false
            }
        return enriched.copy(retaggedLocalAudio = retagged)
    }

    private suspend fun buildAndPersistEnrichedMetadata(track: Track): EnrichedTrackMetadata {
        val primaryArtist = track.artists.firstOrNull()?.takeIf { it.isNotBlank() }
        val deezerMatch = resolveDeezerMatch(track, primaryArtist)
        val effectiveIsrc = track.isrc ?: deezerMatch?.isrc
        val mbMatch = resolveMusicBrainzMatch(track, primaryArtist, effectiveIsrc, deezerMatch?.album)

        val mergedAlbum = deezerMatch?.album ?: mbMatch?.album ?: track.album
        val mergedYear = deezerMatch?.releaseYear ?: mbMatch?.releaseYear ?: track.releaseYear
        val mergedGenre = mbMatch?.genre ?: deezerMatch?.genre ?: track.genre
        val mergedIsrc = effectiveIsrc ?: mbMatch?.isrc
        val mergedMbid = mbMatch?.recordingMbid ?: track.mbid

        val coverFromCaa = resolveCoverArtArchiveUrl(deezerMatch?.coverUrl, mbMatch?.releaseMbid)
        val mergedCoverUrl = deezerMatch?.coverUrl ?: coverFromCaa ?: track.hdCoverUrl
        val metadataSource = buildEnrichmentSourceLabel(deezerMatch != null, mbMatch != null, coverFromCaa != null)
        val nowIso = isoTimestampFormatter(nowProvider())

        repository.updateTrackEnrichedMetadata(
            videoId = track.videoId,
            album = mergedAlbum,
            releaseYear = mergedYear,
            genre = mergedGenre,
            isrc = mergedIsrc,
            mbid = mergedMbid,
            hdCoverUrl = mergedCoverUrl,
            metadataSource = metadataSource,
            enrichedAtIso = nowIso,
        )

        return EnrichedTrackMetadata(
            videoId = track.videoId,
            album = mergedAlbum,
            releaseYear = mergedYear,
            genre = mergedGenre,
            isrc = mergedIsrc,
            mbid = mergedMbid,
            hdCoverUrl = mergedCoverUrl,
            metadataSource = metadataSource,
        )
    }

    private suspend fun resolveCoverArtArchiveUrl(
        deezerCoverUrl: String?,
        releaseMbid: String?,
    ): String? =
        if (deezerCoverUrl == null && releaseMbid != null) {
            runCatching { coverArtClient.fetchFrontCoverUrl(releaseMbid) }.getOrNull()
        } else {
            null
        }

    /**
     * Enriches up to [limit] tracks that have not yet been enriched (`metadata_enriched_at IS NULL`).
     */
    suspend fun enrichPendingTracks(
        limit: Int = DEFAULT_BATCH_LIMIT,
        retagLocalAudio: Boolean = true,
    ): List<EnrichedTrackMetadata> {
        val pending = repository.getTracksPendingEnrichment(limit)
        return pending.mapNotNull { track ->
            enrichTrack(videoId = track.videoId, retagLocalAudio = retagLocalAudio)
        }
    }

    private suspend fun resolveDeezerMatch(
        track: Track,
        primaryArtist: String?,
    ): CatalogTrack? {
        val existingIsrc = track.isrc?.takeIf { it.isNotBlank() }
        val byIsrc =
            if (existingIsrc != null) {
                runCatching { deezerClient.lookupByIsrc(existingIsrc) }.getOrNull()
            } else {
                null
            }
        val query =
            listOfNotNull(track.title.takeIf { it.isNotBlank() }, primaryArtist)
                .joinToString(" ")
        return byIsrc
            ?: if (query.isBlank()) {
                null
            } else {
                runCatching { deezerClient.searchCatalogTracks(query, limit = 3) }
                    .getOrNull()
                    ?.firstOrNull()
            }
    }

    private suspend fun resolveMusicBrainzMatch(
        track: Track,
        primaryArtist: String?,
        isrc: String?,
        albumHint: String?,
    ): MusicBrainzMatch? {
        if (!isrc.isNullOrBlank()) {
            val byIsrc = runCatching { musicBrainzEnricher.enrichByIsrc(isrc) }.getOrNull()
            if (byIsrc != null) return byIsrc
        }
        return runCatching {
            musicBrainzEnricher.searchRecording(
                title = track.title,
                artist = primaryArtist,
                album = albumHint ?: track.album,
            )
        }.getOrNull()
    }

    private suspend fun retagLocalAudioFile(
        track: Track,
        enriched: EnrichedTrackMetadata,
    ): Boolean {
        val localPath = track.localAudioPath
        val extension = localPath?.substringAfterLast('.', missingDelimiterValue = "").orEmpty()
        val canRetag =
            localPath != null &&
                extension.isNotBlank() &&
                blobStore.exists(localPath)
        val coverUrl = enriched.hdCoverUrl ?: track.thumbnailUrl
        val retaggedSuccess =
            if (canRetag) {
                val audioBytes = blobStore.readBytes(localPath)
                val cover = fetchCoverBestEffort(coverUrl) ?: loadExistingCover(track.localCoverPath)
                val tagged =
                    tagger.embedTags(
                        audioBytes = audioBytes,
                        extension = extension,
                        metadata =
                            AudioTagMetadata(
                                title = track.title,
                                artists = track.artists,
                                album = enriched.album,
                                year = enriched.releaseYear,
                                genre = enriched.genre,
                                isrc = enriched.isrc,
                                coverBytes = cover?.first,
                                coverMimeType = cover?.second ?: DEFAULT_COVER_MIME,
                            ),
                    )
                if (tagged.contentEquals(audioBytes)) {
                    false
                } else {
                    persistRetaggedAudio(track, extension, tagged, cover, coverUrl)
                    true
                }
            } else {
                false
            }
        return retaggedSuccess
    }

    private suspend fun persistRetaggedAudio(
        track: Track,
        extension: String,
        tagged: ByteArray,
        cover: Pair<ByteArray, String>?,
        coverUrl: String?,
    ) {
        val newAudioPath = blobStore.writeAudio(track.videoId, extension, tagged)
        val newCoverPath =
            if (cover != null && coverUrl != null) {
                val coverExt = if (cover.second.contains("png", ignoreCase = true)) "png" else "jpg"
                blobStore.writeCover(track.videoId, coverExt, cover.first)
            } else {
                track.localCoverPath
            }
        val sha256 = blobStore.sha256Hex(tagged)
        val nowIso = isoTimestampFormatter(nowProvider())
        repository.updateTrackLocalMedia(
            videoId = track.videoId,
            localAudioPath = newAudioPath,
            localCoverPath = newCoverPath,
            audioCodec = track.audioCodec ?: extension,
            bitrateKbps = track.bitrateKbps ?: 0,
            fileSha256 = sha256,
            downloadedAtIso = track.downloadedAt ?: nowIso,
        )
    }

    private suspend fun fetchCoverBestEffort(coverUrl: String?): Pair<ByteArray, String>? {
        val url = coverUrl?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val response = httpClient.get(url)
            if (!response.status.isSuccess()) return@runCatching null
            val bytes = response.readRawBytes()
            if (bytes.isEmpty()) return@runCatching null
            val mime =
                response
                    .contentType()
                    ?.let { "${it.contentType}/${it.contentSubtype}" }
                    ?: DEFAULT_COVER_MIME
            bytes to mime
        }.getOrNull()
    }

    private suspend fun loadExistingCover(localCoverPath: String?): Pair<ByteArray, String>? {
        val path = localCoverPath?.takeIf { it.isNotBlank() }
        val bytes =
            if (path != null && blobStore.exists(path)) {
                blobStore.readBytes(path).takeIf { it.isNotEmpty() }
            } else {
                null
            }
        return bytes?.let {
            val mime = if (path!!.endsWith(".png", ignoreCase = true)) "image/png" else DEFAULT_COVER_MIME
            it to mime
        }
    }

    companion object {
        private const val DEFAULT_BATCH_LIMIT = 25
        private const val DEFAULT_COVER_MIME = "image/jpeg"
        private const val SOURCE_NONE = "none"
    }
}

private fun buildEnrichmentSourceLabel(
    hasDeezer: Boolean,
    hasMusicBrainz: Boolean,
    hasCoverArt: Boolean,
): String {
    val sources =
        buildList {
            if (hasDeezer) add(DeezerPublicCatalogClient.SOURCE_NAME)
            if (hasMusicBrainz) add("musicbrainz")
            if (hasCoverArt) add("coverartarchive")
        }
    return if (sources.isEmpty()) "none" else sources.joinToString("+")
}
