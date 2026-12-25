package com.example.lifeos.data.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.lifeos.domain.contacts.ContactsGateway
import com.example.lifeos.domain.contacts.DeviceContact
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class ContactsContractGateway @Inject constructor(
    @ApplicationContext private val context: Context,
) : ContactsGateway {

    override suspend fun hasPermission(): Boolean = withContext(Dispatchers.IO) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    override suspend fun listContacts(): List<DeviceContact> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()
        val projection = arrayOf(
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
        )
        val byLookup = linkedMapOf<String, DeviceContact>()
        context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            "${ContactsContract.Contacts.IN_VISIBLE_GROUP} = 1",
            null,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val keyIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            while (cursor.moveToNext()) {
                val key = cursor.getString(keyIdx)?.trim().orEmpty()
                val name = cursor.getString(nameIdx)?.trim().orEmpty()
                if (key.isEmpty() || name.isEmpty()) continue
                byLookup.putIfAbsent(
                    key,
                    DeviceContact(
                        lookupKey = key,
                        displayName = name,
                        birthday = readBirthday(key),
                        note = readNote(key),
                    ),
                )
            }
        }
        byLookup.values.toList()
    }

    private fun readBirthday(lookupKey: String): LocalDate? {
        val uri = ContactsContract.Data.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Event.START_DATE)
        val selection = buildString {
            append(ContactsContract.Data.LOOKUP_KEY).append(" = ? AND ")
            append(ContactsContract.Data.MIMETYPE).append(" = ? AND ")
            append(ContactsContract.CommonDataKinds.Event.TYPE).append(" = ?")
        }
        val args = arrayOf(
            lookupKey,
            ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString(),
        )
        return context.contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            parseFlexibleDate(cursor.getString(0))
        }
    }

    private fun readNote(lookupKey: String): String? {
        val uri = ContactsContract.Data.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Note.NOTE)
        val selection = buildString {
            append(ContactsContract.Data.LOOKUP_KEY).append(" = ? AND ")
            append(ContactsContract.Data.MIMETYPE).append(" = ?")
        }
        val args = arrayOf(
            lookupKey,
            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
        )
        return context.contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            cursor.getString(0)?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    private fun parseFlexibleDate(raw: String?): LocalDate? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        val formatters = listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatterBuilder()
                .appendPattern("--MM-dd")
                .parseDefaulting(ChronoField.YEAR, 2000)
                .toFormatter(),
        )
        formatters.forEach { formatter ->
            val _ = runCatching { return LocalDate.parse(value, formatter) }
        }
        return null
    }
}
