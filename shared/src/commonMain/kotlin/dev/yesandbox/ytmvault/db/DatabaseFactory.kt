package dev.yesandbox.ytmvault.db

import app.cash.sqldelight.db.SqlDriver

/**
 * Mandatory SQLite PRAGMA statements enforced on every opened database connection.
 */
object SqlitePragmas {
    val MANDATORY_STATEMENTS: List<String> =
        listOf(
            "PRAGMA journal_mode = WAL;",
            "PRAGMA busy_timeout = 5000;",
            "PRAGMA foreign_keys = ON;",
            "PRAGMA synchronous = NORMAL;",
            "PRAGMA temp_store = MEMORY;",
            "PRAGMA journal_size_limit = 67108864;",
        )
}

/**
 * Platform factory creating an initialized SQLDelight [SqlDriver] for [VaultDatabase].
 */
expect class VaultDatabaseDriverFactory {
    fun createDriver(dbName: String = "ytm_vault.db"): SqlDriver
}

/**
 * Opens [VaultDatabase] using [driverFactory] with mandatory SQLite configuration applied.
 */
fun openVaultDatabase(
    driverFactory: VaultDatabaseDriverFactory,
    dbName: String = "ytm_vault.db",
): VaultDatabase = VaultDatabase(driverFactory.createDriver(dbName))
