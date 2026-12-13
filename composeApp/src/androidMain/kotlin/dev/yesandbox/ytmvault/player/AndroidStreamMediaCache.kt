package dev.yesandbox.ytmvault.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import dev.yesandbox.ytmvault.downloader.CachedStreamMedia
import dev.yesandbox.ytmvault.downloader.StreamMediaCache
import dev.yesandbox.ytmvault.downloader.detectAudioCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

private const val MAX_STREAM_CACHE_BYTES = 256L * 1024L * 1024L
private const val READ_BUFFER_SIZE = 16 * 1024
private const val DEFAULT_PROMOTED_BITRATE_KBPS = 128

/**
 * Media3 [SimpleCache]-backed [StreamMediaCache] that shares cached streaming chunks
 * between [AndroidMedia3AudioPlayer] and [dev.yesandbox.ytmvault.downloader.LazyDownloadQueue].
 */
@OptIn(UnstableApi::class)
class AndroidStreamMediaCache(
    context: Context,
) : StreamMediaCache {
    private val cacheDir = File(context.applicationContext.cacheDir, "stream_media_cache").apply { mkdirs() }
    private val databaseProvider = StandaloneDatabaseProvider(context.applicationContext)
    private val simpleCache =
        SimpleCache(
            cacheDir,
            LeastRecentlyUsedCacheEvictor(MAX_STREAM_CACHE_BYTES),
            databaseProvider,
        )

    val cacheDataSourceFactory: CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(simpleCache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context.applicationContext))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    override suspend fun readCompleteAudio(videoId: String): CachedStreamMedia? =
        withContext(Dispatchers.IO) {
            runCatching {
                val contentLength = ContentMetadata.getContentLength(simpleCache.getContentMetadata(videoId))
                if (contentLength <= 0L || !simpleCache.isCached(videoId, 0L, contentLength)) {
                    return@withContext null
                }
                val readOnlySource =
                    CacheDataSource(
                        simpleCache,
                        null,
                        CacheDataSource.FLAG_BLOCK_ON_CACHE,
                    )
                val spec =
                    DataSpec
                        .Builder()
                        .setKey(videoId)
                        .setPosition(0L)
                        .setLength(contentLength)
                        .build()
                val output = ByteArrayOutputStream(contentLength.toInt().coerceAtLeast(READ_BUFFER_SIZE))
                try {
                    readOnlySource.open(spec)
                    val buffer = ByteArray(READ_BUFFER_SIZE)
                    while (true) {
                        val read = readOnlySource.read(buffer, 0, buffer.size)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                } finally {
                    runCatching { readOnlySource.close() }
                }
                val bytes = output.toByteArray()
                if (bytes.size.toLong() != contentLength) {
                    null
                } else {
                    CachedStreamMedia(
                        bytes = bytes,
                        codec = detectAudioCodec(bytes),
                        bitrateKbps = DEFAULT_PROMOTED_BITRATE_KBPS,
                    )
                }
            }.getOrNull()
        }
}
