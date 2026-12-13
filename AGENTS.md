# LifeOS — Proje ve AI kuralları

Bu dosya LifeOS’un mimari kararlarını ve IDE/ajan çalışma kurallarını tanımlar. Değişiklikleri mevcut Kotlin, Compose ve Android mimarisiyle uyumlu tut.

## Çalışma biçimi

- İlgili kodu, testleri ve dokümanları incele. Düzenleme öncesi çalışma ağacındaki mevcut farklara bak ve kullanıcı değişikliklerini koru.
- İstenen davranışı mevcut giriş noktalarından uygula. Var olan bileşenleri, use case’leri ve adaptörleri uygun olduklarında yeniden kullan. Farkı görev kapsamıyla sınırlı tut.
- Değişen davranışı hedefli test veya kontrolle doğrula. Sonuçta çalıştırılan kontrolleri ve doğrulanamayan noktaları belirt.

## Doküman haritası

| Dosya | Ne zaman oku |
| --- | --- |
| [README.md](README.md) | Ürün durumu, tamamlanan fazlar, kurulum ve izinler |
| [Geliştirme planı](docs/YASAM_ISLETIM_SISTEMI_PLAN.md) | Sıradaki işler ve ürün kapsamı |
| [app/build.gradle.kts](app/build.gradle.kts) ve [sürüm kataloğu](gradle/libs.versions.toml) | Paket, SDK ve bağımlılık sürümleri |
| [TaskDatabase.kt](app/src/main/java/com/example/lifeos/data/local/TaskDatabase.kt) ve [BackupFormats.kt](app/src/main/java/com/example/lifeos/domain/backup/BackupFormats.kt) | Room şeması ve JSON yedek biçiminin güncel sürümleri |

## Stack (özet)

- Kotlin, Jetpack Compose, Material 3
- MVVM + UDF (`TaskUiState` / `TaskUserAction` / `TaskUserMessage` in state)
- Navigation 3: multiple back stacks (Bugün/Plan/Alanlar/Daha fazla), `Navigator`, SaveableState + ViewModelStore entry decorators
- Domain UseCase + Room / DataStore (Hilt)
- Exact alarm bildirimleri, Glance widget, App Functions ve SAF üzerinden JSON yedek (isteğe bağlı PBKDF2/AES-GCM zarfı)
- Opt-in eşitleme `GatedSyncTransport` üzerinden SAF DocumentTree veya WebDAV kullanır. WorkManager gönderimi ve onaylı geri yükleme için mevcut eşitleme akışını kullan.
- Edge-to-edge (`enableEdgeToEdge` + `adjustResize` + Scaffold insets)
- Adaptive: `NavigationSuiteScaffold` (bar/rail) + geniş ekranda takvim iki panel
- Baseline/Startup Profiles: `:baseline-profile` → `:app:generateBaselineProfile`
- AGP built-in Kotlin, Compose BOM, KSP, release R8 `optimization` ve JDK 17 toolchain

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

## UDF + MVVM

- Route, ilgili ViewModel’i veya üst navigasyon akışının sağladığı state ve aksiyonları kullanır. Yeniden kullanılabilir composable’lara state ve callback geçir.
- ViewModel ekran durumunu `StateFlow` ile sunar. Görev akışında mevcut `TaskUiState` ve `stateIn` + `WhileSubscribed(5_000)` düzenini koru.
- Görev aksiyonlarını sealed `TaskUserAction` ile `viewModel.onAction(...)` üzerinden işle. Repository erişimini ViewModel veya UseCase üzerinden yap.
- Kullanıcı mesajını state içinde modelle. Görev snackbar’ını `uiState.userMessage` üzerinden göster ve işlendikten sonra `UserMessageShown` ile temizle.
- Flow’ları `collectAsStateWithLifecycle()` ile topla.

```kotlin
// ❌ BAD — Compose içinde repository; VM’i alt ağaca geçirme; Channel event
@Composable fun Screen(repo: TaskRepository) { … }
_events.send(TaskUiEvent.BackupFailed)

// ✅ GOOD
@Composable fun MainScreenContent(
    uiState: TaskUiState,
    onAction: (TaskUserAction) -> Unit,
) { … }
```

## Doküman senkronu

- Kullanıcıya yansıyan özellik veya faz tamamlandığında plan maddesini çıkar ve sonucu README’deki ürün durumuna ekle.
- Room veya yedek sürümü değiştiğinde README’deki ilgili bilgiyi güncelle. Mimari ya da çalışma kuralı değiştiğinde ilgili `AGENTS.md` maddesini güncelle.

## Yeni özellik kontrol listesi

