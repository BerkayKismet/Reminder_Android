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
    val quietHoursWeekendStart: LocalTime = quietHoursStart,
    val quietHoursWeekendEnd: LocalTime = quietHoursEnd,
    val dailyDigestEnabled: Boolean = false,
    val dailyDigestTime: LocalTime = LocalTime.of(8, 0),
    /** Bağlamlı (konum + Wi‑Fi) hatırlatmalar; Ayarlar’dan kapatılabilir. */
    val locationRemindersEnabled: Boolean = false,
    /**
     * Away / tatil: geofence · Wi‑Fi · BT tetiklerini susturur; exact alarm devam eder.
     */
    val awayModeEnabled: Boolean = false,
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
    /** S6: tarihli şifreli yedek kopyalarının tutulduğu SAF DocumentTree URI. */
    val versionedBackupFolderUri: String? = null,
    /** Faz N: WebDAV taban URL (ör. https://host/remote.php/dav/files/user/yasam/). */
    val webDavUrl: String? = null,
    /** WebDAV kullanıcı adı; parola EncryptedSharedPreferences’ta. */
    val webDavUsername: String? = null,
    /** Opt-in otomatik G1 sync periyodu; [AutoSyncInterval.OFF] iken WorkManager I/O yok. */
    val autoSyncInterval: AutoSyncInterval = AutoSyncInterval.OFF,
    /** Son başarılı G1 sync (push/pull/auto); null = henüz yok. Aile panosu için. */
    val lastG1SyncAtEpochMillis: Long? = null,
    /** S8: son eşitleme erişim hatası; başarı zamanından ayrı tutulur. */
    val lastSyncErrorAtEpochMillis: Long? = null,
    /** Cihaz takvimi (CalendarContract) opt-in. Kapalıyken okuma/yazma yok. */
    val calendarSyncEnabled: Boolean = false,
    val calendarConflictPolicy: CalendarConflictPolicy = CalendarConflictPolicy.LAST_WRITE,
    /** Seçili takvim id; null ise birincil / ilk yazılabilir takvim. */
    val calendarId: Long? = null,
    val calendarReadIds: Set<Long> = emptySet(),
    val calendarLastSyncAt: Long? = null,
    /** Health Connect opt-in; kapalıyken adım/okuma yok. */
    val healthConnectEnabled: Boolean = false,
    /** İlk açılış rehberi tamamlandı mı. */
    val onboardingCompleted: Boolean = false,
    /**
     * Basit mod: GTD/proje filtreleri ve gelişmiş form alanları varsayılan gizli;
     * Bugün hub daha sakin.
     */
    val simpleMode: Boolean = true,
    /** Bugün hub’da yalnızca öncelikli şeritler (geciken + bugünkü taahhütler). */
    val todayUrgentOnly: Boolean = true,
    /** Son başarılı JSON/şifreli yedek zamanı (epoch ms); null = hiç yok. */
    val lastBackupAtEpochMillis: Long? = null,
    /**
     * Bugün yedek hatırlatması bu zamana kadar gizlenir (epoch ms).
     * Yerel-only bilinçli erteleme / 30 gün susturma.
     */
    val backupReminderMutedUntilEpochMillis: Long? = null,
    /**
     * Akşam kapanışı kartı bu epoch-day için gizlendi (LocalDate.toEpochDay).
     */
    val eveningWindDownDismissedEpochDay: Long? = null,
    /**
     * Fiş OCR, gider, Health Connect adımı, ilaç doz şeridi.
     * Kapalıyken Bugün/Finans sade kalır (opt-in).
     */
    val advancedLifeToolsEnabled: Boolean = false,
    val moreFavorites: List<MoreTool> = MoreTool.defaultFavorites,
)
