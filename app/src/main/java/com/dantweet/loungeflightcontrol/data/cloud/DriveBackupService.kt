package com.dantweet.loungeflightcontrol.data.cloud

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** One backup file in the Drive App Data Folder. */
data class DriveBackupFile(
    val id: String,
    val name: String,
    // AJUSTE (tamanho do backup): the real size Drive reports for this file, in
    // bytes — never estimated. Drive v3 returns "size" as a JSON string (int64),
    // and omits it entirely for a file type that has none; null here means "not
    // provided by Drive", surfaced as such rather than guessed at.
    val sizeBytes: Long? = null,
    // AJUSTE 12: which device created this backup — stored as a Drive custom
    // file property at upload time (never in the file name). Null for backups
    // created before this ajuste, or if Drive omitted the property for any
    // reason — the UI simply doesn't show a device for those, same as an
    // absent sizeBytes above.
    val deviceModel: String? = null,
    // AJUSTE (Lock de backup): protege este backup contra exclusão AUTOMÁTICA
    // pelo ciclo de retenção (pruneOldBackups) — nunca contra exclusão manual.
    // Persistido como Drive custom file property ("lock"), mesmo mecanismo
    // de deviceModel acima — absent/"false" (backups antigos) = não travado.
    val locked: Boolean = false,
    // AJUSTE (Identificação da origem dos backups): persistido como Drive
    // custom file property ("origin"), mesmo mecanismo de deviceModel/lock —
    // null para backups criados antes desta ajuste (property ausente) ou cujo
    // valor não seja reconhecido, nunca inferido por outro meio.
    val origin: BackupOrigin? = null
)

/**
 * Google Drive REST v3 client scoped to the Application Data Folder.
 * Plain HttpURLConnection, matching the project's network pattern
 * (see CloudRunFlightProvider) — no extra HTTP dependencies.
 *
 * Each backup is stored as its own timestamped file (tripcontrol-backup-yyyy-MM-dd-HHmm.json)
 * instead of a single file being overwritten, so a short history is kept.
 */
@Singleton
class DriveBackupService @Inject constructor() {

    /** Uploads [json] as a new timestamped backup file, then prunes older ones beyond [MAX_BACKUPS]. */
    suspend fun uploadNewBackup(accessToken: String, json: String, origin: BackupOrigin): Unit = withContext(Dispatchers.IO) {
        createFile(accessToken, buildFileName(), json, deviceModel(), origin)
        pruneOldBackups(accessToken)
    }

    /**
     * Lists only correctly-named backup files (strict "tripcontrol-backup-yyyy-MM-dd-HHmm.json"
     * or legacy "lfc-backup-yyyy-MM-dd-HHmm.json" match), most recent first. Legacy single-file
     * backups ("lfc-backup.json") and any malformed name are excluded here — never surfaced to
     * the UI, never treated as valid.
     */
    suspend fun listBackups(accessToken: String): List<DriveBackupFile> =
        listBackupRelatedFiles(accessToken)
            .filter { VALID_NAME_REGEX.matches(it.name) }
            .sortedByDescending { it.name } // zero-padded date-time prefix sorts lexically = chronologically

    /** Lists every file whose name contains either backup prefix (current or legacy), valid or not — used for cleanup. */
    private suspend fun listBackupRelatedFiles(accessToken: String): List<DriveBackupFile> = withContext(Dispatchers.IO) {
        val query = URLEncoder.encode("name contains '$FILE_PREFIX_SEARCH' or name contains '$LEGACY_FILE_PREFIX_SEARCH'", "UTF-8")
        val conn = open(
            "$FILES_URL?spaces=appDataFolder&q=$query&fields=files(id,name,size,properties)",
            "GET", accessToken
        )
        try {
            check(conn.responseCode == 200) { "list failed: HTTP ${conn.responseCode}" }
            val body = conn.inputStream.bufferedReader().readText()
            val files = JSONObject(body).optJSONArray("files") ?: return@withContext emptyList()
            (0 until files.length()).map { i ->
                val f = files.getJSONObject(i)
                DriveBackupFile(
                    id = f.getString("id"),
                    name = f.getString("name"),
                    sizeBytes = f.optString("size", "").toLongOrNull(),
                    deviceModel = f.optJSONObject("properties")?.optString("deviceModel")?.takeIf { it.isNotBlank() },
                    locked = f.optJSONObject("properties")?.optString("lock") == "true",
                    origin = f.optJSONObject("properties")?.optString("origin")?.takeIf { it.isNotBlank() }
                        ?.let { raw -> runCatching { BackupOrigin.valueOf(raw) }.getOrNull() }
                )
            }
        } finally {
            conn.disconnect()
        }
    }

    /** Deletes a specific backup file by its Drive file id — used by the manual
     *  "Gerenciar backups em nuvem" screen, same underlying call as [pruneOldBackups]. */
    suspend fun deleteBackup(accessToken: String, fileId: String): Unit = withContext(Dispatchers.IO) {
        deleteFile(accessToken, fileId)
    }

