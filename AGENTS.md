# LifeOS — Proje ve AI kuralları

Bu dosya LifeOS’un mimari kararlarını ve IDE/ajan çalışma kurallarını tanımlar. Değişiklikleri mevcut Kotlin, Compose ve Android mimarisiyle uyumlu tut.

## Çalışma biçimi

- İlgili kodu, testleri ve dokümanları incele. Düzenleme öncesi çalışma ağacındaki mevcut farklara bak ve kullanıcı değişikliklerini koru.
- İstenen davranışı mevcut giriş noktalarından uygula. Var olan bileşenleri, use case’leri ve adaptörleri uygun olduklarında yeniden kullan. Farkı görev kapsamıyla sınırlı tut.
- Araç keşfini gereken araçlarla sınırla. Aramayı ilgili paket ve sembollerden başlat. Dosyanın tamamını, daha geniş bağlam karar için gerektiğinde oku.
- İlgili düzenlemeleri tamamla, değişiklik farkını ve `git diff --check` sonucunu incele, ardından hedefli doğrulamayı çalıştır. Tam test paketi ve lint için aşağıdaki Testler bölümünü izle.
- Derleme ve test çıktılarında sonuçları, test sayılarını ve ilgili hataları özetle. Ayrıntılı günlükleri hata teşhisi gerektiğinde aç.
- Değişen davranışı hedefli test veya kontrolle doğrula. Sonuçta çalıştırılan kontrolleri ve doğrulanamayan noktaları belirt.

## Doküman haritası

| Dosya | Ne zaman oku |
| --- | --- |
| [README.md](README.md) | Ürün durumu, tamamlanan fazlar, kurulum ve izinler |
| [app/build.gradle.kts](app/build.gradle.kts) ve [sürüm kataloğu](gradle/libs.versions.toml) | Paket, SDK ve bağımlılık sürümleri |
| [TaskDatabase.kt](app/src/main/java/com/example/lifeos/data/local/TaskDatabase.kt) ve [BackupFormats.kt](app/src/main/java/com/example/lifeos/domain/backup/BackupFormats.kt) | Room şeması ve JSON yedek biçiminin güncel sürümleri |

## Stack

- Kotlin, Jetpack Compose, Material 3, Room ve DataStore. Sistem entegrasyonları arasında App Functions bulunur.
- Navigation 3, `Navigator` ve SaveableState + ViewModelStore entry decorator’larıyla Bugün, Plan, Alanlar ve Daha fazla sekmelerinin geri yığınlarını ayrı tutar.

## Katmanlar

```
ui/ (Compose + ViewModel) → domain/ (modeller, UseCase, repository arayüzleri)
data/ (Room, DataStore, repository uygulamaları) → domain/
di/ → Hilt ile arayüzleri uygulamalara bağlar
```

- ViewModel domain modellerini ve UseCase/repository arayüzlerini kullanır. Room entity, DAO ve converter’lar veri katmanında kalır.
- Domain saf Kotlin kalır. Android ve Room erişimini veri katmanında veya ilgili platform paketinde kapsülle.
- Room ile domain modelleri arasındaki dönüşümleri `data/mapper` altında tut.
- Bildirim ve widget yan etkileri `notification/` ve `widget/` paketlerinde kalır. Bunları mevcut coordinator ve refresher üzerinden tetikle.

## UDF + MVVM (`ui/`)

- Route, ilgili ViewModel’i veya üst navigasyon akışının sağladığı state ve aksiyonları kullanır. Yeniden kullanılabilir composable’lara state ve callback geçir.
- ViewModel ekran durumunu `StateFlow` ile sunar. Görev akışında `TaskUiState` ve `stateIn` + `WhileSubscribed(5_000)` düzenini koru. Flow’ları `collectAsStateWithLifecycle()` ile topla.
- Görev aksiyonlarını sealed `TaskUserAction` ile `viewModel.onAction(...)` üzerinden işle. Repository erişimini ViewModel veya UseCase üzerinden yap.
- Snackbar mesajını state içinde sealed `TaskUserMessage` olarak tut. UI, `uiState.userMessage` değerini `LaunchedEffect` ile işler ve `stringResource` ile yerelleştirir. Gösterimden sonra `TaskUserAction.UserMessageShown` ile `userMessage` değerini temizle.
- Uzun işleri `viewModelScope.launch` ile başlat. ViewModel’e `Context` veya `Resources` koyma. Filtre ve dropdown gibi geçici UI durumları Compose `remember` ile kalabilir.

## Doküman senkronu

- Kullanıcıya yansıyan özellik tamamlandığında sonucu README’deki ürün durumuna ekle.
- Room veya yedek sürümü değiştiğinde README’deki ilgili bilgiyi güncelle. Mimari ya da çalışma kuralı değiştiğinde ilgili `AGENTS.md` maddesini güncelle.

## Yeni özellik kontrol listesi

