package com.example.lifeos.domain.model

/** The role of a person-linked task on the person card. */
enum class PersonCommitmentKind {
    PROMISE,
    BORROWED,
    LENT,
    ;

    companion object {
        fun fromStorage(value: String?): PersonCommitmentKind? = entries.firstOrNull { it.name == value }
    }
}
