# Plan ve takvim

[Özellik dizinine dön](../../README.md#özellikler)

## Tarihler ve tekrarlar

- **Saat dilimi ve seyahat** (U11): görev ve etkinlik düzenleyicisinde cihazın yerel saatini veya bir şehir saat dilimini seç. Yerel rutin seyahatte aynı saatte kalır, şehir seçilen toplantı o şehrin saatine bağlı kalır. Yaz saati boşluğunda önerilen düzeltmeyi kaydetmeden önce onayla.
- Tekrarlayan öğeler; birden fazla hatırlatma offset’i; **Bu seferi atla** (seriyi silmeden; tombstone `isSkipped`)
- **Esnek tekrar (U8)**. Tarihli görev veya etkinlikte Tekrar’ı aç. Haftalık tekrar için birden çok gün, aylık tekrar için ayın son iş günü (pazartesi–cuma) veya ikinci pazartesi seçilebilir. Düzenleyici sıradaki en fazla beş tarihi gösterir. Yeni seri, planlanan güne denk gelen ya da onu izleyen ilk uygun tarihte başlar. Bitiş tarihi dahildir ve toplam sayıya ilk kayıt dahildir. İki sınır da varsa önce dolan uygulanır. Hızlı eklemede belirtilen hafta günleri de seriye aktarılır.
- **Seri düzenleme (U9)**. Bir tekrar kaydını kaydederken **Yalnız bu**, **Bu ve sonrası** veya **Tüm seri** kapsamını seç. Tamamlanmış ve atlanmış kayıtlar korunur. **Bu ve sonrası** yeni bir seri başlatır. Önceki seri kendi tarihlerinde kalır. Tek kayıt başka güne taşınırsa eski tarih yeniden üretilmez. Aynı serinin dolu bir gününe taşıma engellenir ve form açık kalır.
- **Tamamlamaya bağlı tekrar (U10)**. Tarihli kayıtta **Tekrar → Tamamlamadan sonra** seçeneğini açıp gün aralığını gir. Örneğin 30 günlük bakımın sıradaki tarihi, kaydı tamamladığın günden 30 gün sonrasıdır. Tamamlamayı geri aldığında oluşturulan açık kayıt kaldırılır. Sonraki kayıtta ilerleme veya ek dosya varsa uygulama geri almayı durdurur ve kaydı korur. JSON yedek ve G1 eşitleme bu bağlantıyı korur. ICS dışa aktarma, oluşmuş tarihli kayıtları içerir.
- **Tam gün ve çok günlük etkinlik (U3)**. Etkinlik düzenleyicisinde Tam gün seçeneğiyle gün sayısı belirlenir. Plan, tam günlük etkinlikleri kapsadıkları günlerde ayrı gösterir. Saatli etkinlikler plan saati ve dakika cinsinden süreyle tanımlanır. Gece yarısını geçen bloklar ilgili günlere bölünür.
- **Son teslim tarihi (U2)**. Göreve planlanan günden bağımsız bir teslim tarihi eklenebilir. Görev taşındığında teslim tarihi korunur. Açık görevlerde planlanan gün veya bugünün tarihi teslim tarihini aştığında görev satırında uyarı görünür. Tekrarlanan görevde teslim tarihi düzenlenen oluşuma aittir.
- **Plan saati ve bildirim saati** (U1). Tarihli görev ve etkinliklerde plan saati zaman bloğunun başlangıcını, bildirim saati hatırlatmayı belirler. Bildirim kapalıyken blok kalır. Plan saati boşsa blok oluşmaz.

## Haftalık çizelge ve kapasite

- **Plan** sekmesinde Takvim, Ajanda ve Hafta görünümleri bulunur. Geniş ekranda takvim ve liste yan yana açılır.
- **Haftalık çizelge (U4)**. Hafta görünümü pazartesiden pazara saatli blokları ve tam günlük etkinlikleri gösterir. Bloğa dokunarak hedef gün ve saat seçilebilir. Geri al, planı ve alarmı önceki zamanına döndürür.
- **Günlük kapasite (U6)**. Plan, seçili güne ait açık görevlerin bilinen tahmini sürelerini toplar ve süresi bilinmeyen görevleri ayrı sayar. Kapasiteye dokunarak görevlere ayırabileceğin net süreyi dakika olarak gir. Başlangıç değeri 480 dakikadır ve Plan’da gün değiştirirken aynı değer kullanılır. 180 dakika kapasiteye 240 dakikalık görev planlandığında 60 dakika aşım görünür.
- **Çakışma ve boşluk bulma (U5)**. Plan sekmesinde aranan süreyi ve isteğe bağlı hazırlık ile yol paylarını gir. Araç, saatli blokların önüne hazırlık ve sonuna yol payı ekleyerek çakışan kayıtları ve yeterli uzunluktaki aralıkları gösterir. Tam günlük etkinlikler günü kapatır. Başka bir gün seçimi yalnızca aramayı değiştirir. Arama ayarları açık aramaya aittir.
- **Haftaya dağıt (U7)**. Bugün ekranındaki Gecikenler bölümünde tek seferlik görevleri seçip önizle. Bugün dahil yedi günün 09:00–21:00 aralığındaki mevcut plan blokları ve tüm gün etkinlikleri korunur. Dağıtım, Plan’daki günlük kapasiteyi kullanır. Tahmini süresi olmayan görev için 30 dakika ayrılır. Sığmayan görevler önizlemede görünür. Onay sırasında boş saatler tekrar kontrol edilir ve yalnızca önizlemede yerleştirilmiş görevlerin planı güncellenir.
- Zaman blokları (`estimatedMinutes` / EVENT) ve haftalık yoğunluk ısı şeridi
- Takvimde etkinlik ve **doğum günü** işaretleri
- **Plan önerileri ve çalışma parçaları (X-B)**. Bugün, en az iki kez ertelenen tek seferlik işlere çevrimdışı öneri verir. Öneriyi geçebilir veya aynı iş için susturabilirsin. En az 60 dakikalık bir işte, görev düzenleyicisinden de açılabilen önizleme ile toplam süreyi seçtiğin tarihten başlayarak 2–7 güne dağıtabilirsin. Parçalar Plan’da ayrı görünür ve ana işin tarihi ile tamamlanma durumu korunur. Saat önerisini uyguladıktan sonra taşıma işlemini geri alabilirsin.

- **Çalışma parçalarında kalan süre (X-F)**. 120 dakikalık bir işi aynı hafta iki güne böldüğünde Plan her güne 60 dakika, haftalık toplama 120 dakika yazar. İlk parçayı tamamladığında haftalık yük 60 dakikaya düşer. Ana iş kendi tarihinde ve listede kalır. Projeye bağlı hedefin iş sayısı ve tamamlanma durumu ana iş üzerinden hesaplanır. Tüm parçaları arşivler veya kaldırırsan açık ana işin tahmini tekrar yüke girer.

## Takvim kaynakları (Faz I)

- **ICS içe aktarma kontrolü (U13)**. Yedekleme ekranında bir takvim dosyası seçtiğinde yeni, değişen ve yinelenen etkinlikler ayrı listelenir. Onayla yeni etkinlikleri ekleyebilir ve eşleşen kayıtların takvim bilgilerini güncelleyebilirsin. Yinelenenler atlanır. UID bulunamazsa aynı içerik karşılaştırılır. Dosyadaki açık etkinlik kayıtları okunur ve tekrar kurallarından yeni tarihler türetilmez.
- **Takvim kaynakları (U12)**. Ayarlar → Cihaz takvimi senkronu → **Takvim kaynaklarını seç** yoluyla birden çok okuma kaynağı ve isteğe bağlı tek yazılabilir hedef seç. Seçimleri kaydettikten sonra **Şimdi senkronize et** düğmesini kullan. Okuma izni kaldırıldığında yerel plan kullanılabilir. Yazma izni kaldırıldığında seçili kaynaklar okunmaya devam eder. Önceki takvim seçimi varsa her iki rolde korunur. Seçimler bu cihaza aittir ve JSON yedeğe veya G1 eşitleme kopyasına eklenmez.
