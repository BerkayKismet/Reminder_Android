package com.example.lifeos.domain.contacts

import java.time.LocalDate

/**
 * Cihaz rehberi satırı. Android ContactsContract data katmanında okunur;
 * domain framework görmez.
 */
data class DeviceContact(
    val lookupKey: String,
    val displayName: String,
    val birthday: LocalDate? = null,
    val note: String? = null,
)
