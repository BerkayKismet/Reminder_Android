package com.example.lifeos.domain.sync

/**
 * Eşitleme hedefi erişimi (S8): SAF klasör izni veya WebDAV kopunca
 * son başarılı işlem ile hata zamanı ayrı tutulur; onarım sonrası hedef yeniden kontrol edilir.
 */
enum class SyncConnectionIssue {
    NONE,
    NOT_CONFIGURED,
    SAF_PERMISSION_LOST,
    WEBDAV_UNREACHABLE,
}

sealed interface SyncConnectionProbeResult {
    data object Ok : SyncConnectionProbeResult
    data object NotConfigured : SyncConnectionProbeResult
    data class Broken(val issue: SyncConnectionIssue) : SyncConnectionProbeResult {
        init {
            require(
                issue == SyncConnectionIssue.SAF_PERMISSION_LOST ||
                    issue == SyncConnectionIssue.WEBDAV_UNREACHABLE,
            ) { "Broken yalnızca erişim kaybı için" }
        }
    }
}

data class SyncConnectionTimestamps(
    val lastSuccessAtEpochMillis: Long?,
    val lastErrorAtEpochMillis: Long?,
)

data class SyncConnectionView(
    val issue: SyncConnectionIssue,
    val lastSuccessAtEpochMillis: Long?,
    val lastErrorAtEpochMillis: Long?,
) {
    val isBroken: Boolean
        get() = issue == SyncConnectionIssue.SAF_PERMISSION_LOST ||
            issue == SyncConnectionIssue.WEBDAV_UNREACHABLE

    /** Kabul: kopuklukta başarı ve hata zamanları ayrı görünür. */
    val showSeparateTimestamps: Boolean
        get() = isBroken
}

object SyncConnectionRules {
    fun view(
        probe: SyncConnectionProbeResult,
        lastSuccessAtEpochMillis: Long?,
        lastErrorAtEpochMillis: Long?,
    ): SyncConnectionView {
        val success = lastSuccessAtEpochMillis?.takeIf { it > 0L }
        val error = lastErrorAtEpochMillis?.takeIf { it > 0L }
        val issue = when (probe) {
            SyncConnectionProbeResult.Ok -> SyncConnectionIssue.NONE
            SyncConnectionProbeResult.NotConfigured -> SyncConnectionIssue.NOT_CONFIGURED
            is SyncConnectionProbeResult.Broken -> probe.issue
        }
        return SyncConnectionView(
            issue = issue,
            lastSuccessAtEpochMillis = success,
            lastErrorAtEpochMillis = error,
        )
    }

    fun timestampsAfterProbe(
        lastSuccessAtEpochMillis: Long?,
        lastErrorAtEpochMillis: Long?,
        probe: SyncConnectionProbeResult,
        nowEpochMillis: Long,
    ): SyncConnectionTimestamps {
        val success = lastSuccessAtEpochMillis?.takeIf { it > 0L }
        return when (probe) {
            SyncConnectionProbeResult.Ok -> SyncConnectionTimestamps(
                lastSuccessAtEpochMillis = success,
                lastErrorAtEpochMillis = null,
            )
            SyncConnectionProbeResult.NotConfigured -> SyncConnectionTimestamps(
                lastSuccessAtEpochMillis = success,
                lastErrorAtEpochMillis = lastErrorAtEpochMillis?.takeIf { it > 0L },
            )
            is SyncConnectionProbeResult.Broken -> SyncConnectionTimestamps(
                lastSuccessAtEpochMillis = success,
                lastErrorAtEpochMillis = nowEpochMillis.coerceAtLeast(1L),
            )
        }
    }

    fun timestampsAfterSyncSuccess(nowEpochMillis: Long): SyncConnectionTimestamps =
        SyncConnectionTimestamps(
            lastSuccessAtEpochMillis = nowEpochMillis.coerceAtLeast(1L),
            lastErrorAtEpochMillis = null,
        )

    fun timestampsAfterSyncFailure(
        lastSuccessAtEpochMillis: Long?,
        nowEpochMillis: Long,
    ): SyncConnectionTimestamps =
        SyncConnectionTimestamps(
            lastSuccessAtEpochMillis = lastSuccessAtEpochMillis?.takeIf { it > 0L },
            lastErrorAtEpochMillis = nowEpochMillis.coerceAtLeast(1L),
        )
}