    /**
     * AJUSTE (Lock de backup): marks/unmarks a backup as locked — persisted as
     * a Drive custom file property, same mechanism as [deviceModel]. The Drive
     * API merges individual `properties` keys on PATCH (doesn't touch keys not
     * included, e.g. `deviceModel`), so this never disturbs that other property.
     */
    suspend fun setLocked(accessToken: String, fileId: String, locked: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JSONObject().put("properties", JSONObject().put("lock", locked.toString())).toString()
        val conn = open("$FILES_URL/$fileId", "PATCH", accessToken)
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            check(conn.responseCode in 200..299) { "update failed: HTTP ${conn.responseCode}" }
        } finally {
            conn.disconnect()
        }
    }

    /** Downloads a specific backup file's JSON content by its Drive file id. */
    suspend fun downloadBackup(accessToken: String, fileId: String): String = withContext(Dispatchers.IO) {
        val conn = open("$FILES_URL/$fileId?alt=media", "GET", accessToken)
        try {
            check(conn.responseCode == 200) { "download failed: HTTP ${conn.responseCode}" }
            conn.inputStream.bufferedReader().readText()
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Keeps EVERY locked backup (regardless of count) plus the [MAX_BACKUPS] most
     * recent NON-locked ones, and deletes everything else matching either backup
     * prefix — including non-locked backups beyond the limit, legacy
     * "lfc-backup.json", and any malformed/unparseable file that may have
     * slipped in previously. A locked backup is only ever removed by explicit
     * manual deletion ([deleteBackup]), never by this automatic sweep — so the
     * total stored count can exceed [MAX_BACKUPS] when some are locked.
     */
    private suspend fun pruneOldBackups(accessToken: String) {
        val (locked, unlocked) = listBackups(accessToken).partition { it.locked }
        val keepIds = (locked + unlocked.take(MAX_BACKUPS)).map { it.id }.toSet()
        listBackupRelatedFiles(accessToken)
            .filter { it.id !in keepIds }
            .forEach { file -> runCatching { deleteFile(accessToken, file.id) } }
    }

    private fun deleteFile(accessToken: String, fileId: String) {
        val conn = open("$FILES_URL/$fileId", "DELETE", accessToken)
        try {
            check(conn.responseCode in 200..299 || conn.responseCode == 404) { "delete failed: HTTP ${conn.responseCode}" }
        } finally {
            conn.disconnect()
        }
    }

    private fun createFile(accessToken: String, fileName: String, json: String, deviceModel: String? = null, origin: BackupOrigin? = null) {
        val metadata = JSONObject()
            .put("name", fileName)
            .put("parents", org.json.JSONArray().put("appDataFolder"))
            .apply {
                // AJUSTE 12 / AJUSTE (Identificação da origem dos backups): stored
                // as Drive custom file properties (metadata), never in the file
                // name — listBackupRelatedFiles() reads them back the same way.
                val properties = JSONObject()
                if (!deviceModel.isNullOrBlank()) properties.put("deviceModel", deviceModel)
                if (origin != null) properties.put("origin", origin.name)
                if (properties.length() > 0) put("properties", properties)
            }
            .toString()
        val body = buildString {
            append("--$BOUNDARY\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata).append("\r\n")
            append("--$BOUNDARY\r\n")
            append("Content-Type: application/json\r\n\r\n")
            append(json).append("\r\n")
            append("--$BOUNDARY--")
        }
        val conn = open("$UPLOAD_URL?uploadType=multipart", "POST", accessToken)
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "multipart/related; boundary=$BOUNDARY")
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            check(conn.responseCode in 200..299) { "create failed: HTTP ${conn.responseCode}" }
        } finally {
            conn.disconnect()
        }
    }

    private fun buildFileName(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US)
        return "$FILE_PREFIX${fmt.format(Date())}.json"
    }

    // AJUSTE 12: "Manufacturer Model" (e.g. "Google Pixel 7") — MODEL alone is
    // ambiguous across brands. Some manufacturers (e.g. Samsung) already
    // prefix MODEL with the brand name; avoid a doubled-up result in that case.
    private fun deviceModel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return if (model.startsWith(manufacturer, ignoreCase = true) || manufacturer.isBlank()) {
            model
        } else {
            "$manufacturer $model"
        }.trim()
    }

    private fun open(url: String, method: String, accessToken: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }

    companion object {
        // New backups use the current app name ("Trip Control"). The old "lfc-backup"
        // prefix (from the app's original name, Lounge Flight Control) is still
        // recognized below so existing Drive backups keep working.
        private const val FILE_PREFIX = "tripcontrol-backup-"
        // Broader than FILE_PREFIX on purpose: also catches the legacy single-file
        // "lfc-backup.json" (no dash before the extension) for cleanup purposes.
        private const val FILE_PREFIX_SEARCH = "tripcontrol-backup"
        private const val LEGACY_FILE_PREFIX_SEARCH = "lfc-backup"
        private val VALID_NAME_REGEX = Regex("""^(?:tripcontrol-backup|lfc-backup)-\d{4}-\d{2}-\d{2}-\d{4}\.json$""")
        private const val MAX_BACKUPS = 10
        private const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val BOUNDARY = "tripcontrol-backup-boundary"
    }
}
