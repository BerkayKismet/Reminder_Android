# LifeOS

Kapsamlı kişisel yaşam işletim sistemi. Görev, alışkanlık, etkinlik, hatırlatma, not, kişi, varlık, proje, yer ve paylaşılan listeleri tek çekirdek modelde yönetir; Jetpack Compose + Room ile çevrimdışı çalışır. Sıradaki özellikler: [docs/YASAM_ISLETIM_SISTEMI_PLAN.md](docs/YASAM_ISLETIM_SISTEMI_PLAN.md).

Kısa ad (launcher): **LifeOS**. Paket: `com.example.lifeos`.

## Dokümantasyon

| Dosya | Rol |
| --- | --- |
| Bu README | Ürün özeti, tamamlanan özellikler, kurulum, izinler |
| [AGENTS.md](AGENTS.md) | AI agent indeksi ve mimari kurallar |
| [docs/YASAM_ISLETIM_SISTEMI_PLAN.md](docs/YASAM_ISLETIM_SISTEMI_PLAN.md) | Sıradaki işler (boş; N tamam) |

Çekirdek + H–N tamam. Room **5** (güncel şema; migration yok, destructive recreate), yedek **v16**.

## Özellikler

### Yaşam öğeleri
- **Görev / etkinlik / hatırlatma / not / alışkanlık** (`LifeItemKind`); formda tür seçici
- Alt görevler, yıldız, arşiv, tahmini süre (`estimatedMinutes`), enerji etiketi (`contextTag`)
- Tekrarlayan öğeler; birden fazla hatırlatma offset’i
- Hızlı ekleme (doğal dil + sesli: `yarın 15:00 doktor`, `alışkanlık su`, `eve gelince süt`, `@anne ara`)
- **Günlük** (`journal_entries`); Bugün hub’da “bugünün günlüğü”; FAB’dan da
- **Ekler** (`attachments`): app files kopyası; görev/kişi/varlık/proje FK; yedekte dosya içeriği
- Paylaşılan liste **alışveriş / checklist** şablonları
- Not → göreve çevirme; rutin şablonları (sabah / akşam)
- Alışkanlık tamamlaması `habit_logs` üzerinden (görev tamamlamadan ayrı)
- İlaç / doz alanları + doz penceresi / kaçırma durumu (hatırlatma dili; tıbbi cihaz / teşhis iddiası yok)
- **GTD**: `inbox` / `next` / `waiting` / `someday` (scheduled = NEXT veya WAITING)
- Görev bağımlılığı: `blockedByTaskId` (engellenen tamamlamada uyarı)

### Organizasyon (Faz H) ve hedefler (Faz J)
- **Projeler** (`projects` + `tasks.projectId`); form ve Bugün/Alanlar filtre
- **Hedefler** (`goals`: metrik, dönem, `categoryId`, isteğe bağlı `projectId` / `linkedHabitId`); ilerleme habit log veya proje görevlerinden
- Alanlar dashboard: açık proje, hedef ilerleme, haftalık yük
- Global arama + komut paleti (görev, kişi, varlık, proje, hedef, alan)
- Haftalık **life review** sihirbazı

### Bugün, Plan, Alanlar
- **Bugün** hub: gecikenler, görevler, etkinlikler, alışkanlıklar, not inbox, bağlamlı hatırlatmalar, iletişim / bakım şeritleri, yük özeti
- **Plan** tek sekmede Takvim | Ajanda; geniş ekranda takvim + liste
- Zaman blokları (`estimatedMinutes` / EVENT) ve haftalık yoğunluk ısı şeridi
- Takvimde etkinlik ve **doğum günü** işaretleri
- **Alanlar** yaşam alanı omurgası; **Daha fazla** hub (İnsanlar, Varlıklar, Finans, Projeler, Yerler, paylaşılan listeler, yedek, ayarlar)
- FAB **Oluştur** menüsü: görev / alışkanlık / etkinlik / hatırlatma / not / kişi / varlık / proje / hedef / günlük
- Odak modu (tek taahhüt + zamanlayıcı); haftalık içgörü (yargılamayan dil)
- İnsanlar ve Varlıklar (bağ + bakım / fatura hatırlatması; **Contacts import** + birleştirme / geri alma)
- Paylaşılan listeler (sahip/üye, davet süresi/yenileme; ince **aile panosu**; sosyal feed yok)

### Yerler ve takvim (Faz I)
- **Yer kartları** (`places`: Ev / İş / özel); eski geofence Ev/İş tercihleri migrate edilir
- Konum (geofence) hatırlatmalarında kayıtlı yerlerden seçim
- **ICS** dosya içe ve dışa aktarma
- **CalendarContract** opt-in cihaz takvimi senkronu (çakışma: son yazan veya takvim-birincil; kapalıyken I/O yok)

### Finans ve sağlık (Faz L)
- **Finans panosu**: tekrarlayan Finans alanı TASK’ları + `CreateBillReminderUseCase`
- İnce **`expense_logs`** (tam muhasebe / banka agregasyonu değil)
- Fiş **OCR** (ML Kit on-device; kullanıcı onayından sonra kayıt)
- **Health Connect** opt-in → Bugün habit bağlamında adım; kapalıyken okuma yok
- İlaç programı cilası: `doseWindowMinutes` + yaklaşıyor / doz zamanı / pencere geçti / alındı

