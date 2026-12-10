package dev.yesandbox.ytmvault.autoheal

import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.portability.AutoHealQueue
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.util.VaultIds
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Outcome of an Auto-Heal fallback resolution attempt for an unavailable track.
 */
sealed interface AutoHealResult {
    data object TrackNotFound : AutoHealResult

    data class AlreadyDownloaded(
        val localAudioPath: String,
    ) : AutoHealResult

    data class Healed(
        val originalVideoId: String,
        val replacementVideoId: String,
    ) : AutoHealResult

    data object NoMatchFound : AutoHealResult
}

/**
 * Metadata-based fallback matcher that finds replacement YouTube Music streams for
 * `UNAVAILABLE_ON_YT` or dead `video_id` tracks without local audio.
 */
class AutoHealMatcher(
    private val mediaProvider: YouTubeMediaProvider,
    private val repository: VaultRepository,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val isoTimestampFormatter: (Long) -> String = { millis ->
        Instant.fromEpochMilliseconds(millis).toString()
    },
    private val idGenerator: () -> String = { VaultIds.newUuidV7(nowProvider()) },
) : AutoHealQueue {
    override suspend fun enqueueAutoHeal(
        videoId: String,
        playlistId: String,
    ) {
        healTrack(videoId)
    }

    /**
     * Searches [YouTubeMediaProvider] for a replacement matching [videoId]'s stored
     * title, artists, and `duration_sec ±5s`, binds `replacement_video_id`, and
     * enqueues a download job for the track.
     */
    suspend fun healTrack(videoId: String): AutoHealResult {
        val track = repository.getTrackByVideoId(videoId)
        return when {
            track == null -> AutoHealResult.TrackNotFound
            track.localAudioPath != null -> AutoHealResult.AlreadyDownloaded(track.localAudioPath)
            track.replacementVideoId != null -> enqueueExistingReplacement(track)
            else -> searchAndBindReplacement(track)
        }
    }

    private suspend fun enqueueExistingReplacement(track: Track): AutoHealResult {
        val replacementId = checkNotNull(track.replacementVideoId)
        val nowIso = isoTimestampFormatter(nowProvider())
        repository.enqueueDownloadJob(
            videoId = track.videoId,
            jobId = idGenerator(),
            nowIso = nowIso,
        )
        return AutoHealResult.Healed(
            originalVideoId = track.videoId,
            replacementVideoId = replacementId,
        )
    }

    private suspend fun searchAndBindReplacement(track: Track): AutoHealResult {
        val query = buildSearchQuery(track)
        val bestMatch =
            if (query.isBlank()) {
                null
            } else {
                val candidates = mediaProvider.searchTracks(query = query, limit = SEARCH_LIMIT)
                selectBestCandidate(track = track, candidates = candidates)
            }
        return if (bestMatch == null) {
            AutoHealResult.NoMatchFound
        } else {
            val nowIso = isoTimestampFormatter(nowProvider())
            repository.bindTrackReplacement(
                videoId = track.videoId,
                replacementVideoId = bestMatch.videoId,
                updatedAtIso = nowIso,
            )
            repository.enqueueDownloadJob(
                videoId = track.videoId,
                jobId = idGenerator(),
                nowIso = nowIso,
            )
            AutoHealResult.Healed(
                originalVideoId = track.videoId,
                replacementVideoId = bestMatch.videoId,
            )
        }
    }

    private fun buildSearchQuery(track: Track): String {
        val artistPart = track.artists.joinToString(" ").trim()
        return listOf(track.title.trim(), artistPart)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
    }

    private fun selectBestCandidate(
        track: Track,
        candidates: List<RemoteTrack>,
    ): RemoteTrack? {
        val targetTitle = normalizeText(track.title)
        val targetTitleTokens = tokenize(targetTitle)
        val targetArtists = track.artists.map(::normalizeText).filter { it.isNotEmpty() }

        return candidates
            .asSequence()
            .filter { it.videoId != track.videoId }
            .filter { abs(it.durationSec - track.durationSec) <= DURATION_TOLERANCE_SEC }
            .mapNotNull { candidate ->
                val score =
                    scoreCandidate(
                        targetTitle = targetTitle,
                        targetTitleTokens = targetTitleTokens,
                        targetArtists = targetArtists,
                        targetDurationSec = track.durationSec,
                        candidate = candidate,
                    )
                if (score >= MIN_ACCEPTABLE_SCORE) candidate to score else null
            }.maxByOrNull { it.second }
            ?.first
    }

    private fun scoreCandidate(
        targetTitle: String,
        targetTitleTokens: Set<String>,
        targetArtists: List<String>,
        targetDurationSec: Int,
        candidate: RemoteTrack,
    ): Int {
        val candTitle = normalizeText(candidate.title)
        val candTitleTokens = tokenize(candTitle)
        val candArtists = candidate.artists.map(::normalizeText).filter { it.isNotEmpty() }

        val titleOverlap = tokenOverlapRatio(targetTitleTokens, candTitleTokens)
        val titleExact = targetTitle.isNotEmpty() && candTitle == targetTitle
        val titleScore =
            when {
                titleExact -> SCORE_EXACT_TITLE
                titleOverlap >= HIGH_OVERLAP_THRESHOLD -> SCORE_HIGH_TITLE
                titleOverlap >= MIN_TITLE_OVERLAP_THRESHOLD -> SCORE_PARTIAL_TITLE
                else -> 0
            }

        val artistScore =
            if (targetArtists.isEmpty()) {
                SCORE_NO_ARTIST_PENALTY_FREE
            } else {
                val artistMatched =
                    targetArtists.any { targetArtist ->
                        candArtists.any { candArtist ->
                            candArtist == targetArtist ||
                                candArtist.contains(targetArtist) ||
                                targetArtist.contains(candArtist)
                        } ||
                            candTitle.contains(targetArtist)
                    }
                if (artistMatched) SCORE_ARTIST_MATCH else 0
            }

        return if (titleScore == 0 || artistScore == 0) {
            0
        } else {
            val durationDiff = abs(candidate.durationSec - targetDurationSec)
            val durationBonus = (DURATION_TOLERANCE_SEC - durationDiff) * 2
            titleScore + artistScore + durationBonus
        }
    }

    private fun normalizeText(input: String): String =
        input
            .lowercase()
            .replace(NON_ALPHANUMERIC_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()

    private fun tokenize(normalized: String): Set<String> =
        normalized
            .split(' ')
            .filter { it.isNotBlank() }
            .toSet()

    private fun tokenOverlapRatio(
        a: Set<String>,
        b: Set<String>,
    ): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val intersection = a.intersect(b).size.toDouble()
        val union = a.union(b).size.toDouble()
        return intersection / union
    }

    companion object {
        const val DURATION_TOLERANCE_SEC = 5
        private const val SEARCH_LIMIT = 10
        private const val MIN_ACCEPTABLE_SCORE = 60
        private const val SCORE_EXACT_TITLE = 50
        private const val SCORE_HIGH_TITLE = 40
        private const val SCORE_PARTIAL_TITLE = 25
        private const val SCORE_ARTIST_MATCH = 40
        private const val SCORE_NO_ARTIST_PENALTY_FREE = 20
        private const val HIGH_OVERLAP_THRESHOLD = 0.75
        private const val MIN_TITLE_OVERLAP_THRESHOLD = 0.5
        private val NON_ALPHANUMERIC_REGEX = Regex("[^a-z0-9\\s]")
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
