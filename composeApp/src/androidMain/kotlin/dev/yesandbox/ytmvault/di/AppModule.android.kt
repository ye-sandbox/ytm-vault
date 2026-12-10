package dev.yesandbox.ytmvault.di

import android.content.Context
import dev.yesandbox.ytmvault.auth.AuthSessionStore
import dev.yesandbox.ytmvault.auth.PlatformAuthSessionStore
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.player.AndroidMedia3AudioPlayer
import dev.yesandbox.ytmvault.player.AudioPlayer
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.portability.VaultBlobStore
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionStore
import dev.yesandbox.ytmvault.scrobbler.PlatformLastFmSessionStore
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
        single<VaultDatabaseSession> {
            openVaultDatabaseSession(VaultDatabaseDriverFactory(context = get()))
        }
        single<VaultBlobStore> {
            val vaultRoot = File(get<Context>().filesDir, "vault").apply { mkdirs() }
            PlatformVaultBlobStore(vaultRoot.absolutePath)
        }
        single<AudioPlayer> {
            AndroidMedia3AudioPlayer(context = get(), scope = get())
        }
    }
