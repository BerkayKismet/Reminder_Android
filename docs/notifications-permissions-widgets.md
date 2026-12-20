# Bildirimler, izinler ve widget

## Bildirimler & alarmlar (`notification/`)

- Mevcut `TaskAlarmScheduler` / `TaskNotificationCoordinator` / `NotificationReceiver` yolunu bozma.
- Exact alarm: `AlarmManager` + scheduler; üçüncü parti alarm kütüphanesi ekleme.
- Tetik: `NotificationTriggerCalculator`. İzin yoksa `SkippedNoPermission`; geçmiş `SkippedPastTime`.
- Boot / TIME_SET / TIMEZONE_CHANGED / MY_PACKAGE_REPLACED → `BootCompletedReceiver`.
- Uygulama-içi receiver `exported="false"`. PendingIntent immutable. Uzun iş: `goAsync()` + coroutine.
- Kanallar `NotificationChannels`. Aksiyonlar: `SHOW` / `SNOOZE` / `COMPLETE`.

## İzinler & Settings

- `POST_NOTIFICATIONS`: Activity Result launcher; `onNotificationCapabilityChanged`.
- Exact alarm: `AlarmManager.canScheduleExactAlarms()`; deny’de crash yok.
- `ON_RESUME`’da yetenekleri yeniden ölç.
- Sistem sayfalarına Intent (notification settings, exact alarm, battery).
- Yalnızca kullanılan izinleri bildir. Uygulama içi bileşenlerde `exported="false"` kullan. Launcher, sistem yayınları, Health izin açıklaması ve App Functions gibi dış girişlerde mevcut intent filtrelerini ve gereken sistem izinlerini koru.

## Glance widget (`widget/`)

- `TodayTasksWidget` + receiver `exported="false"`. DI: `ReminderEntryPoint` (çünkü Glance `@Inject` constructor almaz).
- Veri: domain `TaskRepository`. Güncelleme: `WidgetRefresher` / `updateAll()`.
- Yalnızca Glance API (`GlanceModifier`, Glance `LazyColumn`, `actionRunCallback`). Compose Material kullanma.

## Doğrulama senaryoları

- **Bildirim ve izinler.** Bildirim veya kesin alarm izni reddedildiğinde ya da sonradan kaldırıldığında uygulamanın çalışmaya devam ettiğini ve ayarlardan dönünce gösterilen izin durumunun yenilendiğini doğrula. Saat dilimi değişikliğinden sonra etkilenen hatırlatmaların beklenen zamanda tetiklenecek şekilde yeniden planlandığını kontrol et.

Genel çalışma kuralları için [AGENTS.md](../AGENTS.md) dosyasına bak.
