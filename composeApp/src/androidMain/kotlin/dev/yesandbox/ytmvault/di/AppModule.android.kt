package dev.yesandbox.ytmvault.di

import android.content.Context
import dev.yesandbox.ytmvault.auth.AuthSessionStore
import dev.yesandbox.ytmvault.auth.PlatformAuthSessionStore
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.AutomationScheduleUpdater
import dev.yesandbox.ytmvault.automation.BackgroundAutomationWorkScheduler
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEnvironment
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.FileDiagnosticLogger
import dev.yesandbox.ytmvault.downloader.StreamMediaCache
import dev.yesandbox.ytmvault.media.NewPipeStreamFallbackResolver
import dev.yesandbox.ytmvault.media.StreamFallbackResolver
import dev.yesandbox.ytmvault.media.WebViewStreamFallbackResolver
import dev.yesandbox.ytmvault.player.AndroidMedia3AudioPlayer
import dev.yesandbox.ytmvault.player.AndroidStreamMediaCache
import dev.yesandbox.ytmvault.player.AudioPlayer
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.portability.VaultBlobStore
import dev.yesandbox.ytmvault.preferences.FileAutomationRuleStore
import dev.yesandbox.ytmvault.preferences.FileVaultUserPreferencesStore
import dev.yesandbox.ytmvault.preferences.VaultUserPreferencesStore
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionStore
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionStore
import dev.yesandbox.ytmvault.scrobbler.PlatformLastFmSessionStore
import dev.yesandbox.ytmvault.scrobbler.PlatformListenBrainzSessionStore
import dev.yesandbox.ytmvault.theme.FileVaultThemePreferencesStore
import dev.yesandbox.ytmvault.theme.VaultThemePreferencesStore
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

/**
 * Android platform bindings for SQLite WAL, KeyStore session vault, blob storage, and Media3.
 */
fun androidPlatformModule(context: Context): Module =
    module {
        single { context.applicationContext }
        single<AuthSessionStore> { PlatformAuthSessionStore(context = get()) }
        single<LastFmSessionStore> { PlatformLastFmSessionStore(context = get()) }
        single<ListenBrainzSessionStore> { PlatformListenBrainzSessionStore(context = get()) }
        single<VaultDatabaseSession> {
            openVaultDatabaseSession(VaultDatabaseDriverFactory(context = get()))
        }
        single<VaultBlobStore> {
            val vaultRoot = File(get<Context>().filesDir, "vault").apply { mkdirs() }
            PlatformVaultBlobStore(vaultRoot.absolutePath)
        }
        single<StreamFallbackResolver> {
            val newPipeResolver = NewPipeStreamFallbackResolver(httpClient = get())
            val webViewResolver = WebViewStreamFallbackResolver(context = get())
            StreamFallbackResolver { videoId, allowAuthenticatedSession ->
                newPipeResolver.resolveAudioStream(
                    videoId = videoId,
                    allowAuthenticatedSession = allowAuthenticatedSession,
                ) ?: if (allowAuthenticatedSession) {
                    webViewResolver.resolveAudioStream(
                        videoId = videoId,
                        allowAuthenticatedSession = true,
                    )
                } else {
                    null
                }
            }
        }
        single { AndroidStreamMediaCache(context = get()) }
        single<StreamMediaCache> { get<AndroidStreamMediaCache>() }
        single<AudioPlayer> {
            AndroidMedia3AudioPlayer(
                context = get(),
                scope = get(),
                cacheDataSourceFactory = get<AndroidStreamMediaCache>().cacheDataSourceFactory,
            )
        }
        single<DiagnosticEnvironment> {
            FileDiagnosticLogger.currentEnvironment(context = get())
        }
        single<DiagnosticLogger> {
            FileDiagnosticLogger(context = get())
        }
        single<VaultThemePreferencesStore> { FileVaultThemePreferencesStore(context = get()) }
        single<VaultUserPreferencesStore> { FileVaultUserPreferencesStore(context = get()) }
        single<AutomationRuleStore> { FileAutomationRuleStore(context = get()) }
        single<AutomationScheduleUpdater> { BackgroundAutomationWorkScheduler(context = get()) }
    }