1. Görev tanımını ve mevcut modeli incele. Zamanlı öğelerde mevcut `LifeItemKind` türlerini ve alanlarını kullan. Bağımsız veriler için ayrı tabloyu değerlendir.
2. Kullanıcıya dönük akış için bir veya iki gözlemlenebilir kabul ölçütü belirle ve doğrula. Akış bir hatadan sonra sürdürülebiliyorsa bunu ölçütlerden birine ekle.
3. Room şeması ve yedek biçimi için sürüm değişikliklerini ayrı değerlendir. Kalıcı kullanıcı verisi için dışa aktarma, eski yedeği içe aktarma ve G1 eşitleme kapsamını kontrol et.
4. İsteğe bağlı entegrasyonları veri adaptörü ve mevcut tercih/izin akışı üzerinden bağla. Kapalıyken dış veri erişimini veya arka plan işini başlatma.

## Compose + Material 3 (`ui/`)

- Renk, tipografi, şekil: `ui/theme` — hardcoded renk / font ekleme.
- Material 3: `MaterialTheme`, `Scaffold`, `TopAppBar`, `FloatingActionButton`, dialogs.
- Edge-to-edge: `enableEdgeToEdge()` + Manifest `windowSoftInputMode=adjustResize`.
- Listelerde Scaffold `innerPadding` değerini `contentPadding` ve `consumeWindowInsets` ile uygula. Klavye gerektiğinde IME insets’ini ele al ve iç içe bileşenlerde aynı inset’i iki kez uygulamaktan kaçın.
- Üst düzey sekmeler: `NavigationSuiteScaffold` (telefon bar / tablet rail). Özel `HomeTabSelector` geri getirme.
- Her ekranın tek bir ana amacı olsun. Yeni araçları ilgili alan veya mevcut akış içinden aç. Dosya ekleme işlemini ilgili formda sun.
- Geniş pencere: takvim + görev listesi yan yana (`currentWindowAdaptiveInfo`).
- Config change: `rememberSaveable`; scroll: `rememberLazyListState`.
- Startup: ana içerikte `ReportDrawn` / `ReportDrawnWhen`.
- Tema: `ThemeMode` + DataStore; yeni tema baypas’ı yazma.
- Ekranları `ui/screens`, yeniden kullanılabilir parçaları `ui/components` altında tut.

## Erişilebilirlik (`ui/`)

- Etkileşimli ikon: `contentDescription = stringResource(...)`. Dekoratif: `null`.
- Hardcoded TR/EN yerine `res/values/strings.xml`.
- Etkileşimli öğelerde en az `48.dp` dokunma hedefi sağla. Standart bileşenlerin erişilebilirlik semantiğini koru ve yalnızca gerektiğinde tamamla.

## Domain & Data

- Domain: saf Kotlin; `domain/model`, `domain/repository`. UseCase `operator fun invoke`. Calculator’lar pure. Tarih: `java.time`.
- Entity + Dao yalnızca `data/local`. Mapping: `data/mapper/EntityMappers`.
- Günlük kayıtlarını `journal_entries` tablosunda tut. Fatura ve abonelik hatırlatmalarında Finans alanındaki mevcut tekrarlayan görev modelini ve `CreateBillReminderUseCase` akışını kullan.
- Room şeması değiştiğinde `TaskDatabase` sürümünü artır. 11 → 12 geçişi mevcut kayıtları korur. Migration yolu olmayan sürümler için `fallbackToDestructiveMigration` geçerlidir. Veri sürekliliği için JSON yedek ve G1 eşitleme de kullanılabilir.
- Gözlemlenen sorgularda `Flow`, tek seferlik sorgu ve yazmalarda `suspend` kullan. Kullanıcı tercihlerini DataStore’da tut.

## Yedek & URI güvenliği (`data/backup`, `data/sync`)

- JSON kök: `version`, `exportedAt`, `categories`, `tasks` (`BackupFormats.VERSION`).
- Şifreli zarf (opt-in): `format=yasam-encrypted-backup` + PBKDF2/AES-GCM; düz import kırılmaz.
- JSON yedek biçimi değiştiğinde `BackupFormats.VERSION` değerini artır. Yeni alanlara eski yedekler için varsayılan değer ver ve desteklenen sürümden daha yeni içeriği reddet.
- Yeni ekleri ayrı konumlara yaz ve kayıtları `database.withTransaction` içinde değiştir. İşlem başarısız olursa yeni dosyaları temizle. Commit sonrası eski ekleri temizle ve alarmları yeniden planla.
- Yedek ve klasör eşitleme hedeflerine kullanıcının seçtiği SAF `Uri` üzerinden eriş. Sonradan tekrar kullanılacak URI’ler için kalıcı erişim izni al. Ek dosyalarını uygulamaya özel depoda tut.
- Eşitleme için `GatedSyncTransport` üzerinden yalnızca kullanıcı tarafından etkinleştirilen SAF DocumentTree ve WebDAV taşıyıcılarını kullan. WorkManager gönderimi ve onaylı geri yükleme için mevcut eşitleme akışını kullan.
- Eşitleme parolalarını `SyncSecretsStore` üzerinden yönet. Parolaları veya anahtarları loglama ve DataStore’a düz metin olarak yazma.
- Otomatik gönderimde yalnızca boş hedefe veya hedefte bu cihazın son gönderdiği ya da onaylayarak aldığı kopya varsa yaz. Uzak kopyayı yerelde geri yüklemeden önce önizleme ve kullanıcı onayı al.
- Parse hataları → `TaskUserMessage.BackupFailed`.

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

