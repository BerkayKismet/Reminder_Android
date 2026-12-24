# Veri, yedek ve eşitleme

## Domain ve veri katmanı

- Domain: saf Kotlin; `domain/model`, `domain/repository`. UseCase `operator fun invoke`. Calculator’lar pure. Tarih: `java.time`.
- Entity + Dao yalnızca `data/local`. Mapping: `data/mapper/EntityMappers`.
- Günlük kayıtlarını `journal_entries` tablosunda tut. Fatura ve abonelik hatırlatmalarında Finans alanındaki mevcut tekrarlayan görev modelini ve `CreateBillReminderUseCase` akışını kullan.
- Özelliklerin tablo ve alanları, ekledikleri Room/JSON sürümleri ve eski kayıtlardaki varsayılanları [şema geçmişindedir](history/schema-changes.md). Yalnız ilgili alanı veya eski sürüm uyumluluğunu değiştirirken paket kodu ya da alan adıyla ara. Şemayı veya yedek biçimini değiştiren paketin kaydını oraya, yalnız yeni genel kuralı bu dosyaya ekle.
- Room şeması değiştiğinde `TaskDatabase` den’den güncel sürüme kadar ardışık geçişler mevcut kayıtları korur. Migration yolu olmayan sürümler için `fallbackToDestructiveMigration` geçerlidir. Veri sürekliliği için JSON yedek ve G1 eşitleme de kullanılabilir.
- Gözlemlenen sorgularda `Flow`, tek seferlik sorgu ve yazmalarda `suspend` kullan. Kullanıcı tercihlerini DataStore’da tut.

## Yedek ve URI güvenliği

- JSON kök: `version`, `exportedAt`, `categories`, `tasks` (`BackupFormats.VERSION`).
- Şifreli zarf (opt-in): `format=yasam-encrypted-backup` + PBKDF2/AES-GCM; düz import kırılmaz.
- G1, JSON yedeğiyle aynı anlık görüntüyü taşır. Yedeğe eklenen alan G1’e de girer.
- Çalışma saatleri, Bugün sabitlemeleri ve bölüm sırası, haftalık değerlendirme oturumu ve günlük şablonu soruları DataStore’da cihaza özgüdür. Ortak zaman yanıtları (Z-H) yedekleme dışı yerel dizindedir. Bunları JSON yedeğine veya G1’e ekleme.
- Kişisel G1 anlık görüntüsü ile SAF liste dosyası ayrı akışlardır. Liste dosyasının biçim sürümünü yedek sürümünden ayrı yönet, eski liste dosyalarını açmaya devam et.
- JSON yedek biçimi değiştiğinde `BackupFormats.VERSION` değerini artır. Yeni alanlara eski yedekler için varsayılan değer ver ve desteklenen sürümden daha yeni içeriği reddet.
- Yeni ekleri ayrı konumlara yaz ve kayıtları `database.withTransaction` içinde değiştir. İşlem başarısız olursa yeni dosyaları temizle. Commit sonrası eski ekleri temizle ve alarmları yeniden planla.
- Yedek ve klasör eşitleme hedeflerine kullanıcının seçtiği SAF `Uri` üzerinden eriş. Sonradan tekrar kullanılacak URI’ler için kalıcı erişim izni al. Ek dosyalarını uygulamaya özel depoda tut.
- Eşitleme için `GatedSyncTransport` üzerinden yalnızca kullanıcı tarafından etkinleştirilen SAF DocumentTree ve WebDAV taşıyıcılarını kullan. WorkManager gönderimi ve onaylı geri yükleme için mevcut eşitleme akışını kullan.
- Eşitleme parolalarını `SyncSecretsStore` üzerinden yönet. Parolaları veya anahtarları loglama ve DataStore’a düz metin olarak yazma.
- Otomatik gönderimde yalnızca boş hedefe veya hedefte bu cihazın son gönderdiği ya da onaylayarak aldığı kopya varsa yaz. Uzak kopyayı yerelde geri yüklemeden önce önizleme ve kullanıcı onayı al.
- AG-C seçili kurtarma, mevcut JSON v52 gövdesini ve desteklenen eski sürümleri okur. Room, yedek ve G1 biçimleri aynı kalır. `BackupRecoveryPlanner` yalnızca eklenecek kayıtları hesaplar, `DefaultBackupRecoveryRepository` planı Room işlemi içinde yeniden hesaplayıp uygular. Yedekteki kayıt ile cihazdaki kaydın aynı olduğuna kimlik ve `createdAt` birlikte eşleşirse karar ver. Yeni bir kayıt bağı eklediğinde planlayıcıda da eşle.
- AG-D cihaz denetimi bekleme işaretini `device_check` SharedPreferences dosyasında tutar. Yedek biçimi ve Room sürümü değişmez. `BackupManager` işareti her tam geri yüklemede koyar. `DeviceReadinessPlanner` alarm kurallarını `TaskAlarmScheduler` ile aynı tutmalıdır.
- Parse hataları → `TaskUserMessage.BackupFailed`.

## Doğrulama senaryoları

- **Yedek ve geri yükleme.** Desteklenen eski bir yedeğin açıldığını ve sonradan eklenen alanların beklenen varsayılan değerleri aldığını doğrula. Geri yükleme commit öncesinde kesilirse mevcut kayıtların ve eklerin erişilebilir kaldığını kontrol et. Room veritabanını yeniden oluşturan bir güncellemeyi yayımlamadan önce eski uygulama sürümünün ürettiği yedeği yeni sürümde geri yükleyerek doğrula.
- **Eşitleme.** Uzak kopya bu cihazın son gönderdiği veya kullanıcı onayıyla geri yüklediği kopyadan farklıysa otomatik gönderimin uzak kopyayı koruduğunu ve akışın manuel inceleme gerektirdiğini doğrula.

## Kod giriş noktaları

- Güncel sürümleri [TaskDatabase.kt](../app/src/main/java/com/example/lifeos/data/local/TaskDatabase.kt) ve [BackupFormats.kt](../app/src/main/java/com/example/lifeos/domain/backup/BackupFormats.kt) üzerinden kontrol et.
- Tekrar ve planlama `domain/RepeatOccurrenceCalculator` ve `domain/usecase`.
- Yedek ve eşitleme `data/backup/BackupManager` ve `data/sync/G1AutoSyncWorker`. Eşitleme kuralları `domain/sync` altında.

Genel çalışma kuralları için [AGENTS.md](../AGENTS.md) dosyasına bak.
