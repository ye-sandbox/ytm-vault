package dev.yesandbox.ytmvault.db

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
 * Holds an open [SqlDriver] and [VaultDatabase] pair, providing serialized `BEGIN IMMEDIATE`
 * write transactions to avoid SQLite `SQLITE_BUSY` lock escalation failures.
 */
class VaultDatabaseSession(
    val driver: SqlDriver,
    val database: VaultDatabase,
) {
    private val writeMutex = Mutex()

    /**
     * Executes [block] inside a serialized write transaction (`BEGIN IMMEDIATE` on Android
     * and Desktop `sqlite-jdbc` via `transaction_mode = IMMEDIATE`).
     */
    suspend fun <T> writeImmediate(block: VaultDatabaseQueries.() -> T): T =
        writeMutex.withLock {
            database.vaultDatabaseQueries.transactionWithResult {
                database.vaultDatabaseQueries.block()
            }
        }
}

/**
 * Opens [VaultDatabase] using [driverFactory] with mandatory SQLite configuration applied.
 */
fun openVaultDatabase(
    driverFactory: VaultDatabaseDriverFactory,
    dbName: String = "ytm_vault.db",
): VaultDatabase = VaultDatabase(driverFactory.createDriver(dbName))

/**
 * Opens a [VaultDatabaseSession] supporting `BEGIN IMMEDIATE` write transactions.
 */
fun openVaultDatabaseSession(
    driverFactory: VaultDatabaseDriverFactory,
    dbName: String = "ytm_vault.db",
): VaultDatabaseSession {
    val driver = driverFactory.createDriver(dbName)
    return VaultDatabaseSession(
        driver = driver,
        database = VaultDatabase(driver),
    )
}
