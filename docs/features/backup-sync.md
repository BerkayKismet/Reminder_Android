# Veri, yedek ve eşitleme

[Özellik dizinine dön](../../README.md#özellikler)

## Veri yönetimi

- **Veri yönetimi** Bugün, Ayarlar ve Daha fazla’dan açılır. Yerel yedek ve son başarılı eşitleme tarihleri ayrı görünür. Bağlantı ayarları eşitleme açıldığında gösterilir.
- Yedek ekranı 3 adımlık rehber; aile panosu sync/push sınırını açık yazar
- Daha fazla’da **yedek** öne alındı; Bugün’de 14 günden eski/yok hatırlatması
- Yedek nagsi: **3 gün ertele** / **30 gün sorma**; yedek alınca susturma kalkar

## Yedekleme ve eşitleme

- Room + DataStore, çevrimdışı çalışır. Geçiş tanımlanmayan şema değişikliklerinde veri sürekliliği yedek ve eşitlemeyle sağlanır.
- JSON yedek **v40** ve G1 eşitleme kopyası, alışkanlıkların ara tarihlerini, kişisel rutinleri ve güne özel ilerlemeyi, alışkanlık birimini ve miktar geçmişini, çalışma parçası bağlantılarını, susturulan plan önerilerini, karar notlarını ve bağlı görevleri, tarihli hedef ilerlemesini, proje kilometre taşlarını, görev önkoşullarını, esnek tekrar kurallarını, ICS etkinlik kimliğini ve bağlam hatırlatmalarının gün, saat, tekrar ve yedek saat ayarlarını taşır. Tatil modu ve son bağlam uyarısı zamanı cihazda saklanır. Eski yedeklerde tekrarlar önceki kurallarıyla açılır. Plan saati, teslim tarihi ve tam gün bilgileri de yedeğe dahildir. .ics içe/dışa aktarma desteklenir.
- Opt-in şifreli yedek (PBKDF2 + AES-GCM zarf). **Yedeği denetle** (S5): geri yüklemeden önce sürüm, tarih, kayıt/ek sayıları ve ek bütünlüğü (eksik/bozuk içerik) görünür; yanlış parola veya bozuk dosyada tekrar deneyebilir veya başka dosya seçebilirsin. Geri yükleme açık onayla başlar.
- **Sürümlü yedekler** (S6): seçilen SAF klasöründe tarihli şifreli kopyalar listelenir; yeni kopya yazıldıktan sonra okunup doğrulanır. Doğrulama başarısızsa yalnızca yeni dosya silinir, son sağlam kopya korunur.
- Opt-in sync: **SAF DocumentTree** veya **WebDAV** (varsayılan kapalı). WorkManager, uzak hedef boşsa veya kopya bu cihazın son gönderdiği ya da onaylayarak aldığı kopyaysa şifreli yedek gönderir. Diğer uzak kopyalar manuel inceleme bekler. Uzak kopyayı yerelde geri yüklemek için önizleme ve onay gerekir.
- **Eşitleme farkı** (S7): parola sonrası önizlemede kayıt sayıları eşit olsa da değişen başlıklar ile yalnız bir taraftaki görev/kişi/kategori/liste kayıtları görünür. İncelemeyi kapatınca iki kopya korunur; otomatik gönderim uzak değişikliği ezmez.
- **Bağlantıyı onar** (S8): SAF klasör izni kalkınca veya WebDAV erişimi kesilince son başarılı işlem ile hata zamanı ayrı görünür. Klasörü yeniden seçince veya hedefi kontrol edince erişim tekrar doğrulanır.
- **Android Auto Backup** kuralları (Room + DataStore; sync secrets hariç)

## Depolama, gizlilik ve tercihler

- **Depolama yönetimi** (S9): ekler boyuta ve bağlı kayda göre listelenir. Temizlik öncesi silinecek kullanılmayan dosyalar görünür; kullanımda olan ekler otomatik silinmez. Veri yönetimi ve aramadan açılır.
- **Gizli içerik** (S10): kayıt özel işaretlenince bildirim ve widget’ta başlık/detay gizlenir; özel içerik ekrandayken veya uygulama kilitliyken son uygulamalar önizlemesi kapanır (`FLAG_SECURE`). Uygulama kilidi açıkken bildirim/kısayoldan özel kayda erişmek için önce kilit açılır.
- Tema, dinamik renk, quiet hours, uygulama kilidi (biyometri)
