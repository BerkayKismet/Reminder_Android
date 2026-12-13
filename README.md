# LifeOS

Kapsamlı kişisel yaşam işletim sistemi. Görev, alışkanlık, etkinlik, hatırlatma, not, kişi, varlık, proje, yer ve paylaşılan listeleri tek çekirdek modelde yönetir; Jetpack Compose + Room ile çevrimdışı çalışır. Sıradaki özellikler: [docs/YASAM_ISLETIM_SISTEMI_PLAN.md](docs/YASAM_ISLETIM_SISTEMI_PLAN.md).

Kısa ad (launcher): **LifeOS**. Paket: `com.example.lifeos`.

## Dokümantasyon

| Dosya | Rol |
| --- | --- |
| Bu README | Ürün özeti, tamamlanan özellikler, kurulum, izinler |
| [AGENTS.md](AGENTS.md) | Proje mimarisi, kod sözleşmeleri ve IDE/ajan çalışma kuralları |
| [docs/YASAM_ISLETIM_SISTEMI_PLAN.md](docs/YASAM_ISLETIM_SISTEMI_PLAN.md) | Sıradaki işler ve ürün kapsamı |

Çekirdek + H–P + **Faz Q** (Q1–Q5) tamam. Room **6** (güncel şema; migration yok, destructive recreate), yedek **v17**.

## Özellikler

### Yaşam öğeleri
- **Görev / etkinlik / hatırlatma / not / alışkanlık** (`LifeItemKind`); formda tür seçici
- Alt görevler, yıldız, arşiv, tahmini süre (`estimatedMinutes`), enerji etiketi (`contextTag`)
- **Yarına bırak** (liste ⋮ / swipe / hub); seçimde bugüne/yarına taşı; formda Bugün / Yarın / Hafta sonu tarih chip’leri
- Tamamlama snackbar **Geri al** (sil undo ile aynı dil)
- Tekrarlayan öğeler; birden fazla hatırlatma offset’i; **Bu seferi atla** (seriyi silmeden; tombstone `isSkipped`)
- Hızlı ekleme (doğal dil + sesli: `yarın 15:00 doktor`, `alışkanlık su`, `eve gelince süt`, `@anne ara`)
- **Günlük** (`journal_entries`); Bugün hub’da “bugünün günlüğü”; FAB’dan da
- **Ekler** (`attachments`): app files kopyası; görev/kişi/varlık/proje FK; yedekte dosya içeriği
- Paylaşılan liste **alışveriş / checklist** şablonları
- Not → göreve çevirme; rutin şablonları (sabah / akşam)
- Alışkanlık tamamlaması `habit_logs` üzerinden (görev tamamlamadan ayrı); isteğe bağlı **haftalık gün hedefi** (`habitTargetPerWeek`, hub’da “3/5 gün”); kaçırılan gün yargısız
- İlaç / doz alanları + doz penceresi / kaçırma durumu (hatırlatma dili; tıbbi cihaz / teşhis iddiası yok)
- **GTD**: `inbox` / `next` / `waiting` / `someday` (scheduled = NEXT veya WAITING)
- Görev bağımlılığı: `blockedByTaskId` (engellenen tamamlamada uyarı)

### Organizasyon (Faz H) ve hedefler (Faz J)
- **Projeler** (`projects` + `tasks.projectId`); form ve Bugün/Alanlar filtre
- **Hedefler** (`goals`: metrik, dönem, `categoryId`, isteğe bağlı `projectId` / `linkedHabitId`); ilerleme habit log veya proje görevlerinden
- Alanlar dashboard: açık proje, hedef ilerleme, haftalık yük
- Üst çubuktan tek global arama. Görev, kişi, varlık, proje, hedef ve alan sonuçları seçilen kaydı açar. Geri dönünce arama sorgusu korunur. Ayarlar, Yedek ve Yerler komutları Plan filtresinden bağımsız çalışır.
- Haftalık **life review** sihirbazı

### Bugün, Plan, Alanlar
- **Bugün** hub: gecikenler (toplu bugüne/yarına), görevler, etkinlikler, alışkanlıklar (üst üste gün), not inbox, bağlamlı hatırlatmalar, iletişim / bakım şeritleri, yük özeti, **bugün bitti** boş hali; tür/rutin chip’ler “Daha fazla” altında
- **Plan** tek sekmede Takvim | Ajanda; geniş ekranda takvim + liste
- Zaman blokları (`estimatedMinutes` / EVENT) ve haftalık yoğunluk ısı şeridi
- Takvimde etkinlik ve **doğum günü** işaretleri
- **Alanlar** yaşam alanı omurgası; **Daha fazla** hub (İnsanlar, Varlıklar, Finans, Projeler, Yerler, paylaşılan listeler, yedek, ayarlar)
- FAB **Oluştur** menüsü: görev / alışkanlık / etkinlik / hatırlatma / not / kişi / varlık / proje / hedef / günlük
- Odak sayacı duraklatılabilir ve sürdürülebilir. Ekran değişiminde ve uygulama yeniden açıldığında oturum korunur. Bugün’deki **Odağa dön** seçeneği kayıtlı oturumu açar. Haftalık içgörü (yargılamayan dil).
- İnsanlar ve Varlıklar (bağ + bakım / fatura hatırlatması; **Contacts import** + birleştirme / geri alma)
- Paylaşılan listeler (sahip/üye, davet süresi/yenileme; ince **aile panosu**; sosyal feed yok)
  - Aile panosu: açık işler + **son tamamlananlar**; **son sync zamanı** + “push yok, klasör/WebDAV” netliği (yerel kopya)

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
- Exact alarm; bildirimden **1 saat / bu akşam / yarın / tamamla**
- Liste swipe ve seçim çubuğunda **bu akşam** erteleme (19:00)
- **Away / tatil** modu: konum·Wi‑Fi·BT susturulur; saatli alarm devam eder
- Bağlam bildiriminde **neden** satırı (Eve vardın / Wi‑Fi / BT)
- Konum (geofence), Wi‑Fi SSID ve **Bluetooth / araç** bağlamlı hatırlatmalar; sessiz saatler
- Günlük digest; widget ile aynı truth

