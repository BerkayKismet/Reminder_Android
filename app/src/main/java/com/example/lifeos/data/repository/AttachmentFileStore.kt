package com.example.lifeos.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ek dosyalarını `filesDir/attachments/` altına kopyalar.
 * DB’de yalnızca app-relative path saklanır.
 */
@Singleton
class AttachmentFileStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val rootDir: File
        get() = File(context.filesDir, ATTACHMENTS_DIR).also { it.mkdirs() }

    suspend fun writeNewFile(displayName: String, bytes: ByteArray): StoredFile =
        withContext(Dispatchers.IO) {
            val relativePath = newRelativePath(displayName)
            val target = File(context.filesDir, relativePath)
            target.parentFile?.mkdirs()
            try {
                target.writeBytes(bytes)
            } catch (failure: Exception) {
                target.delete()
                throw failure
            }
            StoredFile(relativePath = relativePath, sizeBytes = bytes.size.toLong())
        }

    suspend fun writeAtRelativePath(relativePath: String, bytes: ByteArray) =
        withContext(Dispatchers.IO) {
            require(isSafeRelativePath(relativePath)) { "Geçersiz ek yolu" }
            val target = File(context.filesDir, relativePath)
            target.parentFile?.mkdirs()
            target.writeBytes(bytes)
        }

    suspend fun readBytes(relativePath: String): ByteArray? = withContext(Dispatchers.IO) {
        if (!isSafeRelativePath(relativePath)) return@withContext null
        val file = File(context.filesDir, relativePath)
        if (!file.isFile) return@withContext null
        file.readBytes()
    }

    suspend fun delete(relativePath: String) = withContext(Dispatchers.IO) {
        if (!isSafeRelativePath(relativePath)) return@withContext
        File(context.filesDir, relativePath).delete()
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        rootDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun listFiles(): List<StoredFile> = withContext(Dispatchers.IO) {
        rootDir.listFiles()
            ?.filter { it.isFile }
            ?.map { file ->
                StoredFile(
                    relativePath = "$ATTACHMENTS_DIR/${file.name}",
                    sizeBytes = file.length().coerceAtLeast(0L),
                )
            }
            .orEmpty()
    }

    data class StoredFile(
        val relativePath: String,
        val sizeBytes: Long,
    )

    companion object {
        const val ATTACHMENTS_DIR = "attachments"

        fun isSafeRelativePath(path: String): Boolean {
            val normalized = path.replace('\\', '/').trim()
            if (normalized.isEmpty() || normalized.startsWith("/") || normalized.contains("..")) {
                return false
            }
            return normalized.startsWith("$ATTACHMENTS_DIR/")
        }

        internal fun newRelativePath(displayName: String): String {
            val safeExt = extensionOf(displayName)
            val fileName = buildString {
                append(UUID.randomUUID().toString().replace("-", ""))
                if (safeExt.isNotEmpty()) {
                    append('.')
                    append(safeExt)
                }
            }
            return "$ATTACHMENTS_DIR/$fileName"
        }

        private fun extensionOf(displayName: String): String {
            val name = displayName.substringAfterLast('/', displayName)
            val ext = name.substringAfterLast('.', missingDelimiterValue = "")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .take(8)
            return ext
        }
    }
}
