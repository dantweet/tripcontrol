package com.dantweet.loungeflightcontrol.data.repository

import android.content.Context
import com.dantweet.loungeflightcontrol.data.backup.BackupManager
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.local.db.ALL_MIGRATIONS
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AJUSTE (Estatísticas para nerds): fatos técnicos sobre o próprio app e seu
 * banco de dados local — nunca dados pessoais do usuário (viagens, voos,
 * despesas, etc., que pertencem a outras telas/ao Perfil do Viajante).
 *
 * [schemaVersion] vem do `PRAGMA user_version` real do banco já aberto
 * (`openHelper.readableDatabase.version`) — nunca da anotação `@Database`
 * via reflexão, que tem retenção CLASS e sempre retorna null em runtime
 * (causa do Force Close corrigido nesta rodada; ver [AppDatabase.ENTITY_COUNT]
 * para por que [declaredEntityCount] precisa ser uma constante mantida à mão).
 * [realTableCount] é a contagem real de tabelas no SQLite (`sqlite_master`),
 * deliberadamente mantida separada de [declaredEntityCount]: uma entidade
 * Room nem sempre é 1:1 com uma tabela (cross-refs, tabelas internas do Room
 * como `room_master_table`).
 * [definedMigrationsCount] é quantas migrações existem no código deste app
 * (ver [ALL_MIGRATIONS]) — nunca quantas de fato já rodaram neste aparelho
 * específico (Room não expõe esse histórico por padrão).
 */
data class AppDiagnostics(
    val schemaVersion: Int,
    val declaredEntityCount: Int,
    val realTableCount: Int,
    val databaseSizeBytes: Long,
    val appStorageBytes: Long,
    val definedMigrationsCount: Int,
    val backupFormatVersion: Int,
    val lastCloudBackupAtMillis: Long,
    val minSdk: Int,
    val targetSdk: Int
)

@Singleton
class AppDiagnosticsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val backupManager: BackupManager,
    private val cloudBackupPreferences: CloudBackupPreferences
) {
    suspend fun get(): AppDiagnostics = withContext(Dispatchers.IO) {
        val readableDb = database.openHelper.readableDatabase
        val realTableCount = readableDb
            .query(
                "SELECT count(*) FROM sqlite_master WHERE type = 'table' " +
                    "AND name NOT LIKE 'android_metadata' AND name NOT LIKE 'sqlite_sequence' " +
                    "AND name NOT LIKE 'room_master_table'"
            )
            .use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        AppDiagnostics(
            schemaVersion = readableDb.version,
            declaredEntityCount = AppDatabase.ENTITY_COUNT,
            realTableCount = realTableCount,
            databaseSizeBytes = context.getDatabasePath(AppDatabase.DB_NAME).length(),
            appStorageBytes = directorySize(context.dataDir),
            definedMigrationsCount = ALL_MIGRATIONS.size,
            backupFormatVersion = backupManager.currentBackupFormatVersion(),
            lastCloudBackupAtMillis = cloudBackupPreferences.lastBackupAt.first(),
            minSdk = context.applicationInfo.minSdkVersion,
            targetSdk = context.applicationInfo.targetSdkVersion
        )
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        val children = dir.listFiles() ?: return dir.length()
        return children.sumOf { if (it.isDirectory) directorySize(it) else it.length() }
    }
}
