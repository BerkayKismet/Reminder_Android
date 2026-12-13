package com.example.lifeos.domain.model

import java.time.LocalTime

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val defaultNotificationTime: LocalTime = LocalTime.of(9, 0),
    val defaultRemindBeforeMinutes: Int = 0,
    val defaultCategoryId: Long? = null,
    val snoozeMinutes: Int = 10,
    val appLockEnabled: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: LocalTime = LocalTime.of(22, 0),
    val quietHoursEnd: LocalTime = LocalTime.of(7, 0),
    val dailyDigestEnabled: Boolean = false,
    val dailyDigestTime: LocalTime = LocalTime.of(8, 0),
    /** Bağlamlı (konum + Wi‑Fi) hatırlatmalar; Ayarlar’dan kapatılabilir. */
    val locationRemindersEnabled: Boolean = false,
    val homeLatitude: Double? = null,
    val homeLongitude: Double? = null,
    val workLatitude: Double? = null,
    val workLongitude: Double? = null,
    /**
     * G1 süreklilik ilgisi (opt-in). Kapalıyken SAF/WebDAV I/O yok; yerel-only her zaman mümkün.
     */
    val syncOptInEnabled: Boolean = false,
    /** Seçili taşıyıcı: SAF DocumentTree veya WebDAV. */
    val syncCarrier: SyncCarrier = SyncCarrier.SAF,
    /** G1b: SAF DocumentTree URI (string). Opt-in + SAF seçili değilse kullanılmaz. */
    val syncFolderUri: String? = null,
    /** Faz N: WebDAV taban URL (ör. https://host/remote.php/dav/files/user/yasam/). */
    val webDavUrl: String? = null,
    /** WebDAV kullanıcı adı; parola EncryptedSharedPreferences’ta. */
    val webDavUsername: String? = null,
    /** Opt-in otomatik G1 sync periyodu; [AutoSyncInterval.OFF] iken WorkManager I/O yok. */
    val autoSyncInterval: AutoSyncInterval = AutoSyncInterval.OFF,
    /** Cihaz takvimi (CalendarContract) opt-in. Kapalıyken okuma/yazma yok. */
    val calendarSyncEnabled: Boolean = false,
    val calendarConflictPolicy: CalendarConflictPolicy = CalendarConflictPolicy.LAST_WRITE,
    /** Seçili takvim id; null ise birincil / ilk yazılabilir takvim. */
    val calendarId: Long? = null,
    val calendarLastSyncAt: Long? = null,
    /** Health Connect opt-in; kapalıyken adım/okuma yok. */
    val healthConnectEnabled: Boolean = false,
)
