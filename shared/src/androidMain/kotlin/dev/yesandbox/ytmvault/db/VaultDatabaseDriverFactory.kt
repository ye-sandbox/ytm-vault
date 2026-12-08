package dev.yesandbox.ytmvault.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Android SQLDelight driver factory applying mandatory WAL and integrity PRAGMAs.
 */
actual class VaultDatabaseDriverFactory(
    private val context: Context,
) {
    actual fun createDriver(dbName: String): SqlDriver =
        AndroidSqliteDriver(
            schema = VaultDatabase.Schema,
            context = context,
            name = dbName,
            callback =
                object : AndroidSqliteDriver.Callback(VaultDatabase.Schema) {
                    override fun onConfigure(db: SupportSQLiteDatabase) {
                        super.onConfigure(db)
                        db.enableWriteAheadLogging()
                        db.setForeignKeyConstraintsEnabled(true)
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        SqlitePragmas.MANDATORY_STATEMENTS.forEach { pragma ->
                            db.query(pragma).close()
                        }
                    }
                },
        )
}
