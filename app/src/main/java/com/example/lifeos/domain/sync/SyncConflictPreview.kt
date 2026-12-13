package com.example.lifeos.domain.sync

/**
 * Pull öncesi çakışma önizlemesi. Uygulama kararı kullanıcıya bırakılır;
 * otomatik merge yok — onaydan sonra uzak anlık görüntü restore edilir.
 */
data class SyncConflictPreview(
    val remoteCreatedAtEpochMs: Long,
    val remoteContentVersion: Int,
    val localTaskCount: Int,
    val remoteTaskCount: Int,
    val localPeopleCount: Int,
    val remotePeopleCount: Int,
    val localSharedListCount: Int,
    val remoteSharedListCount: Int,
    val localCategoryCount: Int,
    val remoteCategoryCount: Int,
    val policy: SyncConflictPolicy = SyncConflictResolver.DefaultPolicy,
) {
    val summaryLines: List<String>
        get() = listOf(
            "Görev: yerel $localTaskCount → uzak $remoteTaskCount",
            "Kişi: yerel $localPeopleCount → uzak $remotePeopleCount",
            "Paylaşılan liste: yerel $localSharedListCount → uzak $remoteSharedListCount",
            "Kategori: yerel $localCategoryCount → uzak $remoteCategoryCount",
            "Politika: ${policy.name} (onay sonrası uzak anlık görüntü uygulanır)",
        )
}