1. Planı ve mevcut modeli incele. Zamanlı öğelerde mevcut türü veya alanı, bağımsız verilerde ayrı tabloyu değerlendir. Planın kapsam kararlarına uy.
2. İhtiyaca göre domain modeli, UseCase veya repository arayüzünü ekle. Veri uygulamasını mapper ve Hilt bağlamasıyla tamamla.
3. Room şeması ve yedek biçimi için sürüm değişikliklerini ayrı değerlendir. Kalıcı kullanıcı verisi için dışa aktarma, eski yedeği içe aktarma ve G1 eşitleme kapsamını kontrol et.
4. İsteğe bağlı entegrasyonları veri adaptörü ve mevcut tercih/izin akışı üzerinden bağla. Kapalıyken dış veri erişimini veya arka plan işini başlatma.
5. UI davranışını ViewModel state ve aksiyonlarına bağla. Material 3, string kaynakları ve mevcut bildirim, widget veya eşitleme akışlarını kullan.
6. Yeni veya değişen domain mantığını JVM unit test ile doğrula. Kullanıcıya dönük davranışı plan maddesindeki kabul ölçütlerine göre kontrol et. Değişiklik yedek, eşitleme, bildirim veya izin akışını etkiliyorsa ilgili doğrulama senaryolarını çalıştır. İlgili dokümanları aynı değişiklikte güncelle.

## Compose + Material 3 (`ui/`)

- Renk, tipografi, şekil: `ui/theme` — hardcoded renk / font ekleme.
- Material 3: `MaterialTheme`, `Scaffold`, `TopAppBar`, `FloatingActionButton`, dialogs.
- Edge-to-edge: `enableEdgeToEdge()` + Manifest `windowSoftInputMode=adjustResize`.
- Listelerde Scaffold `innerPadding` değerini `contentPadding` ve `consumeWindowInsets` ile uygula. Klavye gerektiğinde IME insets’ini ele al ve iç içe bileşenlerde aynı inset’i iki kez uygulamaktan kaçın.
- Üst düzey sekmeler: `NavigationSuiteScaffold` (telefon bar / tablet rail). Özel `HomeTabSelector` geri getirme.
- Geniş pencere: takvim + görev listesi yan yana (`currentWindowAdaptiveInfo`).
- Config change: `rememberSaveable`; scroll: `rememberLazyListState`.
- Startup: ana içerikte `ReportDrawn` / `ReportDrawnWhen`.
- Tema: `ThemeMode` + DataStore; yeni tema baypas’ı yazma.
- Ekranlar `ui/screens`, parçalar `ui/components`. Widget UI Glance (`widget/`); Compose Material API’lerini Glance’e kopyalama.

```kotlin
// ❌ BAD
Text("Başlık", color = Color(0xFF6750A4))

// ✅ GOOD
Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
```

## Erişilebilirlik (`ui/`)

- Etkileşimli ikon: `contentDescription = stringResource(...)`. Dekoratif: `null`.
- Hardcoded TR/EN yerine `res/values/strings.xml`.
- Etkileşimli öğelerde en az `48.dp` dokunma hedefi sağla. Standart bileşenlerin erişilebilirlik semantiğini koru ve yalnızca gerektiğinde tamamla.

```kotlin
// ❌ BAD
Icon(Icons.Default.Delete, contentDescription = "Sil")

// ✅ GOOD
Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
```

## Coroutines & UI events (`ui/`)

- Uzun işler `viewModelScope.launch`; GlobalScope yok.
- Snackbar: sealed `TaskUserMessage` (string resource ID / lokalize string değil); UI `stringResource` ile çevirir.
- Gösterince `TaskUserAction.UserMessageShown` → `userMessage = null`.
- ViewModel’e `Context` / `Resources` koyma.
- `collectAsStateWithLifecycle()`; `uiState.userMessage` için `LaunchedEffect`.
- Ephemeral UI (filtre, dropdown) Compose `remember` ile kalabilir.

```kotlin
// ❌ BAD
_events.send(BackupFailed)
uiState.copy(userMessage = "Yedek başarısız")

// ✅ GOOD
controls.update { it.copy(userMessage = TaskUserMessage.BackupFailed) }
onAction(TaskUserAction.UserMessageShown)
```

## Domain & Data

- Domain: saf Kotlin; `domain/model`, `domain/repository`. UseCase `operator fun invoke`. Calculator’lar pure. Tarih: `java.time`.
- Entity + Dao yalnızca `data/local`. Mapping: `data/mapper/EntityMappers`.
- Room şeması değiştiğinde `TaskDatabase` sürümünü artır ve projenin `fallbackToDestructiveMigration` kararını koru. Bu geçiş yerel veritabanını yeniden oluşturur. Veri sürekliliği JSON yedek ve G1 eşitleme ile sağlanır.
- Gözlemlenen sorgularda `Flow`, tek seferlik sorgu ve yazmalarda `suspend` kullan. Kullanıcı tercihlerini DataStore’da, eşitleme parolalarını mevcut `SyncSecretsStore` üzerinden tut.

