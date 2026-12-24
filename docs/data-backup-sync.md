# Veri, yedek ve eşitleme

## Domain ve veri katmanı

- Domain: saf Kotlin; `domain/model`, `domain/repository`. UseCase `operator fun invoke`. Calculator’lar pure. Tarih: `java.time`.
- Entity + Dao yalnızca `data/local`. Mapping: `data/mapper/EntityMappers`.
- Günlük kayıtlarını `journal_entries` tablosunda tut. Y-A mevcut günlük kayıtlarını ve JSON yedeğinin `journalEntries` alanını kullanır. Bu alanı içermeyen eski yedeklerde arşiv boş açılır. G1, JSON anlık görüntüsündeki tarih ve metni taşır. Kişisel günlük şablonunun soruları DataStore’da bu cihazda saklanır. Fatura ve abonelik hatırlatmalarında Finans alanındaki mevcut tekrarlayan görev modelini ve `CreateBillReminderUseCase` akışını kullan.
- AA-A oda, kutu, seri numarası ve rastgele kutu kimliğini Room 38 ile varlık kaydında saklar. JSON v52 ve G1 aynı varlık alanlarını taşır. Room 37’den ve önceki JSON yedeklerinden gelen varlıklarda bu alanlar boştur. Fotoğraflar mevcut varlık ekleri olarak yedeklenir. Konumu düzenlerken varlık kimliği ve bakım görevlerinin bağlantısı korunur.
- Z-F ürün bilgileri Room 37'de `tasks.shoppingItemJson` alanında saklanır. JSON v51 ve aynı anlık görüntüyü kullanan G1 miktar, birim ve reyonu taşır. Önceki Room kayıtları ile JSON yedeklerinden gelen satırlar ürün ayrıntısı boş olarak açılır. Bu alanları içeren liste dosyaları v4 biçimini kullanır ve güncel uygulama v1–v3 dosyalarını da açabilir.
- Room şeması değiştiğinde `TaskDatabase` sürümünü artır. 11 → 12 → 13 → 14 → 15 → 16 → 17 → 18 → 19 → 20 → 21 → 22 → 23 → 24 → 25 → 26 → 27 → 28 → 29 → 30 → 31 → 32 → 33 → 34 → 35 → 36 → 37 → 38 geçişleri mevcut kayıtları korur. Migration yolu olmayan sürümler için `fallbackToDestructiveMigration` geçerlidir. Veri sürekliliği için JSON yedek ve G1 eşitleme de kullanılabilir.
- Gözlemlenen sorgularda `Flow`, tek seferlik sorgu ve yazmalarda `suspend` kullan. Kullanıcı tercihlerini DataStore’da tut.

## Yedek ve URI güvenliği