### Veri, yedek ve süreklilik
- Room + DataStore; internet gerekmez. Şema değişince yerel DB yeniden oluşur — süreklilik yedek/sync ile
- JSON yedek **v17** (`habitTargetPerWeek` + `isSkipped`; Contacts lookup/batch + shared list membership/expiry) ve .ics içe/dışa aktarma
- Opt-in şifreli yedek (PBKDF2 + AES-GCM zarf). Düz ve şifreli JSON dosyalarında geri yüklemeden önce yedek tarihi, kayıt ve ek sayıları ile değiştirilecek veri türleri gösterilir. Geri yükleme açık onayla başlar.
- Opt-in sync: **SAF DocumentTree** veya **WebDAV** (varsayılan kapalı). WorkManager, uzak hedef boşsa veya kopya bu cihazın son gönderdiği ya da onaylayarak aldığı kopyaysa şifreli yedek gönderir. Diğer uzak kopyalar manuel inceleme bekler. Uzak kopyayı yerelde geri yüklemek için önizleme ve onay gerekir.
- **Android Auto Backup** kuralları (Room + DataStore; sync secrets hariç)
- Tema, dinamik renk, quiet hours, uygulama kilidi (biyometri)

### Widget, kısayollar ve platform (Faz M)
- Glance **Bugün** widget’ı: özet, görev/alışkanlık tamamla, Bugün / Odak / Günlük deep link
- Launcher kısayolları + **App Functions** (ekle, özetle, odak, journal)

### UX sadeleştirme
- **Daha fazla** bölümünde en fazla üç favori seçilebilir, sıralanabilir ve kaldırılabilir. Tüm araçlar aynı ekrandaki tam listeden açılabilir.
- Hızlı eklemede **Ayrıntılı düzenle**, girilen metin ve zaman bilgisiyle görev formunu açar. Basit mod düzenlenen kaydın gizli tekrar ve bağlantı değerlerini korur.
- Ayarlar’daki Ev ve İş bağlantıları ilgili Yerler kartını açar. Etkilenen hatırlatmalar konum değişikliği onayından önce görünür.
- **Veri yönetimi** Bugün, Ayarlar ve Daha fazla’dan açılır. Yerel yedek ve son başarılı eşitleme tarihleri ayrı görünür. Bağlantı ayarları eşitleme açıldığında gösterilir.
- Bugün’ün başlangıç kartından **Kendi görevimi ekle** ile görev formu açılır veya **Örneklerle başla** ile kartta bir görev ve alışkanlık denenir. **Örnekleri kaldır** kişisel kayıtları korur. Karşılama kartı Ayarlar’dan yeniden açılabilir.
- **Sakin Bugün** ayar grubu: basit mod açılınca Bugün otomatik sakinleşir; hub chip + Ayarlar aynı dil
- Bugün **Sakin Bugün** (varsayılan): günlük/içgörü/rutin şeritleri gizlenebilir; açık gecikende içgörü/life review yok
- Bugün’de **Şimdi ne?** önerisi görev satırında vurgulanır. Geciken işin tarihi ve erteleme düğmeleri aynı satırda görünür. Sırada alışkanlık varsa öneri kartından işaretlenebilir.
- Bugün **odak · 3**: skorlu dilim; kalanlar “Sonra”; **akşam kapanışı** (18:00+, yarına bırak / günlük)
- “Bugün bitti”: sıcak metin + günlük kısayolu
- Yedek nagsi: **3 gün ertele** / **30 gün sorma**; yedek alınca susturma kalkar
- Daha fazla: **Sık kullanılan** (yedek · paylaşılan · insanlar) + **Diğer**
- FAB birincil **Ekle** = görev; **Diğer…** ile alışkanlık/etkinlik/kişi/…
- Formda tür seçici basit modda gizli; QuickAdd NL kind (`randevu` → etkinlik)
- **Gelişmiş yaşam araçları** (varsayılan kapalı): fiş OCR, gider, Health adım, ilaç doz
- Finans panosu **fatura** dilinde; OCR/gider gelişmiş flag ile
- Yedek ekranı 3 adımlık rehber; aile panosu sync/push sınırını açık yazar
- QuickAdd **örnek chip’leri** + parse **ne anlaşıldı** chip/snackbar (sessiz yanlış tarih yok); üst barda **arama**
- Daha fazla’da **yedek** öne alındı; Bugün’de 14 günden eski/yok hatırlatması
- Glance widget: görev **ve** alışkanlık kutudan tamamlanır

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