```kotlin
// ❌ BAD
class AddTaskUseCase(private val dao: TaskDao)

// ✅ GOOD
class AddTaskUseCase(private val taskRepository: TaskRepository)
```

## Yedek & URI güvenliği (`data/backup`, `data/sync`)

- JSON kök: `version`, `exportedAt`, `categories`, `tasks` (`BackupFormats.VERSION`).
- Şifreli zarf (opt-in): `format=yasam-encrypted-backup` + PBKDF2/AES-GCM; düz import kırılmaz.
- JSON yedek biçimi değiştiğinde `BackupFormats.VERSION` değerini artır. Yeni alanlara eski yedekler için varsayılan değer ver ve desteklenen sürümden daha yeni içeriği reddet.
- Yeni ekleri ayrı konumlara yaz ve kayıtları `database.withTransaction` içinde değiştir. İşlem başarısız olursa yeni dosyaları temizle. Commit sonrası eski ekleri temizle ve alarmları yeniden planla.
- Yedek ve klasör eşitleme hedeflerine kullanıcının seçtiği SAF `Uri` üzerinden eriş. Sonradan tekrar kullanılacak URI’ler için kalıcı erişim izni al. Ek dosyalarını uygulamaya özel depoda tut.
- Eşitleme parolalarını `SyncSecretsStore` üzerinden yönet ve gizli değerleri loglardan uzak tut.
- Otomatik gönderimde yalnızca boş hedefe veya hedefte bu cihazın son gönderdiği ya da onaylayarak aldığı kopya varsa yaz. Uzak kopyayı yerelde geri yüklemeden önce önizleme ve kullanıcı onayı al.
- Parse hataları → `TaskUserMessage.BackupFailed`.

```kotlin
// ❌ BAD
File("/sdcard/backup.json").writeText(json)

// ✅ GOOD
context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
```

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

```kotlin
// ❌ BAD — Compose Material
Text("Bugün", style = MaterialTheme.typography.titleMedium)

// ✅ GOOD — Glance
Text(text = "Bugün", style = TextStyle(fontWeight = FontWeight.Bold))
```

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

```kotlin
// ❌ BAD
implementation("androidx.compose.material3:material3:1.4.0")

// ✅ GOOD
implementation(platform(libs.androidx.compose.bom))
implementation(libs.androidx.compose.material3)
```

## Testler

- Domain calculator / UseCase: JVM unit test (`app/src/test`) öncelikli. Instrumented yalnızca cihaz gerektiren davranış.
- JUnit4 + `org.junit.Assert`; kotest / mockk şart değilse ekleme.
- Fake repository; deterministik `java.time` (`LocalDate.of`); `LocalDate.now()` yok.
- Yeni UseCase ve calculator testlerini aynı pakette `*Test` adıyla yaz.
- Değişen davranış için önce ilgili testleri çalıştır. JVM paketi için `:app:testDebugUnitTest`, lint için `:app:lintDebug` kullan. Yalnızca doküman değiştiğinde farkı ve değişen bağlantıları kontrol et.

```kotlin
val repository = FakeTaskRepository()
val result = useCase(AddTaskParams(date = LocalDate.of(2026, 3, 10), …))
assertEquals(1, repository.inserted.size)
```

### Riskli akışlarda doğrulama senaryoları

- **Yedek ve geri yükleme.** Desteklenen eski bir yedeğin açıldığını ve sonradan eklenen alanların beklenen varsayılan değerleri aldığını doğrula. Geri yükleme commit öncesinde kesilirse mevcut kayıtların ve eklerin erişilebilir kaldığını kontrol et.
- **Eşitleme.** Uzak kopya bu cihazın son gönderdiği veya kullanıcı onayıyla geri yüklediği kopyadan farklıysa otomatik gönderimin uzak kopyayı koruduğunu ve akışın manuel inceleme gerektirdiğini doğrula.
- **Bildirim ve izinler.** Bildirim veya kesin alarm izni reddedildiğinde ya da sonradan kaldırıldığında uygulamanın çalışmaya devam ettiğini ve ayarlardan dönünce gösterilen izin durumunun yenilendiğini doğrula. Saat dilimi değişikliğinden sonra etkilenen hatırlatmaların beklenen zamanda tetiklenecek şekilde yeniden planlandığını kontrol et.

## Yapma

- Compose içinde repository / Dao çağırma
- Version’ı `build.gradle.kts` içine hardcode etme
- kapt ekleme (KSP kullan)
- Glance içinde Compose Material API kullanma
- Yedek / sync için ham `File` yolu yazma (SAF `Uri`)
- Parola / anahtar loglama veya düz metin DataStore’a yazma
- Java kaynağı ekleme
- Genel sosyal feed / beğeni grafiği; tam e-posta istemcisi; tam banka agregasyonu
