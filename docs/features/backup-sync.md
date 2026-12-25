# Veri, yedek ve eşitleme

[Özellik dizinine dön](../../README.md#özellikler)

## Veri yönetimi

- **Veri yönetimi** Bugün, dan Ayarlar’dan açılır. Yerel yedek tarihi üstte görünür. Bağlantı ayarları ve eşitleme tarihleri eşitleme açıldığında gösterilir.
- Yedek ekranında üstte yedek durumu, **Yedek al** (isteğe bağlı parolayla şifreleme) ve **İçe Aktar** bulunur. Sürümlü yedekler, klasörle eşitleme ve takvim dosyası katlanır bölümlerdedir; eşitleme klasörü izni kalkmışsa eşitleme bölümü açık gelir. Cihaz denetimi ve depolama yönetimi en alttadır. Aile panosu eşitleme sınırını açık yazar.
- da’da **yedek** öne alındı; Bugün’de 14 günden eski/yok hatırlatması
- Yedek nagsi: **3 gün ertele** / **30 gün sorma**; yedek alınca susturma kalkar

## Yedekleme ve eşitleme

- Room + DataStore, çevrimdışı çalışır. Geçiş tanımlanmayan şema değişikliklerinde veri sürekliliği yedek ve eşitlemeyle sağlanır.
- JSON yedek **v40** ve G1 eşitleme kopyası, alışkanlıkların ara tarihlerini, kişisel rutinleri ve güne özel ilerlemeyi, alışkanlık birimini ve miktar geçmişini, çalışma parçası bağlantılarını, susturulan plan önerilerini, karar notlarını ve bağlı görevleri, tarihli hedef ilerlemesini, proje kilometre taşlarını, esnek tekrar kurallarını, ICS etkinlik kimliğini ve bağlam hatırlatmalarının gün, saat, tekrar ve yedek saat ayarlarını taşır. Son bağlam uyarısı zamanı cihazda saklanır. Eski yedeklerde tekrarlar önceki kurallarıyla açılır. Plan saati, teslim tarihi ve tam gün bilgileri de yedeğe dahildir. .ics içe/dışa aktarma desteklenir.
- Opt-in şifreli yedek (PBKDF2 + AES-GCM zarf). **Yedeği denetle** (S5): geri yüklemeden önce sürüm, tarih, kayıt/ek sayıları ve ek bütünlüğü (eksik/bozuk içerik) görünür; yanlış parola veya bozuk dosyada tekrar deneyebilir veya başka dosya seçebilirsin. Geri yükleme açık onayla başlar.
- **Sürümlü yedekler** (S6): seçilen SAF klasöründe tarihli şifreli kopyalar listelenir; yeni kopya yazıldıktan sonra okunup doğrulanır. Doğrulama başarısızsa yalnızca yeni dosya silinir, son sağlam kopya korunur.
- Opt-in sync: **SAF DocumentTree** (varsayılan kapalı). WorkManager, uzak hedef boşsa veya kopya bu cihazın son gönderdiği ya da onaylayarak aldığı kopyaysa şifreli yedek gönderir. Diğer uzak kopyalar manuel inceleme bekler. Uzak kopyayı yerelde geri yüklemek için önizleme ve onay gerekir.
- **Eşitleme farkı** (S7): parola sonrası önizlemede kayıt sayıları eşit olsa da değişen başlıklar ile yalnız bir taraftaki görev/kişi/kategori/liste kayıtları görünür. İncelemeyi kapatınca iki kopya korunur; otomatik gönderim uzak değişikliği ezmez.
- **Bağlantıyı onar** (S8): SAF klasör izni kalkınca son başarılı işlem ile hata zamanı ayrı görünür. Klasörü yeniden seçince erişim tekrar doğrulanır.
- **Android Auto Backup** kuralları (Room + DataStore; sync secrets hariç)


## Cihaz değişiminde eksikler

- Tam geri yükleme veya onaylı eşitleme kopyası alma sonrasında **Veri yönetimi**’nin başında **Bu cihazda eksikler** kartı açılır. Kart, **Kapat** dediğin ana kadar kalır. Daha sonra **Bu cihazı denetle** ile yeniden açabilirsin. Android Auto Backup ile gelen verilerde de bu düğmeyi kullan.
- Kart, bekleyen kayıtların ihtiyaç duyduğu bildirim, tam zamanlı alarm, konum ve Bluetooth izinlerini gösterir. Takvim ve Health Connect yalnız bu entegrasyonlar açıksa denetlenir. Bağlamlı hatırlatmalar Ayarlar’da kapalıysa ayrıca belirtilir.
- Erişimi kaybolan yedek veya eşitleme klasörü kartın içinden yeniden seçilir. JSON yedeği klasör seçimlerini ve parolaları taşımaz.
- İleri tarihli alarmı olan kayıtların sayısı ve ilk beşi görünür. Özel kayıtların başlığı gizlenir. Ayarlardan dönünce veya **Yeniden denetle** ile alarmlar yeniden kurulur.
- Eksik erişim yerel kayıtları görüntülemeyi ve düzenlemeyi engellemez.

## Depolama, gizlilik ve tercihler

- **Depolama yönetimi** (S9): ekler boyuta ve bağlı kayda göre listelenir. Temizlik öncesi silinecek kullanılmayan dosyalar görünür; kullanımda olan ekler otomatik silinmez. Veri yönetimi ve aramadan açılır.
- **Gizli içerik** (S10): kayıt özel işaretlenince bildirim ve widget’ta başlık/detay gizlenir; özel içerik ekrandayken veya uygulama kilitliyken son uygulamalar önizlemesi kapanır (`FLAG_SECURE`). Uygulama kilidi açıkken bildirim/kısayoldan özel kayda erişmek için önce kilit açılır.
- Tema, uygulama kilidi (biyometri)