## Hilt (`di/`)

- `@HiltAndroidApp` (`LifeOsApplication`), `@AndroidEntryPoint` (`MainActivity`), `@HiltViewModel`.
- Binding’ler `di/` (`DatabaseModule`, `RepositoryModule`, `WidgetModule`). Yeni repo: domain arayüz + data impl + `RepositoryModule`.
- EntryPoint’e yalnızca widget/boot gibi framework giriş noktalarının ihtiyaç duyduğu API’leri ekle.
- Manuel singleton / Service Locator ekleme.

## Gradle & sürümler

- Bağımlılık ve eklenti sürümlerini [`gradle/libs.versions.toml`](gradle/libs.versions.toml) içinde tut. SDK ve uygulama sürümü değerlerini modülün Gradle dosyasında yönet.
- Compose: BOM platform. Annotation processing: KSP (kapt yok). AGP 9 built-in Kotlin.
- JDK 17 toolchain. Release: AGP 9.3+ `optimization { enable = true }`.
- Baseline Profiles: `:baseline-profile` + `profileinstaller`; üretim `:app:generateBaselineProfile`.

## Testler

- Yeni veya değişen domain mantığını JVM unit test ile doğrula (`app/src/test/`). Cihaz gerektiren davranış için `app/src/androidTest/` kullan.
- JUnit4 + `org.junit.Assert`; kotest / mockk şart değilse ekleme.
- Fake repository; deterministik `java.time` (`LocalDate.of`); `LocalDate.now()` yok.
- Yeni UseCase ve calculator testlerini aynı pakette `*Test` adıyla yaz.
- Değişen davranış için önce ilgili testleri ve değişiklik kapsamındaki doğrulama senaryolarını çalıştır. JVM paketi için `:app:testDebugUnitTest`, lint için `:app:lintDebug` kullan. Yalnızca doküman değiştiğinde farkı ve değişen bağlantıları kontrol et.

### Riskli akışlarda doğrulama senaryoları

- **Yedek ve geri yükleme.** Desteklenen eski bir yedeğin açıldığını ve sonradan eklenen alanların beklenen varsayılan değerleri aldığını doğrula. Geri yükleme commit öncesinde kesilirse mevcut kayıtların ve eklerin erişilebilir kaldığını kontrol et. Room veritabanını yeniden oluşturan bir güncellemeyi yayımlamadan önce eski uygulama sürümünün ürettiği yedeği yeni sürümde geri yükleyerek doğrula.
- **Eşitleme.** Uzak kopya bu cihazın son gönderdiği veya kullanıcı onayıyla geri yüklediği kopyadan farklıysa otomatik gönderimin uzak kopyayı koruduğunu ve akışın manuel inceleme gerektirdiğini doğrula.
- **Bildirim ve izinler.** Bildirim veya kesin alarm izni reddedildiğinde ya da sonradan kaldırıldığında uygulamanın çalışmaya devam ettiğini ve ayarlardan dönünce gösterilen izin durumunun yenilendiğini doğrula. Saat dilimi değişikliğinden sonra etkilenen hatırlatmaların beklenen zamanda tetiklenecek şekilde yeniden planlandığını kontrol et.

## Proje kapsamı

- Yeni kaynak kodu Kotlin ile yaz.
- Genel sosyal feed, beğeni grafiği, tam e-posta istemcisi veya tam banka agregasyonu ekleme.

## Kod haritası

- Kotlin kaynak kökü `app/src/main/java/com/example/lifeos/`. Aşağıdaki paketler bu köke göre verilmiştir.
- Ana navigasyon `ui/navigation/ReminderNavHost`. Bugün ve Plan için `ui/screens/MainScreen` ile `ui/TaskViewModel` üzerinden başla.
- Projeler `ui/catalog/CatalogViewModel`, günlük `ui/journal/JournalViewModel`, ayarlar `ui/settings/SettingsViewModel`.
- Tekrar ve planlama `domain/RepeatOccurrenceCalculator` ve `domain/usecase`.
- Yedek ve eşitleme `data/backup/BackupManager` ve `data/sync/G1AutoSyncWorker`. Eşitleme kuralları `domain/sync` altında.
