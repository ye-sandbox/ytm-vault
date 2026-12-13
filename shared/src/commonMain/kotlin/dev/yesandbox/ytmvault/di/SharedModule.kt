package dev.yesandbox.ytmvault.di

import dev.yesandbox.ytmvault.analytics.LocalAnalyticsEngine
import dev.yesandbox.ytmvault.analytics.PeriodicReportGenerator
import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.automation.AutomationEnvironmentProvider
import dev.yesandbox.ytmvault.automation.AutomationEnvironmentSnapshot
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.BackgroundAutomationRunner
import dev.yesandbox.ytmvault.automation.InMemoryAutomationRuleStore
import dev.yesandbox.ytmvault.catalog.CoverArtArchiveClient
import dev.yesandbox.ytmvault.catalog.DeezerPublicCatalogClient
import dev.yesandbox.ytmvault.catalog.ListenBrainzScrobbleClient
import dev.yesandbox.ytmvault.catalog.MetadataEnrichmentPipeline
import dev.yesandbox.ytmvault.catalog.MusicBrainzEnricher
import dev.yesandbox.ytmvault.catalog.SpotifyPlaylistImporter
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.domain.AudioSourceProvider
import dev.yesandbox.ytmvault.domain.CatalogProvider
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.downloader.AudioMetadataTagger
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.downloader.NoOpStreamMediaCache
import dev.yesandbox.ytmvault.downloader.StreamMediaCache
import dev.yesandbox.ytmvault.lyrics.LrclibClient
import dev.yesandbox.ytmvault.lyrics.LyricsProvider
import dev.yesandbox.ytmvault.media.InnerTubeClient
import dev.yesandbox.ytmvault.media.InnerTubeYouTubeMediaProvider
import dev.yesandbox.ytmvault.media.StreamCache
import dev.yesandbox.ytmvault.peersync.PeerSyncServerHandler
import dev.yesandbox.ytmvault.peersync.PlatformPeerSyncServer
import dev.yesandbox.ytmvault.peersync.WifiPeerSyncClient
import dev.yesandbox.ytmvault.portability.AutoHealQueue
import dev.yesandbox.ytmvault.portability.VaultExportImport
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.scrobbler.LastFmScrobbleClient
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionVault
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionVault
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.dsl.module

private const val DEFAULT_CONNECT_TIMEOUT_MS = 10_000L
private const val DEFAULT_REQUEST_TIMEOUT_MS = 30_000L

/**
 * Shared JSON serializer configured for deterministic schema evolution.
 */
val vaultJson: Json =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

/**
 * Creates the single shared [HttpClient] with explicit connection and request timeouts.
 */
fun createSharedHttpClient(engine: HttpClientEngine? = null): HttpClient {
    val configure: io.ktor.client.HttpClientConfig<*>.() -> Unit = {
        install(HttpTimeout) {
            connectTimeoutMillis = DEFAULT_CONNECT_TIMEOUT_MS
            requestTimeoutMillis = DEFAULT_REQUEST_TIMEOUT_MS
        }
        install(ContentNegotiation) {
            json(vaultJson)
        }
    }
    return if (engine != null) HttpClient(engine, configure) else HttpClient(configure)
}

/**
 * Core Koin dependency module shared across Android and Desktop targets.
 */
val sharedModule: Module =
    module {
        single { vaultJson }
        single { createSharedHttpClient() }
        single { AuthSessionVault(store = get()) }
        single { InnerTubeClient(httpClient = get(), authSessionVault = get(), json = get()) }
        single { StreamCache() }
        single<YouTubeMediaProvider> {
            InnerTubeYouTubeMediaProvider(
                innerTubeClient = get(),
                fallbackResolver = getOrNull(),
                streamCache = get(),
            )
        }
        single<AudioSourceProvider> { get<YouTubeMediaProvider>() }
        single { DeezerPublicCatalogClient(httpClient = get(), json = get()) }
        single<CatalogProvider> { get<DeezerPublicCatalogClient>() }
        single { MusicBrainzEnricher(httpClient = get(), json = get()) }
        single { CoverArtArchiveClient(httpClient = get(), json = get()) }
        single { ListenBrainzSessionVault(store = get()) }
        single {
            val vault: ListenBrainzSessionVault = get()
            ListenBrainzScrobbleClient(
                httpClient = get(),
                json = get(),
                tokenProvider = { vault.loadSession()?.userToken },
            )
        }
        single<VaultRepository> { SqlDelightVaultRepository(session = get(), json = get()) }
        single { ImmutableSyncEngine(mediaProvider = get(), repository = get()) }
        single { AutoHealMatcher(mediaProvider = get(), repository = get()) }
        single<AutoHealQueue> { get<AutoHealMatcher>() }
        single { AudioMetadataTagger() }
        single {
            LazyDownloadQueue(
                repository = get(),
                mediaProvider = get(),
                httpClient = get(),
                blobStore = get(),
                autoHealMatcher = get(),
                tagger = get(),
                diagnosticLogger = getOrNull<DiagnosticLogger>() ?: NoOpDiagnosticLogger,
                streamMediaCache = getOrNull<StreamMediaCache>() ?: NoOpStreamMediaCache,
                streamCache = get(),
            )
        }
        single {
            VaultExportImport(
                repository = get(),
                blobStore = get(),
                json = get(),
                autoHealQueue = get(),
            )
        }
        single {
            PeerSyncServerHandler(
                repository = get(),
                blobStore = get(),
                json = get(),
            )
        }
        single { PlatformPeerSyncServer(handler = get()) }
        single {
            WifiPeerSyncClient(
                httpClient = get(),
                repository = get(),
                blobStore = get(),
                json = get(),
            )
        }
        single { LastFmSessionVault(store = get()) }
        single {
            LastFmScrobbleClient(
                httpClient = get(),
                sessionVault = get(),
                repository = get(),
                json = get(),
            )
        }
        single { LocalAnalyticsEngine(repository = get()) }
        single {
            PeriodicReportGenerator(
                repository = get(),
                analyticsEngine = get(),
                ruleStore = get(),
                lastFmScrobbleClient = getOrNull<LastFmScrobbleClient>(),
                listenBrainzClient = getOrNull<ListenBrainzScrobbleClient>(),
            )
        }
        single<LyricsProvider> { LrclibClient(httpClient = get(), json = get()) }
        single {
            MetadataEnrichmentPipeline(
                repository = get(),
                deezerClient = get(),
                musicBrainzEnricher = get(),
                coverArtClient = get(),
                blobStore = get(),
                tagger = get(),
                httpClient = get(),
            )
        }
        single {
            SpotifyPlaylistImporter(
                httpClient = get(),
                json = get(),
                mediaProvider = get(),
                autoHealMatcher = get(),
                repository = get(),
            )
        }
        single<AutomationRuleStore> { InMemoryAutomationRuleStore() }
        single {
            BackgroundAutomationRunner(
                repository = get(),
                syncEngine = get(),
                downloadQueue = get(),
                autoHealMatcher = get(),
                ruleStore = get(),
                metadataEnrichmentPipeline = getOrNull<MetadataEnrichmentPipeline>(),
                lyricsProvider = getOrNull<LyricsProvider>(),
                environmentProvider =
                    getOrNull<AutomationEnvironmentProvider>()
                        ?: AutomationEnvironmentProvider { AutomationEnvironmentSnapshot() },
                diagnosticLogger = getOrNull<DiagnosticLogger>() ?: NoOpDiagnosticLogger,
            )
        }
    }
