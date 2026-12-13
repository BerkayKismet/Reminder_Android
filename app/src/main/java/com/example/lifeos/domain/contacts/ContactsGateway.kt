package com.example.lifeos.domain.contacts

/**
 * Rehber kapısı. Opt-in + runtime izin data katmanında; kapalı/izin yokken boş liste.
 */
interface ContactsGateway {
    suspend fun hasPermission(): Boolean

    /** İzin yoksa boş liste; aksi halde cihaz rehberi (lookupKey ile tekilleştirilmiş). */
    suspend fun listContacts(): List<DeviceContact>
}