- JSON kök: `version`, `exportedAt`, `categories`, `tasks` (`BackupFormats.VERSION`).
- Şifreli zarf (opt-in): `format=yasam-encrypted-backup` + PBKDF2/AES-GCM; düz import kırılmaz.
- Proje kilometre taşları, bağlı görev kimlikleriyle birlikte proje kaydında ve v34 JSON yedeğinin proje bölümünde saklanır. Eski yedekler ve Room kayıtları boş kilometre taşı listesiyle açılır. G1 aynı yedek yükünü paylaşır.
- Tarihli hedef ilerlemesi ilgili hedefin Room kaydında ve v35 JSON yedeğinde saklanır. G1 aynı yedek yükünü kullanır. Önceki Room kayıtları ve yedekler boş geçmişle açılır ve tarihsiz başlangıç ilerlemesini korur.
- Proje ve toplantı kararları, tekrar bakma tarihi ve görev bağlantıları mevcut `tasks` kayıtlarında saklanır. v36 JSON yedeği ve aynı yükü kullanan G1, not içeriğini ve iki yönlü bağlantılar için kayıt kimliklerini taşır. Önceki yedekler ve Room kayıtları boş karar alanlarıyla açılır.
- Haftalık değerlendirmede geçilen kayıtların kimlikleri DataStore’da bu cihaza ait oturum ilerlemesi olarak tutulur. Görev ve proje düzenlemeleri mevcut Room, JSON yedeği ve G1 kapsamındadır. Değerlendirme oturumu JSON ve G1 kapsamı dışındadır.
- Görev ve etkinliklerdeki kayıtlı yer bağı mevcut Room ve JSON yer alanlarını kullanır. G1 aynı yedek yükünü taşır. Yer alanı içermeyen eski kayıtlar ve yedekler yer seçilmemiş olarak açılır. Dışarı çıkma hazırlığı seçimleri Bugün ekranının oturum durumunda tutulur.
- AH-D çalışma saatleri ve tarih istisnaları DataStore’da cihaz tercihi olarak tutulur. JSON yedeği ve G1 eşitlemesi görev planlarını taşır. Çalışma kuralları cihazda kalır ve eski yedekler mevcut kuralları koruyarak içe alınır.
- Bugün odak sabitlemeleri, gün ve sıralı görev kimlikleriyle birlikte DataStore’da cihaz tercihi olarak tutulur. Görevlerin süre, enerji ve önkoşul alanları mevcut Room, JSON yedeği ve G1 kapsamındadır. Günlük sabitlemeler cihazda kalır.
- Bugün bölüm sırası DataStore’da cihaz tercihi olarak saklanır. JSON yedeği ve G1 eşitlemesi mevcut cihazın sırasını korur.
- Çalışma parçaları `tasks` kayıtlarıdır. Ana görev kimliği ve susturulan plan önerileri Room 23 ve JSON v37 alanlarında saklanır. G1 aynı yedek yükünü taşır. Önceki Room kayıtları ve yedekler boş planlama alanlarıyla açılır.
- Alışkanlık birimi `tasks`, elle girilen miktarlar ve hızlı tamamlama payı `habit_logs` tablosunda saklanır. Room 24 geçişi ve eski yedeklerin içe aktarımı önceki gün toplamlarını korur. JSON v38 ve aynı anlık görüntüyü kullanan G1, birimi ve miktar geçmişini taşır.
- Alışkanlıkların tarih aralıkları Room 26 ile `tasks.habitPauses` alanında saklanır. JSON v40 ve aynı anlık görüntüyü kullanan G1, geçmiş ve planlanan araları taşır. Room 25’ten geçişte ve alanı içermeyen eski JSON yedeklerinde ara listesi boş başlar.
- Kişisel rutinlerin sıralı adımları, süreleri ve son çalışma günündeki ilerlemesi Room 25 ile eklenen `personal_routines` tablosunda saklanır. JSON v39 ve aynı anlık görüntüyü kullanan G1, rutinleri ve ilerlemeyi taşır. Eski yedeklerde rutin listesi boş kabul edilir.
- Y-B defterleri Room 27’de `notebooks` tablosunda, defter üyeliği ve sabitleme durumu mevcut `tasks` kayıtlarında saklanır. JSON v41 ve aynı anlık görüntüyü kullanan G1, defterleri ve not alanlarını taşır. Room 26 ve önceki JSON yedeklerinden gelen notlar deftersiz ve sabitlemesiz açılır. Not defterini kaldırma ve içeriğini taşıma tek Room işlemi içinde uygulanır. Seçimli Markdown aktarımı ayrı bir SAF belgesi üretir.
- Y-C bağlantıları Room 28’de `note_links` tablosunda tutulur. Alt görev bağlantısı ana görev kimliği ve kontrol listesi satır kimliğini taşır. JSON v42 ve aynı anlık görüntüyü kullanan G1, `noteLinks` alanını kullanır. Room 27’den geçişte ve bu alanı içermeyen eski yedeklerde bağlantı listesi boş başlar.
- Y-D, notun önceki başlık ve metinlerini `tasks`, günlüğün önceki metinlerini `journal_entries` kaydında tutar. Room 28’den 29’a geçişte geçmiş boş başlar. JSON v43 ve aynı anlık görüntüyü kullanan G1, kayıt başına `textRevisions` alanını taşır. Alanı içermeyen eski yedekler metni korur ve boş geçmişle açılır.
- Y-E ses notları, kayıtlı notun `taskId` değerine bağlı `audio/mp4` ekleridir. Mevcut `attachments` tablosu ve `contentBase64` alanı M4A dosyasını JSON yedeği ve G1 anlık görüntüsünde taşır. Room ve JSON sürümleri bu özellik için aynı kalır. Eski yedeklerin ekleri mevcut biçimde içe alınır.
- Y-G, sayfa metnini Room 30’da `attachments.pageTextsJson` alanında tutar. JSON v44 ve G1’in kullandığı aynı anlık görüntü, ek başına `pageTexts` alanını taşır. Room 29’dan geçiş ve bu alanı içermeyen JSON yedekleri mevcut ekleri boş sayfa metniyle açar.
- Z-B ile Room 32, görüşme geçmişini `people.contactHistoryJson` ve verilen söz ya da ödünç türünü `tasks.personCommitment` alanında tutar. JSON v46 ve G1 anlık görüntüleri aynı kayıtları taşır. Eski yedekler mevcut son iletişim tarihini korur ve boş görüşme geçmişiyle açılır. İade durumu, bağlı hatırlatmanın tamamlanma durumudur.
- Z-C'nin v1 liste dosyaları SAF üzerinden açılmaya devam eder. Paket içe aktarımı ve yinelenmeyi engelleyen `shared_lists.sourcePackageId` Room 33 ile tek işlemde yazılır. Room 32'den geçişte ve eski tam yedeklerde alan boş başlar. Tam JSON v47 ve G1 aynı alanı taşıdığından içe alınmış paketlerin kimliği kişisel yedekten geri yüklemede korunur.
- Z-H, aynı Z-D paylaşım kimliğine bağlı ayrı bir SAF yanıt dosyası kullanır. Yanıt, üye adı, gün, saat dilimi, yanıt zamanı ve seçili dakika aralıklarını taşır. Son yanıtlar Android’in yedekleme dışı dizininde yerel olarak saklanır. JSON yedeği, G1 ve Z-D liste dosyası bu yanıtları taşımaz. Geri yüklemeden sonra yanıt dosyaları yeniden alınabilir.
- Z-D, SAF liste dosyasının v2 biçiminde liste ve satır kimliklerini, sürüm geçmişini ve silme işaretlerini taşır. Room 34 paylaşım kimliğini ve yerel görev eşlemesini `shared_lists` kaydında saklar. JSON v48 ve aynı anlık görüntüyü kullanan G1 bu alanları görev kimlikleriyle birlikte taşır. Room 33 ve eski tam yedeklerden gelen listeler ilk v2 paylaşımda kimlik kazanır. Kişisel G1 anlık görüntüsü ve seçili liste dosyası ayrı giriş noktalarıdır.
- Z-A özel günleri ve gizli hediye fikirlerini Room 31’de kişi kaydında tutar. Room geçişi ve önceki JSON yedekleri mevcut doğum günlerini korur. JSON v45 ve G1’in kullandığı aynı anlık görüntü, `people` kayıtlarında `specialDays` ve `privateGiftIdeas` alanlarını taşır. Aile panosu paylaşılan listelerin görevlerinden oluşturulur.
- Z-E ile Room 36 görevde sorumlu, haftalık sıra ve son liste dosyası alım zamanını saklar. JSON v50 ve aynı anlık görüntüyü kullanan G1 bu alanları taşır. Eski Room ve JSON kayıtlarında bu alanlar boş başlar. Sorumluluk bilgisi içeren SAF liste dosyaları v3 biçimindedir. v1 ve v2 dosyaları açılabilir. Satır uzlaştırması sorumlu, sıra ve devir farklılıklarını da önizlemede gösterir. Alım zamanı, işlemin uygulandığı cihazda kaydedilir.
- Z-G ile Room 35, `shared_lists` kaydında paylaşımın durdurulma durumunu ve kapatılan liste dosyası kimliklerini tutar. JSON v49 ve kişisel G1 bu alanları aynı anlık görüntüyle taşır. Önceki Room ve JSON kayıtları etkin paylaşım durumu ve boş kapatılmış kimlik kümesiyle açılır. Yeniden paylaşım başlatıldığında yeni davet kodu ve yeni liste dosyası kimliği kullanılır. Eski dosya kimlikleri kapalı kalır. SAF dosya aktarımı ve kişisel G1 yedek hedefi ayrı akışlardır.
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
