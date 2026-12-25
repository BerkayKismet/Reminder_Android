# Derleme ve test

## Hilt (`di/`)

- `@HiltAndroidApp` (`LifeOsApplication`), `@AndroidEntryPoint` (`MainActivity`), `@HiltViewModel`.
- Binding’ler `di/` (`DatabaseModule`, `RepositoryModule`, `WidgetModule`). Yeni repo: domain arayüz + data impl + `RepositoryModule`.
- EntryPoint’e yalnızca widget/boot gibi framework giriş noktalarının ihtiyaç duyduğu API’leri ekle.
- Manuel singleton / Service Locator ekleme.

## Gradle & sürümler

- Bağımlılık ve eklenti sürümlerini [`gradle/libs.versions.toml`](../gradle/libs.versions.toml) içinde tut. SDK ve uygulama sürümü değerlerini modülün Gradle dosyasında yönet.
- Compose: BOM platform. Annotation processing: KSP (kapt yok). AGP 9 built-in Kotlin.
- JDK 17 toolchain. Release: AGP 9.3+ `optimization { enable = true }`.
- Baseline Profiles: `:baseline-profile` + `profileinstaller`; üretim `:app:generateBaselineProfile`.

## Test kuralları

- Yeni veya değişen domain mantığını JVM unit test ile doğrula (`app/src/test/`). Cihaz gerektiren davranış için `app/src/androidTest/` kullan.
- JUnit4 + `org.junit.Assert`; kotest / mockk şart değilse ekleme.
- Saf JVM testlerinde `org.json` için gerçek `org.json:json` kütüphanesi kullanılır. `Context`, Room, DataStore veya `android.util.JsonReader` gereken testler `@RunWith(RobolectricTestRunner::class)` ile emülatörsüz çalışır (SDK 36 ve Hilt'siz `Application`: `app/src/test/resources/robolectric.properties`). Birim testleri Java 21 ile koşar; ilk Robolectric çalışması Android jar'ını indirir.
- ViewModel testlerinde `ui/MainDispatcherRule` kullan; kurucusunda coroutine başlatan ViewModel'i `by lazy` ile oluştur.
- Fake repository; deterministik `java.time` (`LocalDate.of`); `LocalDate.now()` yok.
- Yeni UseCase ve calculator testlerini aynı pakette `*Test` adıyla yaz.

- Özellik değişikliğinde yalnızca ilgili testleri çalıştır. JVM testinde `:app:testDebugUnitTest --tests 'tam.paket.IlgiliTest'` ile sınıfı veya metodu seç. Emülatörde test çalıştırmak için kullanıcının açık isteği gerekir. Hedefli cihaz testlerinde `:app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=tam.paket.IlgiliTest` ile kapsamı daralt.
- Kullanıcı açıkça isterse tam JVM paketi için `:app:testDebugUnitTest`, lint için `:app:lintDebug` kullan.

Genel çalışma kuralları için [AGENTS.md](../AGENTS.md) dosyasına bak.
