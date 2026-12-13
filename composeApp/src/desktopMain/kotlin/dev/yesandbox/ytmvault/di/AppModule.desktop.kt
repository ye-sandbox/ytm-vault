package dev.yesandbox.ytmvault.di

import dev.yesandbox.ytmvault.auth.AuthSessionStore
import dev.yesandbox.ytmvault.auth.PlatformAuthSessionStore
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEnvironment
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.FileDiagnosticLogger
import dev.yesandbox.ytmvault.media.StreamFallbackResolver
import dev.yesandbox.ytmvault.media.YtDlpFallbackResolver
import dev.yesandbox.ytmvault.player.AudioPlayer
import dev.yesandbox.ytmvault.player.DesktopMpvAudioPlayer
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
 * Desktop JVM bindings for SQLite WAL, Keyring/AES session vault, blob storage, `yt-dlp`, and `mpv`.
 */
fun desktopPlatformModule(): Module =
    module {
        single<AuthSessionStore> { PlatformAuthSessionStore() }
        single<LastFmSessionStore> { PlatformLastFmSessionStore() }
        single<ListenBrainzSessionStore> { PlatformListenBrainzSessionStore() }
        single<VaultDatabaseSession> {
            openVaultDatabaseSession(VaultDatabaseDriverFactory())
        }
        single<VaultBlobStore> {
            val vaultRoot = File(System.getProperty("user.home"), ".ytm-vault/vault").apply { mkdirs() }
            PlatformVaultBlobStore(vaultRoot.absolutePath)
        }
        single<StreamFallbackResolver> { YtDlpFallbackResolver(json = vaultJson) }
        single<AudioPlayer> { DesktopMpvAudioPlayer(scope = get()) }
        single<DiagnosticEnvironment> { FileDiagnosticLogger.currentEnvironment() }
        single<DiagnosticLogger> { FileDiagnosticLogger() }
        single<VaultThemePreferencesStore> { FileVaultThemePreferencesStore() }
        single<VaultUserPreferencesStore> { FileVaultUserPreferencesStore() }
        single<AutomationRuleStore> { FileAutomationRuleStore() }
    }
