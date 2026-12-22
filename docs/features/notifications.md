# Bildirimler, yerler ve widget

[Özellik dizinine dön](../../README.md#özellikler)

## Yerler (Faz I)

- **Yer kartları** (`places`: Ev / İş / özel); eski geofence Ev/İş tercihleri migrate edilir
- Konum (geofence) hatırlatmalarında kayıtlı yerlerden seçim
- Ayarlar’daki Ev ve İş bağlantıları ilgili Yerler kartını açar. Etkilenen hatırlatmalar konum değişikliği onayından önce görünür.

## Bildirimler ve bağlam

- Varış ve ayrılış hatırlatmalarına yedek saat ekleyebilirsin. Seçilen saatin bir sonraki gelişinde konum izni yoksa ve kayıt hâlâ açıksa bir kez bildirim gelir.
- Ara verilen alışkanlığın ara günlerine denk gelen uyarıları susturulur. Ara bittiğinde veya erken dönüldüğünde geçmiş uyarılar gönderilmez.
- Exact alarm; bildirimden **1 saat / bu akşam / yarın / tamamla**
- Liste swipe ve seçim çubuğunda **bu akşam** erteleme (19:00)
- Bağlam bildiriminde **neden** satırı (Eve vardın / Wi‑Fi / BT)
- Hafta içi ve hafta sonu için ayrı sessiz saatler ayarlanabilir. Gece yarısını aşan aralık başladığı güne aittir. Görev ve etkinlik formu sıradaki bildirimleri sessiz saat bitişine göre önizler, geçmiş uyarılar için zaman seçicilerini ve izin eksikse sistem ayarlarını açar.
- Konum, Wi‑Fi ve Bluetooth hatırlatmalarında günleri, saat aralığını ve iki uyarı arasındaki bekleme süresini kayda özel ayarlayabilirsin. Örneğin, eve varış uyarısını hafta içi 18.00–22.00 arasında alabilirsin. Sessiz saatlerde ertelenen bağlam uyarısı yalnızca seçili aralıkta gösterilir.
- **Ayarlar → Tatil modu** bölümünde dönüş tarihi seçebilirsin. Dönüş günü yeni bağlam olayları yeniden değerlendirilir. Tatilde susturulan uyarılar birikmez ve saatli alarmlar çalışmaya devam eder.
- Plan listesindeki kayıt menüsünden veya görev düzenleyicisinden son bildirimin durumunu, zamanını ve varsa nedenini görebilirsin. Bildirimdeki **Tarih ve saat seç** işlemi de aynı pencereyi açar. Seçtiğin yeni uyarı teslim tarihini ve tekrar kuralını korur. Bildirim geçmişi ve bekleyen özel ertelemeler cihazda saklanır.
- **Ayarlar → Günlük özet** bölümünde özet saatini ve alanları seçebilirsin. Alan seçildiğinde, o alanlarda zamanı gelen yıldızsız saatli uyarılar tek bildirimde alanlarına göre gruplanır. Bir kaydı yıldızlayarak saatli uyarısını ayrı alabilirsin. İlaç, bağlam ve tek seferlik uyarılar kendi akışlarında kalır. Alan seçmeden günlük Bugün brifingini alabilirsin.
- Özet alanı seçimi ve bekleyen uyarılar cihazda saklanır. JSON yedeği ve G1 eşitlemesi kayıtların yıldız durumunu taşır.

## Widget, kısayollar ve platform (Faz M)

- Glance **Bugün** widget’ı: özet, görev/alışkanlık tamamla, Bugün / Odak / Günlük deep link
- Glance widget’ında görevler ve alışkanlıklar kutudan tamamlanır. Alışkanlık işareti günlük hedefe kalan miktarı ekler. İşareti kaldırınca widget’ın veya Bugün’ün eklediği pay geri alınır, elle girilen miktarlar korunur.
- Launcher kısayolları + **App Functions** (ekle, özetle, odak, journal)
