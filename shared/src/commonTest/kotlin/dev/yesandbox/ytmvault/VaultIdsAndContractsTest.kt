package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.util.VaultIds
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VaultIdsAndContractsTest {
    @Test
    fun uuidV7FollowsRfc9562AndIsTimeOrdered() {
        val earlier = VaultIds.newUuidV7(1_765_000_000_000L, Random(1))
        val later = VaultIds.newUuidV7(1_765_000_005_000L, Random(2))

        assertEquals(36, earlier.length)
        assertEquals('7', earlier[14])
        assertTrue(earlier[19] in setOf('8', '9', 'a', 'b'))
        assertTrue(earlier < later)
    }

    @Test
    fun sharedHttpClientWorksHermeticallyWithMockEngine() =
        runTest {
            val mockEngine = MockEngine { respondOk("""{"ok":true}""") }
            val client = createSharedHttpClient(mockEngine)

            val body = client.get("https://localhost.invalid/health").bodyAsText()
            assertEquals("""{"ok":true}""", body)
            client.close()
        }

    @Test
    fun mediaProviderContractSupportsFakeImplementation() =
        runTest {
            val fakeProvider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> =
                        persistentListOf(
                            RemoteTrack(
                                videoId = "abc123",
                                title = "Track $query",
                                artists = persistentListOf("Artist"),
                                album = "Album",
                                durationSec = 180,
                                thumbnailUrl = null,
                            ),
                        )

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot =
                        RemotePlaylistSnapshot(
                            browseId = browseId,
                            title = "Playlist",
                            description = null,
                            tracks = persistentListOf(),
                        )

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream =
                        AudioStream(
                            videoId = videoId,
                            streamUrl = "https://localhost.invalid/audio.opus",
                            codec = "opus",
                            bitrateKbps = 128,
                            requiresAuthSession = allowAuthenticatedSession,
                        )
                }

            val results = fakeProvider.searchTracks("demo")
            assertEquals(1, results.size)
            assertEquals("abc123", results.first().videoId)
        }
}
