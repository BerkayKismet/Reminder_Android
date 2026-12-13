package com.example.lifeos.ui.components

import android.content.res.Resources
import com.example.lifeos.R
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.BackupFreshnessStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object BackupStatusLabels {
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("tr"))

    fun formatBackupDate(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateFormatter)
    }

    fun moreSubtitle(
        resources: Resources,
        lastBackupAtEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): String {
        val last = lastBackupAtEpochMillis?.takeIf { it > 0L }
        return when (BackupFreshness.status(last, nowEpochMillis)) {
            BackupFreshnessStatus.NEVER ->
                resources.getString(R.string.more_backup_status_never)
            BackupFreshnessStatus.FRESH ->
                resources.getString(
                    R.string.more_backup_status_fresh,
                    formatBackupDate(checkNotNull(last)),
                )
            BackupFreshnessStatus.STALE ->
                resources.getString(
                    R.string.more_backup_status_stale,
                    formatBackupDate(checkNotNull(last)),
                )
        }
    }

    fun backupScreenStatus(
        resources: Resources,
        lastBackupAtEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): String {
        val last = lastBackupAtEpochMillis?.takeIf { it > 0L }
        return when (BackupFreshness.status(last, nowEpochMillis)) {
            BackupFreshnessStatus.NEVER ->
                resources.getString(R.string.backup_status_never)
            BackupFreshnessStatus.FRESH ->
                resources.getString(
                    R.string.backup_status_fresh,
                    formatBackupDate(checkNotNull(last)),
                )
            BackupFreshnessStatus.STALE ->
                resources.getString(
                    R.string.backup_status_stale,
                    formatBackupDate(checkNotNull(last)),
                    BackupFreshness.STALE_AFTER_DAYS.toInt(),
                )
        }
    }
}
