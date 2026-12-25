# LifeOS

Kapsamlı kişisel yaşam işletim sistemi. Görev, alışkanlık, etkinlik, hatırlatma, not, kişi, varlık, proje, yer ve paylaşılan listeleri tek çekirdek modelde yönetir; Jetpack Compose + Room ile çevrimdışı çalışır.

Kısa ad (launcher): **LifeOS**. Paket: `com.example.lifeos`.

Arayüz açık temada beyaz yüzeyler ve mavi vurgular, koyu temada lacivert tonlar kullanır.

**Room 41** · **JSON yedek v55** · [Veri geçişleri ve G1 eşitleme](docs/data-backup-sync.md)

## Özellikler

| Konu | Kapsam |
| --- | --- |
| [Kayıt, arama ve düzenleme](docs/features/tasks.md) | Görevler, hızlı ekleme, gelen kutusunu sırayla işleme (AH-F), Türkçe arama soruları ve plan taşıma komutları, etiketler, taslaklar, çöp kutusu, görev adıyla duyurulan işlem menüsü, erişilebilir alt görev onayları ve büyük yazıda kaydırılabilir görev formu |
| [Plan ve takvim](docs/features/planning.md) | Tekrarlar, haftalık uygunluk ve tarih istisnaları (AH-D), çakışan işleri yeniden yerleştirme (AH-E), haftalık yük, çalışma parçaları ve kalan süre (X-B, X-F), ICS ve cihaz takvimi |
| [Bugün, odak ve alışkanlıklar](docs/features/focus.md) | Odak seçimi (X-A), odakla uyumlu Şimdi ne? önerisi (AH-A), alışkanlık takvimi, miktar takibi ve tarih aralığıyla ara verme (X-E), sayaç, kişisel rutinler (X-D), akşam kapanışında yarının hazırlıkları (AH-H), kayıtlı yere göre dışarı çıkma hazırlığı (AH-I), Bugün bölüm sırası (AF-A) ve kısayollar |
| [Projeler, hedefler ve notlar](docs/features/projects.md) | Önkoşullar, kararlar, haftalık değerlendirme ve hedefe zaman ayırma (AH-G), tarihli günlük arşivi, kişisel soru şablonu (Y-A), not defterleri ve seçili Markdown aktarımı (Y-B), çift yönlü not bağlantıları ve satırlardan iş oluşturma (Y-C), not ve günlük sürüm geçmişi (Y-D), sesli not (Y-E), kayıt içinden görsel ve PDF eklerini önizleme (Y-F), belge kırpma ve cihazda çıkarılan metinde arama (Y-G), kişi, proje ve varlık kartlarında konu geçmişi (Y-H) |
| [İnsanlar, varlıklar, finans ve sağlık](docs/features/areas.md) | Kişi kartlarında özel günler, gizli hediye fikirleri, görüşme geçmişi, verilen sözler ve ödünç eşyalar (Z-A ve Z-B), aile panosunda sorumlu atama, haftalık sıra, tek haftalık devir, önizlemeli liste dosyaları, satır uzlaştırma ve paylaşımı durdurma (Z-C, Z-D, Z-E ve Z-G), reyonlu alışveriş ve seçili ürünlerle yeni liste (Z-F), aile takviminde seçili meşgul saatlerden ortak boşluk (Z-H), oda ve kutuya göre ev envanteri ve yazdırılabilir QR etiketleri (AA-A), iade, garanti ve belge yenileme uyarıları (AA-B), tarih ve kilometreye göre bakım defteri (AA-C), evcil hayvan ve bitki bakımını ortak listede yapanıyla izleme (AA-D), giderler, ilaçlar ve Health Connect |
| [Bildirimler, yerler ve widget](docs/features/notifications.md) | Konum, günlük özet, Glance ve App Functions |
| [Veri, yedek ve eşitleme](docs/features/backup-sync.md) | Geri yükleme, yedekten seçili kayıtları ekleriyle kurtarma (AG-C), cihaz değişiminde eksik izin, klasör ve alarm denetimi (AG-D), G1, depolama, gizlilik ve uygulama kilidi |

Çekirdek, H–P ve Q (Q1–Q5) tamamlandı. S1–S3, S5–S10, T1–T11, X2–X3 ve X-A–X-C eklendi.
Room 11’den 40’a kadar ardışık geçişler yerel veriyi korur.

[Açık paketler ve öncelikler](docs/YASAM_ISLETIM_SISTEMI_PLAN.md#öncelikler) · [Proje kuralları ve teknik rehberler](AGENTS.md)

## Mimari

```
UI (Compose + ViewModel) → Domain (UseCase, modeller, repository arayüzleri)
Data (Room, DataStore, repository uygulamaları) → Domain
Hilt → repository arayüzlerini uygulamalarına bağlar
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
| Güvenlik | BiometricPrompt ve eşitleme parolaları için Android Keystore destekli Tink AEAD |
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
5. Ayarlar: tema, kilit, konum hatırlatma, isteğe bağlı sync klasörü, isteğe bağlı cihaz takvimi / Health Connect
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
| `RECORD_AUDIO` | Not düzenleyicisinde **Ses kaydet** seçildiğinde mikrofon erişimi |
| `INTERNET` | Opt-in WebDAV sync — Ayarlar’dan |
| `health.READ_STEPS` | Opt-in Health Connect adım bağlamı — Ayarlar’dan |
| `WAKE_LOCK` | Bildirim anında cihazı uyandırma |
| `VIBRATE` | Titreşim |
| `USE_BIOMETRIC` | Uygulama kilidi |

## Testler

```bash
./gradlew :app:testDebugUnitTest
```