### Bildirimler ve bağlam
- Exact alarm; bildirimden ertele / tamamla
- Konum (geofence), Wi‑Fi SSID ve **Bluetooth / araç** bağlamlı hatırlatmalar; sessiz saatler
- Günlük digest; widget ile aynı truth

### Veri, yedek ve süreklilik
- Room + DataStore; internet gerekmez. Şema değişince yerel DB yeniden oluşur — süreklilik yedek/sync ile
- JSON yedek **v16** (Contacts lookup/batch + shared list membership/expiry) ve .ics içe/dışa aktarma
- Opt-in şifreli yedek (PBKDF2 + AES-GCM zarf)
- Opt-in sync: **SAF DocumentTree** veya **WebDAV** (varsayılan kapalı; yerel-only her zaman) + **WorkManager otomatik sync** + pull’da **çakışma önizleme** (onaylı restore)
- **Android Auto Backup** kuralları (Room + DataStore; sync secrets hariç)
- Tema, dinamik renk, quiet hours, uygulama kilidi (biyometri)

### Widget, kısayollar ve platform (Faz M)
- Glance **Bugün** widget’ı: özet, habit toggle, Bugün / Odak / Günlük deep link
- Launcher kısayolları + **App Functions** (ekle, özetle, odak, journal)

## Mimari

```
UI (Compose)  →  ViewModel (TaskUiState / TaskUserAction)
                      ↓
                 Domain (UseCase + modeller)
                      ↓
                 Data (Repository → Room / DataStore)
```

- **MVVM + UDF**: `TaskUiState` / `TaskUserAction` / `TaskUserMessage`
- **Navigation 3**: üst seviye sekmeler + ikincil rotalar (`NavDisplay`)
- **Domain**: UI Room entity görmez
- **Hilt**, bildirim coordinator’ları, Glance widget

| Paket | Rol |
| --- | --- |
| `ui/` | Ekranlar, bileşenler, ViewModel, navigasyon, tema |
| `domain/` | Modeller, use case’ler, repository arayüzleri |
| `data/` | Room, mapper, repository, backup, sync, calendar, preferences |
| `notification/` | Alarm, geofence, Wi‑Fi, Bluetooth, digest |
| `widget/` | Bugün widget’ı |
| `appfunctions/` | App Functions (ekle / özet / odak / journal) |
| `di/` | Hilt modülleri |

## Teknolojiler

| Alan | Seçim |
| --- | --- |
| Dil | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Navigasyon | Navigation 3 |
| DI | Hilt |
| Veritabanı | Room |
| Ayarlar | DataStore Preferences |
| Asenkron | Coroutines + Flow |
| Widget | Glance AppWidget |
| Arka plan | WorkManager (opt-in otomatik G1 sync) |
| Agent / kısayol | App Functions + launcher shortcuts |
| Güvenlik | BiometricPrompt; sync parolası EncryptedSharedPreferences |
| Build | AGP 9.x (built-in Kotlin), KSP, Compose BOM, R8 + Baseline Profiles |

## Modüller

| Modül | Açıklama |
| --- | --- |
| `:app` | Ana uygulama |
| `:baseline-profile` | Baseline Profile üretimi |

## Gereksinimler

- Android Studio (güncel)
- JDK 17
- minSdk 36 (Android 16+)
- compileSdk / targetSdk 37

## Kurulum

```bash
git clone <repository-url>
cd Reminder_Android
```

1. Projeyi Android Studio’da açın
2. Gradle sync tamamlayın
3. Emülatör veya cihazda Run ile çalıştırın

## Kullanım özeti

1. **Bugün** hub’dan güne bakın; hızlı ekleme veya form ile öğe oluşturun
2. Plan’da gün seçin veya Ajanda ile yaklaşanlara bakın; Alanlar / proje / GTD ile filtreleyin
3. Daha fazla → İnsanlar / Varlıklar / Finans / Projeler / Yerler / Paylaşılan listeler
4. Yedekleme: düz JSON, şifreli zarf veya .ics (içe/dışa)
5. Ayarlar: tema, kilit, konum hatırlatma, quiet hours, isteğe bağlı sync klasörü, isteğe bağlı cihaz takvimi / Health Connect
6. İsteğe bağlı Bugün widget’ı ve launcher kısayolları

## İzinler

| İzin | Amaç |
| --- | --- |
| `POST_NOTIFICATIONS` | Hatırlatma bildirimleri |
| `SCHEDULE_EXACT_ALARM` | Tam zamanlı alarm |
| `RECEIVE_BOOT_COMPLETED` | Açılış sonrası alarmları yeniden kurma |
| `ACCESS_FINE_LOCATION` / arka plan konum | Bağlamlı (geofence) hatırlatmalar — Ayarlar’dan |
| `NEARBY_WIFI_DEVICES` | Wi‑Fi SSID bağlam tetikleri (`neverForLocation`) |
| `READ_CALENDAR` / `WRITE_CALENDAR` | Opt-in cihaz takvimi senkronu — Ayarlar’dan |
| `READ_CONTACTS` | Opt-in rehber → İnsanlar import (birleştirme / geri alma) |
| `INTERNET` | Opt-in WebDAV sync — Ayarlar’dan |
| `health.READ_STEPS` | Opt-in Health Connect adım bağlamı — Ayarlar’dan |
| `WAKE_LOCK` | Bildirim anında cihazı uyandırma |
| `VIBRATE` | Titreşim |
| `USE_BIOMETRIC` | Uygulama kilidi |

## Testler

```bash
./gradlew :app:testDebugUnitTest
```
