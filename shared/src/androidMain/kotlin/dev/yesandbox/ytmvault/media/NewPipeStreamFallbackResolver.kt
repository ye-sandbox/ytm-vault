package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.domain.AudioStream
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import io.ktor.util.toMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.stream.DeliveryMethod

private const val DEFAULT_OPUS_BITRATE_KBPS = 128

/**
 * Android [StreamFallbackResolver] powered by [NewPipe] to resolve audio streams
 * with local `player.js` signature and `n`-parameter deobfuscation.
 */
class NewPipeStreamFallbackResolver(
    private val httpClient: HttpClient,
) : StreamFallbackResolver {
    override suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream? =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureInitialized()
                val extractor = ServiceList.YouTube.getStreamExtractor("https://music.youtube.com/watch?v=$videoId")
                extractor.fetchPage()
                selectBestAudioStream(
                    videoId = videoId,
                    streams = extractor.audioStreams,
                )
            }.getOrNull()
        }

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(initLock) {
            if (!initialized) {
                NewPipe.init(KtorNewPipeDownloader(httpClient))
                initialized = true
            }
        }
    }

    internal fun selectBestAudioStream(
        videoId: String,
        streams: List<org.schabi.newpipe.extractor.stream.AudioStream>,
    ): AudioStream? {
        val progressive =
            streams.filter { stream ->
                stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && stream.content.isNotBlank()
            }
        val best =
            progressive.maxWithOrNull(
                compareBy<org.schabi.newpipe.extractor.stream.AudioStream> {
                    it.format == MediaFormat.WEBMA_OPUS || it.format == MediaFormat.OPUS
                }.thenBy { it.averageBitrate },
            ) ?: return null

        val codec =
            when (best.format) {
                MediaFormat.WEBMA_OPUS, MediaFormat.OPUS -> "opus"
                MediaFormat.M4A, MediaFormat.MPEG_4 -> "aac"
                else -> best.format?.mimeType?.substringAfter("audio/") ?: "audio"
            }

        return AudioStream(
            videoId = videoId,
            streamUrl = best.content,
            codec = codec,
            bitrateKbps = best.averageBitrate.takeIf { it > 0 } ?: DEFAULT_OPUS_BITRATE_KBPS,
            requiresAuthSession = false,
        )
    }

    private companion object {
        val initLock = Any()

        @Volatile
        var initialized = false
    }
}

private class KtorNewPipeDownloader(
    private val httpClient: HttpClient,
) : Downloader() {
    override fun execute(request: Request): Response =
        runBlocking {
            val ktorResponse =
                httpClient.request(request.url()) {
                    method = HttpMethod.parse(request.httpMethod())
                    request.headers().forEach { (name, values) ->
                        values.forEach { value ->
                            header(name, value)
                        }
                    }
                    header("User-Agent", DEFAULT_USER_AGENT)
                    request.dataToSend()?.let { body ->
                        setBody(body)
                    }
                }
            val body = ktorResponse.bodyAsText()
            val responseHeaders =
                ktorResponse.headers
                    .toMap()
                    .mapValues { (_, values) ->
                        values
                    }
            val latestUrl =
                ktorResponse.call.request.url
                    .toString()
            Response(
                ktorResponse.status.value,
                ktorResponse.status.description,
                responseHeaders,
                body,
                latestUrl,
            )
        }

    private companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"
    }
}
