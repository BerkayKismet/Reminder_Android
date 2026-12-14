package com.example.lifeos.domain.sync

/**
 * Pull öncesi çakışma / fark önizlemesi (S7).
 * Uygulama kararı kullanıcıya bırakılır; otomatik merge yok.
 * İncelemeden çıkınca yerel ve uzak kopya korunur — onaydan sonra uzak anlık görüntü restore edilir.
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
    val recordDiffs: List<SyncDiffEntry> = emptyList(),
) {
    val hasRecordDiffs: Boolean
        get() = recordDiffs.isNotEmpty()

    val countsEqualButTitlesDiffer: Boolean
        get() = hasRecordDiffs &&
            (localTaskCount == remoteTaskCount) &&
            (localPeopleCount == remotePeopleCount) &&
            (localSharedListCount == remoteSharedListCount) &&
            (localCategoryCount == remoteCategoryCount)

    val summaryLines: List<String>
        get() = buildList {
            add("Görev: yerel $localTaskCount → uzak $remoteTaskCount")
            add("Kişi: yerel $localPeopleCount → uzak $remotePeopleCount")
            add("Paylaşılan liste: yerel $localSharedListCount → uzak $remoteSharedListCount")
            add("Kategori: yerel $localCategoryCount → uzak $remoteCategoryCount")
            add("Politika: ${policy.name} (onay sonrası uzak anlık görüntü uygulanır)")
            if (countsEqualButTitlesDiffer) {
                add("Kayıt sayıları eşit; başlık veya tek taraflı farklar aşağıda.")
            }
            if (!hasRecordDiffs) {
                add("Kimlik bazlı başlık farkı yok.")
            }
        }
}
