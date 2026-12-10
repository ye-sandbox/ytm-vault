package dev.yesandbox.ytmvault.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

/**
 * Desktop JVM SQLDelight driver factory applying mandatory WAL and integrity PRAGMAs.
 */
actual class VaultDatabaseDriverFactory(
    private val databaseDir: File? = null,
) {
    actual fun createDriver(dbName: String): SqlDriver {
        val url =
            if (dbName == IN_MEMORY_DB_NAME) {
                JdbcSqliteDriver.IN_MEMORY
            } else {
                val baseDir = databaseDir ?: File(System.getProperty("user.home"), ".ytm-vault")
                baseDir.mkdirs()
                "jdbc:sqlite:${File(baseDir, dbName).absolutePath}"
            }

        val properties =
            Properties().apply {
                setProperty("transaction_mode", "IMMEDIATE")
            }

        val driver =
            JdbcSqliteDriver(
                url = url,
                properties = properties,
                schema = VaultDatabase.Schema,
            )

        SqlitePragmas.MANDATORY_STATEMENTS.forEach { pragma ->
            driver.execute(identifier = null, sql = pragma, parameters = 0)
        }

        return driver
    }

    companion object {
        const val IN_MEMORY_DB_NAME = ":memory:"
    }
}
