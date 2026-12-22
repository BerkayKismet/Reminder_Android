# Veri, yedek ve eşitleme

## Domain ve veri katmanı

- Domain: saf Kotlin; `domain/model`, `domain/repository`. UseCase `operator fun invoke`. Calculator’lar pure. Tarih: `java.time`.
- Entity + Dao yalnızca `data/local`. Mapping: `data/mapper/EntityMappers`.
- Günlük kayıtlarını `journal_entries` tablosunda tut. Fatura ve abonelik hatırlatmalarında Finans alanındaki mevcut tekrarlayan görev modelini ve `CreateBillReminderUseCase` akışını kullan.
- Room şeması değiştiğinde `TaskDatabase` sürümünü artır. 11 → 12 → 13 → 14 → 15 → 16 → 17 → 18 → 19 → 20 geçişleri mevcut kayıtları korur. Migration yolu olmayan sürümler için `fallbackToDestructiveMigration` geçerlidir. Veri sürekliliği için JSON yedek ve G1 eşitleme de kullanılabilir.
- Gözlemlenen sorgularda `Flow`, tek seferlik sorgu ve yazmalarda `suspend` kullan. Kullanıcı tercihlerini DataStore’da tut.

## Yedek ve URI güvenliği

- JSON kök: `version`, `exportedAt`, `categories`, `tasks` (`BackupFormats.VERSION`).
- Şifreli zarf (opt-in): `format=yasam-encrypted-backup` + PBKDF2/AES-GCM; düz import kırılmaz.
- Proje kilometre taşları, bağlı görev kimlikleriyle birlikte proje kaydında ve v34 JSON yedeğinin proje bölümünde saklanır. Eski yedekler ve Room kayıtları boş kilometre taşı listesiyle açılır. G1 aynı yedek yükünü paylaşır.
- JSON yedek biçimi değiştiğinde `BackupFormats.VERSION` değerini artır. Yeni alanlara eski yedekler için varsayılan değer ver ve desteklenen sürümden daha yeni içeriği reddet.
- Yeni ekleri ayrı konumlara yaz ve kayıtları `database.withTransaction` içinde değiştir. İşlem başarısız olursa yeni dosyaları temizle. Commit sonrası eski ekleri temizle ve alarmları yeniden planla.
- Yedek ve klasör eşitleme hedeflerine kullanıcının seçtiği SAF `Uri` üzerinden eriş. Sonradan tekrar kullanılacak URI’ler için kalıcı erişim izni al. Ek dosyalarını uygulamaya özel depoda tut.
- Eşitleme için `GatedSyncTransport` üzerinden yalnızca kullanıcı tarafından etkinleştirilen SAF DocumentTree ve WebDAV taşıyıcılarını kullan. WorkManager gönderimi ve onaylı geri yükleme için mevcut eşitleme akışını kullan.
- Eşitleme parolalarını `SyncSecretsStore` üzerinden yönet. Parolaları veya anahtarları loglama ve DataStore’a düz metin olarak yazma.
- Otomatik gönderimde yalnızca boş hedefe veya hedefte bu cihazın son gönderdiği ya da onaylayarak aldığı kopya varsa yaz. Uzak kopyayı yerelde geri yüklemeden önce önizleme ve kullanıcı onayı al.
- Parse hataları → `TaskUserMessage.BackupFailed`.

## Doğrulama senaryoları

- **Yedek ve geri yükleme.** Desteklenen eski bir yedeğin açıldığını ve sonradan eklenen alanların beklenen varsayılan değerleri aldığını doğrula. Geri yükleme commit öncesinde kesilirse mevcut kayıtların ve eklerin erişilebilir kaldığını kontrol et. Room veritabanını yeniden oluşturan bir güncellemeyi yayımlamadan önce eski uygulama sürümünün ürettiği yedeği yeni sürümde geri yükleyerek doğrula.
- **Eşitleme.** Uzak kopya bu cihazın son gönderdiği veya kullanıcı onayıyla geri yüklediği kopyadan farklıysa otomatik gönderimin uzak kopyayı koruduğunu ve akışın manuel inceleme gerektirdiğini doğrula.

## Kod giriş noktaları

- Güncel sürümleri [TaskDatabase.kt](../app/src/main/java/com/example/lifeos/data/local/TaskDatabase.kt) ve [BackupFormats.kt](../app/src/main/java/com/example/lifeos/domain/backup/BackupFormats.kt) üzerinden kontrol et.
- Tekrar ve planlama `domain/RepeatOccurrenceCalculator` ve `domain/usecase`.
- Yedek ve eşitleme `data/backup/BackupManager` ve `data/sync/G1AutoSyncWorker`. Eşitleme kuralları `domain/sync` altında.

Genel çalışma kuralları için [AGENTS.md](../AGENTS.md) dosyasına bak.
