package com.example.lifeos.domain.model

/**
 * Saatli offset’ten ayrı bağlam tetikleri (konum ARRIVE/EXIT, Wi‑Fi SSID).
 */
enum class ContextTriggerType {
    NONE,
    ARRIVE,
    EXIT,
    WIFI,
    /** Araç / kulaklık vb. Bluetooth cihaz adı eşleşmesi. */
    BLUETOOTH,
    ;

    companion object {
        fun fromStorage(value: String?): ContextTriggerType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

object SavedPlaceKeys {
    const val HOME = "home"
    const val WORK = "work"
}
