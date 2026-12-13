package com.example.lifeos.domain.sync

/**
 * G1 çakışma politikası (tasarım kapısı).
 *
 * Seçilen kural (G1b için): [LAST_WRITE_WINS]; eşit zamanda [DEVICE_PRIMARY].
 * Sıra: categories / people / assets → tasks → habit_logs (FK bütünlüğü).
 */
enum class SyncConflictPolicy {
    /** Yerel cihaz kazanır. */
    DEVICE_PRIMARY,

    /** Uzak kopya kazanır. */
    REMOTE_PRIMARY,

    /** `updatedAt` / `createdAt` daha yeni olan kazanır. */
    LAST_WRITE_WINS,
}

object SyncConflictResolver {
    /** Ürün kararı: G1b varsayılanı. */
    val DefaultPolicy: SyncConflictPolicy = SyncConflictPolicy.LAST_WRITE_WINS

    fun <T> choose(
        local: T,
        remote: T,
        localUpdatedAtEpochMs: Long,
        remoteUpdatedAtEpochMs: Long,
        policy: SyncConflictPolicy = DefaultPolicy,
    ): T {
        return when (policy) {
            SyncConflictPolicy.DEVICE_PRIMARY -> local
            SyncConflictPolicy.REMOTE_PRIMARY -> remote
            SyncConflictPolicy.LAST_WRITE_WINS -> when {
                localUpdatedAtEpochMs > remoteUpdatedAtEpochMs -> local
                remoteUpdatedAtEpochMs > localUpdatedAtEpochMs -> remote
                else -> local // eşitlik: cihaz birincil
            }
        }
    }
}

/** Sync kapsamı — bildirim runtime / alarm kuyruğu dışarıda. */
enum class SyncEntityScope {
    CATEGORIES,
    PEOPLE,
    ASSETS,
    SHARED_LISTS,
    TASKS,
    HABIT_LOGS,
    USER_PREFERENCES_SUBSET,
}
