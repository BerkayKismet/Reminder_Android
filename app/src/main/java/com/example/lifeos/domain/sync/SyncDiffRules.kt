package com.example.lifeos.domain.sync

/**
 * Eşitleme farkı (S7): yerel ve uzak kayıtları kimliğe göre karşılaştırır.
 * Sayılar eşit olsa da değişen başlıkları ve tek taraflı kayıtları üretir.
 */
data class SyncRecordRef(
    val id: Long,
    val title: String,
)

enum class SyncDiffKind {
    TASK,
    PERSON,
    CATEGORY,
    SHARED_LIST,
}

sealed interface SyncDiffEntry {
    val kind: SyncDiffKind
    val id: Long

    data class ChangedTitle(
        override val kind: SyncDiffKind,
        override val id: Long,
        val localTitle: String,
        val remoteTitle: String,
    ) : SyncDiffEntry

    data class LocalOnly(
        override val kind: SyncDiffKind,
        override val id: Long,
        val title: String,
    ) : SyncDiffEntry

    data class RemoteOnly(
        override val kind: SyncDiffKind,
        override val id: Long,
        val title: String,
    ) : SyncDiffEntry
}

object SyncDiffRules {
    fun diff(
        kind: SyncDiffKind,
        local: List<SyncRecordRef>,
        remote: List<SyncRecordRef>,
    ): List<SyncDiffEntry> {
        val localById = local.associateBy { it.id }
        val remoteById = remote.associateBy { it.id }
        val entries = buildList {
            for ((id, localRef) in localById) {
                val remoteRef = remoteById[id]
                when {
                    remoteRef == null -> add(
                        SyncDiffEntry.LocalOnly(kind, id, localRef.title),
                    )
                    localRef.title != remoteRef.title -> add(
                        SyncDiffEntry.ChangedTitle(
                            kind = kind,
                            id = id,
                            localTitle = localRef.title,
                            remoteTitle = remoteRef.title,
                        ),
                    )
                }
            }
            for ((id, remoteRef) in remoteById) {
                if (id !in localById) {
                    add(SyncDiffEntry.RemoteOnly(kind, id, remoteRef.title))
                }
            }
        }
        return entries.sortedWith(
            compareBy<SyncDiffEntry> { it.sortOrder }
                .thenBy { it.id }
                .thenBy { it.displayTitle },
        )
    }

    fun combine(vararg groups: List<SyncDiffEntry>): List<SyncDiffEntry> =
        groups.asList().flatten().sortedWith(
            compareBy<SyncDiffEntry> { it.kind.ordinal }
                .thenBy { it.sortOrder }
                .thenBy { it.id },
        )

    private val SyncDiffEntry.sortOrder: Int
        get() = when (this) {
            is SyncDiffEntry.ChangedTitle -> 0
            is SyncDiffEntry.LocalOnly -> 1
            is SyncDiffEntry.RemoteOnly -> 2
        }

    private val SyncDiffEntry.displayTitle: String
        get() = when (this) {
            is SyncDiffEntry.ChangedTitle -> localTitle
            is SyncDiffEntry.LocalOnly -> title
            is SyncDiffEntry.RemoteOnly -> title
        }
}
