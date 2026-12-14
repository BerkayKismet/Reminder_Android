package com.example.lifeos.data.sync

import android.util.Base64
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncConnectionIssue
import com.example.lifeos.domain.sync.SyncConnectionProbeResult
import com.example.lifeos.domain.sync.SyncPullResult
import com.example.lifeos.domain.sync.SyncResult
import com.example.lifeos.domain.sync.SyncSnapshot
import com.example.lifeos.domain.sync.SyncTransport
import com.example.lifeos.domain.sync.SyncTransportId
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Opt-in WebDAV taşıyıcısı (PUT/GET). Parola [SyncSecretsStore]; URL/kullanıcı DataStore.
 * Kapalı veya yapılandırılmamışsa I/O yok.
 */
@Singleton
class WebDavSyncTransport @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val syncSecretsStore: SyncSecretsStore,
) : SyncTransport {
    override val id: SyncTransportId = SyncTransportId.WEBDAV

    override suspend fun isReady(): Boolean {
        val prefs = userPreferencesRepository.preferencesFlow.first()
        val url = prefs.webDavUrl?.trim().orEmpty()
        val user = prefs.webDavUsername?.trim().orEmpty()
        return url.isNotEmpty() && user.isNotEmpty() && syncSecretsStore.hasWebDavPassword()
    }

    override suspend fun push(snapshot: SyncSnapshot): SyncResult = withContext(Dispatchers.IO) {
        val connection = openConnection("PUT") ?: return@withContext SyncResult.Skipped
        try {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", BackupFormats.MIME_TYPE)
            connection.outputStream.use { output ->
                output.write(snapshot.payloadUtf8.toByteArray(Charsets.UTF_8))
            }
            when (connection.responseCode) {
                in 200..299 -> SyncResult.Success
                else -> SyncResult.Failed("WebDAV push HTTP ${connection.responseCode}")
            }
        } catch (error: Exception) {
            SyncResult.Failed(error.message ?: "WebDAV push failed")
        } finally {
            connection.disconnect()
        }
    }

    override suspend fun pull(): SyncPullResult = withContext(Dispatchers.IO) {
        val connection = openConnection("GET") ?: return@withContext SyncPullResult.Skipped
        try {
            when (connection.responseCode) {
                HttpURLConnection.HTTP_NOT_FOUND -> SyncPullResult.Empty
                in 200..299 -> {
                    val bytes = connection.inputStream.use { it.readBytes() }
                    val payload = bytes.toString(Charsets.UTF_8)
                    if (payload.isBlank()) return@withContext SyncPullResult.Empty
                    SyncPullResult.Available(
                        SyncSnapshot(
                            payloadUtf8 = payload,
                            contentVersion = BackupFormats.VERSION,
                            createdAtEpochMs = connection.lastModified.takeIf { it > 0L }
                                ?: System.currentTimeMillis(),
                        ),
                    )
                }
                else -> SyncPullResult.Failed("WebDAV pull HTTP ${connection.responseCode}")
            }
        } catch (error: Exception) {
            SyncPullResult.Failed(error.message ?: "WebDAV pull failed")
        } finally {
            connection.disconnect()
        }
    }

    /** S8: kimlik bilgisi + hafif GET; 404 hedefe erişilebilir sayılır. */
    suspend fun probeAccess(): SyncConnectionProbeResult = withContext(Dispatchers.IO) {
        if (!isReady()) return@withContext SyncConnectionProbeResult.NotConfigured
        val connection = openConnection("GET")
            ?: return@withContext SyncConnectionProbeResult.Broken(
                SyncConnectionIssue.WEBDAV_UNREACHABLE,
            )
        try {
            when (connection.responseCode) {
                HttpURLConnection.HTTP_NOT_FOUND,
                in 200..299,
                -> SyncConnectionProbeResult.Ok
                HttpURLConnection.HTTP_UNAUTHORIZED,
                HttpURLConnection.HTTP_FORBIDDEN,
                -> SyncConnectionProbeResult.Broken(SyncConnectionIssue.WEBDAV_UNREACHABLE)
                else -> SyncConnectionProbeResult.Broken(SyncConnectionIssue.WEBDAV_UNREACHABLE)
            }
        } catch (_: Exception) {
            SyncConnectionProbeResult.Broken(SyncConnectionIssue.WEBDAV_UNREACHABLE)
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun openConnection(method: String): HttpURLConnection? {
        val prefs = userPreferencesRepository.preferencesFlow.first()
        val base = prefs.webDavUrl?.trim().orEmpty()
        val user = prefs.webDavUsername?.trim().orEmpty()
        val password = syncSecretsStore.readWebDavPassword() ?: return null
        if (base.isEmpty() || user.isEmpty()) {
            password.fill('\u0000')
            return null
        }
        return try {
            val target = resolveSyncUrl(base)
            val connection = (URL(target).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("Authorization", basicAuth(user, password))
                instanceFollowRedirects = true
            }
            connection
        } catch (error: IOException) {
            null
        } finally {
            password.fill('\u0000')
        }
    }

    private fun resolveSyncUrl(base: String): String {
        val trimmed = base.trimEnd('/')
        return if (trimmed.endsWith(BackupFormats.SYNC_FILE_NAME)) {
            trimmed
        } else {
            "$trimmed/${BackupFormats.SYNC_FILE_NAME}"
        }
    }

    private fun basicAuth(user: String, password: CharArray): String {
        val raw = "$user:${String(password)}"
        val encoded = Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "Basic $encoded"
    }
}
