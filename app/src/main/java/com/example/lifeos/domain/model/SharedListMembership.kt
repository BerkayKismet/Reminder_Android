package com.example.lifeos.domain.model

enum class SharedListMembership {
    OWNER,
    MEMBER,
    ;

    companion object {
        fun fromStorage(raw: String?): SharedListMembership =
            entries.find { it.name.equals(raw, ignoreCase = true) } ?: OWNER
    }
}
