package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.Task

/**
 * Bağlam bildiriminde tek satır “neden” metni için anahtar.
 * UI string resource seçimini [ContextReminderWhy.reason] ile yapar.
 */
enum class ContextReminderReason {
    ARRIVE_HOME,
    ARRIVE_PLACE,
    EXIT_PLACE,
    WIFI,
    BLUETOOTH,
    GENERIC,
}

data class ContextReminderWhy(
    val reason: ContextReminderReason,
    /** Yer / SSID / BT adı; [ContextReminderReason.ARRIVE_HOME] için null olabilir. */
    val detail: String? = null,
)

object ContextReminderWhyRules {
    fun forTask(
        task: Task,
        wifiSsid: String? = null,
        bluetoothName: String? = null,
    ): ContextReminderWhy {
        return when (task.contextTrigger) {
            ContextTriggerType.ARRIVE -> {
                if (task.placeKey == SavedPlaceKeys.HOME) {
                    ContextReminderWhy(ContextReminderReason.ARRIVE_HOME)
                } else {
                    ContextReminderWhy(
                        reason = ContextReminderReason.ARRIVE_PLACE,
                        detail = task.placeLabel?.takeIf { it.isNotBlank() },
                    )
                }
            }
            ContextTriggerType.EXIT -> ContextReminderWhy(
                reason = ContextReminderReason.EXIT_PLACE,
                detail = task.placeLabel?.takeIf { it.isNotBlank() },
            )
            ContextTriggerType.WIFI -> ContextReminderWhy(
                reason = ContextReminderReason.WIFI,
                detail = (wifiSsid ?: task.wifiSsid)?.takeIf { it.isNotBlank() },
            )
            ContextTriggerType.BLUETOOTH -> ContextReminderWhy(
                reason = ContextReminderReason.BLUETOOTH,
                detail = (bluetoothName ?: task.bluetoothName)?.takeIf { it.isNotBlank() },
            )
            ContextTriggerType.NONE -> ContextReminderWhy(ContextReminderReason.GENERIC)
        }
    }
}
