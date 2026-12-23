package com.example.lifeos.data.backup

import com.example.lifeos.data.mapper.DocumentPageTextJson
import com.example.lifeos.domain.backup.BackupAttachmentContentRules
import com.example.lifeos.domain.backup.BackupAttachmentContentStatus
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.JournalEntry
import java.time.LocalDate
import java.util.Base64
import com.example.lifeos.data.mapper.TextRevisionJson
import org.json.JSONArray
import org.json.JSONObject

internal class AttachmentPayload(
    val attachment: Attachment,
    val contentBytes: ByteArray?,
    val contentStatus: BackupAttachmentContentStatus =
        if (contentBytes != null) BackupAttachmentContentStatus.PRESENT
        else BackupAttachmentContentStatus.MISSING,
)

internal object BackupRecordJson {
    fun journalEntriesToJson(entries: List<JournalEntry>): JSONArray =
        entries.toBackupJsonArray(::journalEntryToJson)

    fun expenseLogsToJson(logs: List<ExpenseLog>): JSONArray =
        logs.toBackupJsonArray(::expenseLogToJson)

    fun habitLogsToJson(logs: List<HabitCompletion>): JSONArray =
        logs.toBackupJsonArray(::habitLogToJson)

    suspend fun attachmentsToJson(
        attachments: List<Attachment>,
        readBytes: suspend (String) -> ByteArray?,
    ): JSONArray {
        val array = JSONArray()
        for (attachment in attachments) {
            array.put(attachmentToJson(attachment, readBytes(attachment.relativePath)))
        }
        return array
    }

    fun journalEntriesFrom(array: JSONArray?): List<JournalEntry> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val body = obj.optString("body").trim()
                val entryDate = obj.optLocalDate("entryDate") ?: continue
                if (body.isEmpty()) continue
                add(
                    JournalEntry(
                        id = obj.optLong("id", 0L),
                        entryDate = entryDate,
                        body = body,
                        textRevisions = TextRevisionJson.decode(obj.optJSONArray("textRevisions")),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }

    fun attachmentsFrom(array: JSONArray?): List<AttachmentPayload> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val displayName = obj.optString("displayName").trim()
                val relativePath = obj.optString("relativePath").trim()
                if (displayName.isEmpty() || relativePath.isEmpty()) continue
                val classified = BackupAttachmentContentRules.classify(
                    obj.optString("contentBase64"),
                )
                val contentBytes = classified.bytes
                val contentStatus = classified.status
                add(
                    AttachmentPayload(
                        attachment = Attachment(
                            id = obj.optLong("id", 0L),
                            displayName = displayName,
                            relativePath = relativePath,
                            mimeType = obj.optString("mimeType").trim()
                                .ifEmpty { "application/octet-stream" },
                            sizeBytes = obj.optLong(
                                "sizeBytes",
                                contentBytes?.size?.toLong() ?: 0L,
                            ),
                            taskId = if (obj.isNull("taskId")) null else obj.optLong("taskId"),
                            personId = if (obj.isNull("personId")) {
                                null
                            } else {
                                obj.optLong("personId")
                            },
                            assetId = if (obj.isNull("assetId")) null else obj.optLong("assetId"),
                            projectId = if (obj.isNull("projectId")) {
                                null
                            } else {
                                obj.optLong("projectId")
                            },
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            pageTexts = DocumentPageTextJson.decode(obj.optJSONObject("pageTexts")),
                        ),
                        contentBytes = contentBytes,
                        contentStatus = contentStatus,
                    ),
                )
            }
        }
    }

    fun expenseLogsFrom(array: JSONArray?): List<ExpenseLog> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val amount = obj.optLong("amountMinor", 0L)
                if (amount <= 0L) continue
                val loggedAt = obj.optLocalDate("loggedAt") ?: continue
                add(
                    ExpenseLog(
                        id = obj.optLong("id", 0L),
                        amountMinor = amount,
                        currencyCode = obj.optString("currencyCode", "TRY")
                            .trim()
                            .uppercase()
                            .ifBlank { "TRY" },
                        note = obj.optString("note").trim().takeIf { it.isNotEmpty() },
                        merchant = obj.optString("merchant").trim().takeIf { it.isNotEmpty() },
                        loggedAt = loggedAt,
                        categoryId = if (obj.isNull("categoryId")) {
                            null
                        } else {
                            obj.optLong("categoryId")
                        },
                        linkedTaskId = if (obj.isNull("linkedTaskId")) {
                            null
                        } else {
                            obj.optLong("linkedTaskId")
                        },
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }

    fun habitLogsFrom(array: JSONArray?): List<HabitCompletion> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val count = obj.optInt("count", 1).coerceAtLeast(1)
                val values = obj.optJSONArray("amounts")
                val amounts = List(values?.length() ?: 0) { values?.optInt(it) ?: 0 }
                val quickAmount = obj.optInt("quickAmount").coerceIn(0, count)
                add(
                    HabitCompletion(
                        id = obj.optLong("id", 0L),
                        habitId = obj.getLong("habitId"),
                        date = LocalDate.parse(obj.getString("date")),
                        completedAt = obj.optLong("completedAt", System.currentTimeMillis()),
                        count = count,
                        amounts = amounts.takeIf { entries ->
                            entries.all { it > 0 } && entries.sumOf { it.toLong() } + quickAmount <= count
                        }.orEmpty(),
                        quickAmount = quickAmount,
                    ),
                )
            }
        }
    }

    private fun journalEntryToJson(entry: JournalEntry): JSONObject {
        return JSONObject()
            .put("id", entry.id)
            .put("entryDate", entry.entryDate.toString())
            .put("body", entry.body)
            .put("textRevisions", entry.textRevisions.takeIf { it.isNotEmpty() }?.let(TextRevisionJson::encode))
            .put("createdAt", entry.createdAt)
            .put("updatedAt", entry.updatedAt)
    }

    private fun attachmentToJson(attachment: Attachment, bytes: ByteArray?): JSONObject {
        return JSONObject()
            .put("pageTexts", DocumentPageTextJson.encode(attachment.pageTexts))
            .put("id", attachment.id)
            .put("displayName", attachment.displayName)
            .put("relativePath", attachment.relativePath)
            .put("mimeType", attachment.mimeType)
            .put("sizeBytes", attachment.sizeBytes)
            .put("taskId", attachment.taskId)
            .put("personId", attachment.personId)
            .put("assetId", attachment.assetId)
            .put("projectId", attachment.projectId)
            .put("createdAt", attachment.createdAt)
            .put(
                "contentBase64",
                bytes?.let { Base64.getEncoder().encodeToString(it) },
            )
    }

    private fun expenseLogToJson(log: ExpenseLog): JSONObject {
        return JSONObject()
            .put("id", log.id)
            .put("amountMinor", log.amountMinor)
            .put("currencyCode", log.currencyCode)
            .put("note", log.note)
            .put("merchant", log.merchant)
            .put("loggedAt", log.loggedAt.toString())
            .put("categoryId", log.categoryId)
            .put("linkedTaskId", log.linkedTaskId)
            .put("createdAt", log.createdAt)
    }

    private fun habitLogToJson(log: HabitCompletion): JSONObject {
        return JSONObject()
            .put("id", log.id)
            .put("habitId", log.habitId)
            .put("date", log.date.toString())
            .put("completedAt", log.completedAt)
            .put("count", log.count)
            .put("amounts", JSONArray(log.amounts))
            .put("quickAmount", log.quickAmount)
    }
}
