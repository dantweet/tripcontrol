package com.dantweet.loungeflightcontrol.data.cloud

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * [AutoBackupScheduler.TRACKED_TABLES] decide quais alterações marcam
 * "alterações pendentes" — uma tabela que entra no backup mas falta ali faz o
 * backup automático ser pulado quando só ela mudou. Comparar com as tabelas
 * reais do Room obriga quem criar uma tabela nova a decidir de que lado ela fica.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AutoBackupTrackedTablesRobolectricTest {

    // Não fazem parte do backup (ver BackupManager.exportToJson).
    private val notBackedUp = setOf("cities", "autocomplete_entries")
    private val internalTables = setOf("android_metadata", "room_master_table", "sqlite_sequence")

    @Test
    fun `every backed-up table marks a pending backup when it changes`() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<android.content.Context>(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        db.close()

        assertEquals(tables - notBackedUp - internalTables, AutoBackupScheduler.TRACKED_TABLES.toSet())
    }
}
