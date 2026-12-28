package com.dantweet.loungeflightcontrol.data.backup

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * AJUSTE (Rodada 12, auditoria B07): leitura e gravação do arquivo de backup fora da thread
 * principal, com limite de tamanho. Um fluxo nulo do provedor é erro, nunca "gravado com sucesso".
 */
object BackupFileIo {
    /** Maior arquivo de backup aceito na leitura (local ou nuvem). */
    const val MAX_BACKUP_BYTES: Long = 50L * 1024 * 1024

    class BackupTooLargeException : IOException("arquivo de backup acima do limite")

    /** Lê no máximo [maxBytes] de [input] como UTF-8; acima disso falha, mesmo sem tamanho declarado. */
    fun readLimited(input: InputStream, maxBytes: Long = MAX_BACKUP_BYTES): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw BackupTooLargeException()
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    suspend fun readFrom(resolver: ContentResolver, uri: Uri): String = withContext(Dispatchers.IO) {
        val stream = resolver.openInputStream(uri) ?: throw IOException("provedor não abriu o arquivo")
        stream.use { readLimited(it) }
    }

    suspend fun writeTo(resolver: ContentResolver, uri: Uri, content: String) = withContext(Dispatchers.IO) {
        val stream = resolver.openOutputStream(uri) ?: throw IOException("provedor não abriu o arquivo")
        stream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
    }
}
