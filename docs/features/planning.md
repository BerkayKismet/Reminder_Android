# Plan ve takvim

[Özellik dizinine dön](../../README.md#özellikler)

## Tarihler ve tekrarlar

- **Saat dilimi ve seyahat** (U11): görev ve etkinlik düzenleyicisinde cihazın yerel saatini veya bir şehir saat dilimini seç. Yerel rutin seyahatte aynı saatte kalır, şehir seçilen toplantı o şehrin saatine bağlı kalır. Yaz saati boşluğunda önerilen düzeltmeyi kaydetmeden önce onayla.
- Tekrarlayan öğeler; birden fazla hatırlatma offset’i; **Bu seferi atla** (seriyi silmeden; tombstone `isSkipped`)
- **Esnek tekrar (U8)**. Tarihli görev veya etkinlikte Tekrar’ı aç. Haftalık tekrar için birden çok gün, aylık tekrar için ayın son iş günü (pazartesi–cuma) veya ikinci pazartesi seçilebilir. Düzenleyici sıradaki en fazla beş tarihi gösterir. Yeni seri, planlanan güne denk gelen ya da onu izleyen ilk uygun tarihte başlar. Bitiş tarihi dahildir ve toplam sayıya ilk kayıt dahildir. İki sınır da varsa önce dolan uygulanır. Hızlı eklemede belirtilen hafta günleri de seriye aktarılır.
- **Seri düzenleme (U9)**. Bir tekrar kaydını kaydederken **Yalnız bu**, **Bu ve sonrası** veya **Tüm seri** kapsamını seç. Tamamlanmış ve atlanmış kayıtlar korunur. **Bu ve sonrası** yeni bir seri başlatır. Önceki seri kendi tarihlerinde kalır. Tek kayıt başka güne taşınırsa eski tarih yeniden üretilmez. Aynı serinin dolu bir gününe taşıma engellenir ve form açık kalır.
- **Geri alma**. Silme veya tamamlamayı geri alma başarısız olursa bildirimdeki **Tekrar dene** ile yeniden deneyebilirsin.
- **Tamamlamaya bağlı tekrar (U10)**. Tarihli kayıtta **Tekrar → Tamamlamadan sonra** seçeneğini açıp gün aralığını gir. Örneğin 30 günlük bakımın sıradaki tarihi, kaydı tamamladığın günden 30 gün sonrasıdır. Tamamlamayı geri aldığında oluşturulan açık kayıt kaldırılır. Sonraki kayıtta ilerleme veya ek dosya varsa uygulama geri almayı durdurur ve kaydı korur. JSON yedek ve G1 eşitleme bu bağlantıyı korur. ICS dışa aktarma, oluşmuş tarihli kayıtları içerir.
- **Tam gün ve çok günlük etkinlik (U3)**. Etkinlik düzenleyicisinde Tam gün seçeneğiyle gün sayısı belirlenir. Plan, tam günlük etkinlikleri kapsadıkları günlerde ayrı gösterir. Saatli etkinlikler plan saati ve dakika cinsinden süreyle tanımlanır. Gece yarısını geçen bloklar ilgili günlere bölünür.
- **Son teslim tarihi (U2)**. Göreve planlanan günden bağımsız bir teslim tarihi eklenebilir. Görev taşındığında teslim tarihi korunur. Açık görevlerde planlanan gün veya bugünün tarihi teslim tarihini aştığında görev satırında uyarı görünür. Tekrarlanan görevde teslim tarihi düzenlenen oluşuma aittir.
- **Plan saati ve bildirim saati** (U1). Tarihli görev ve etkinliklerde plan saati zaman bloğunun başlangıcını, bildirim saati hatırlatmayı belirler. Bildirim kapalıyken blok kalır. Plan saati boşsa blok oluşmaz.

## Haftalık çizelge

- **Plan** sekmesinde Takvim, Ajanda ve Hafta görünümleri bulunur. Geniş ekranda takvim ve liste yan yana açılır.
- **Haftalık çizelge (U4)**. Hafta görünümü pazartesiden pazara saatli blokları ve tam günlük etkinlikleri gösterir. Bloğa dokunarak hedef gün ve saat seçilebilir. Geri al, planı ve alarmı önceki zamanına döndürür.
- **Aramadan plan taşı (AH-C)**. Global aramaya “Sunumu yarın 14.00’e taşı” gibi bir komut yaz. Komut, plan saati olan açık görevlerde başlığa göre arar ve `bugün` ya da `yarın` ile `14.00` veya `14:00` biçiminde saat kabul eder. Başlığı tam eşleştirmek için çift tırnak kullan. Adaylardan birini seçip eski ve yeni planı, bildirim etkisini ve olası çakışmaları kontrol et. **Taşı** yalnız seçilen görevi günceller ve teslim tarihini korur. **Geri al** planı ve bildirim zamanını önceki değerlerine döndürür. Kayıt onay sırasında başka bir yerden değiştiyse güncel kaydı seçip yeniden önizle.
- **Yeni öğenin tarihi**. Yeni öğe yalnız Plan’dan açıldığında seçili günü, diğer ekranlardan açıldığında bugünü kullanır.
- **Filtreler** üst çubuktaki ayar düğmesiyle açılır; düğme etkin filtre sayısını gösterir. Yer, yıldız ve arşiv **Diğer filtreler** altındadır; biri etkinken bu bölüm açık kalır.
- Takvim ve Ajanda satırları plan aralığını gösterir. Etkinlik bloğu kendi süresi kadar, görev ve hatırlatma bloğu 30 dakikadır
- Takvimde etkinlik ve **özel gün** işaretleri. İşaretli günü seçtiğinizde kişinin adı ve özel günü görünür. Doğum günü yaşı, yıl girilmişse gösterilir.
- **Plan önerileri (X-B)**. Bugün, en az iki kez ertelenen tek seferlik işlere çevrimdışı yeni saat önerir. Öneriyi geçebilir veya aynı iş için susturabilirsin. Saat önerisini uyguladıktan sonra taşıma işlemini geri alabilirsin.

## Takvim kaynakları (Faz I)

- **ICS içe aktarma kontrolü (U13)**. Yedekleme ekranında bir takvim dosyası seçtiğinde yeni, değişen ve yinelenen etkinlikler ayrı listelenir. Onayla yeni etkinlikleri ekleyebilir ve eşleşen kayıtların takvim bilgilerini güncelleyebilirsin. Yinelenenler atlanır. UID bulunamazsa aynı içerik karşılaştırılır. Dosyadaki açık etkinlik kayıtları okunur ve tekrar kurallarından yeni tarihler türetilmez.
- **Takvim kaynakları (U12)**. Ayarlar → Cihaz takvimi senkronu → **Takvim kaynaklarını seç** yoluyla birden çok okuma kaynağı ve isteğe bağlı tek yazılabilir hedef seç. Seçimleri kaydettikten sonra **Şimdi senkronize et** düğmesini kullan. Okuma izni kaldırıldığında yerel plan kullanılabilir. Yazma izni kaldırıldığında seçili kaynaklar okunmaya devam eder. Önceki takvim seçimi varsa her iki rolde korunur. Seçimler bu cihaza aittir ve JSON yedeğe veya G1 eşitleme kopyasına eklenmez.
