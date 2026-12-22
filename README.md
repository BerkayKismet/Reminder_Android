# LifeOS

Kapsamlı kişisel yaşam işletim sistemi. Görev, alışkanlık, etkinlik, hatırlatma, not, kişi, varlık, proje, yer ve paylaşılan listeleri tek çekirdek modelde yönetir; Jetpack Compose + Room ile çevrimdışı çalışır.

Kısa ad (launcher): **LifeOS**. Paket: `com.example.lifeos`.

## Dokümantasyon

| Dosya | Rol |
| --- | --- |
| Bu README | Ürün özeti, tamamlanan özellikler, kurulum, izinler |
| [AGENTS.md](AGENTS.md) | Proje mimarisi, kod sözleşmeleri ve IDE/ajan çalışma kuralları |

Çekirdek + H–P + **Faz Q** (Q1–Q5) tamam. Room **22** (11 → 12 → 13 → 14 → 15 → 16 → 17 → 18 → 19 → 20 → 21 → 22 geçişleri yerel veriyi korur), yedek **v36**. S1–S3, S5–S10, **T1**–**T11**, **X2**–**X3** eklendi.

## Özellikler

### Yaşam öğeleri
- **Görev / etkinlik / hatırlatma / not / alışkanlık** (`LifeItemKind`); formda tür seçici
- Alt görevler, yıldız, **özel içerik** (`isPrivate`), arşiv, tahmini süre (`estimatedMinutes`), enerji etiketi (`contextTag`)
- **Tarihsiz gelen kutusu** (T1): yalnız başlıkla veya formda **Tarihsiz** chip ile kayıt; gecikenlere, zaman bloklarına ve saatli alarmlara girmez. Bugün hub’dan bugüne/yarına planlanınca aynı kayıt seçilen güne taşınır. Hızlı eklemede tarih/saat ipucu yoksa tarih uydurulmaz
- **Yarına bırak** (liste ⋮ / swipe / hub); seçimde bugüne/yarına taşı; formda Tarihsiz / Bugün / Yarın / Hafta sonu tarih chip’leri
- Tamamlama snackbar **Geri al** (sil undo ile aynı dil)
- **Çöp kutusu** (S1): silinen görevler 30 gün soft-delete; alt görevler ve ekler korunur. Çöpte bildirim yok; geri getirince yalnızca gelecek alarmlar kurulur. Daha fazla → Çöp kutusu; süresi dolanlar açılışta temizlenir
- **Yerel taslak** (S2): görev formu ve günlük yazarken uygulama kapanırsa taslak DataStore’da kalır; tekrar açınca geri yüklenir. Vazgeçilen taslak Room kaydının üzerine yazılmaz
- **Saat dilimi ve seyahat** (U11): görev ve etkinlik düzenleyicisinde cihazın yerel saatini veya bir şehir saat dilimini seç. Yerel rutin seyahatte aynı saatte kalır, şehir seçilen toplantı o şehrin saatine bağlı kalır. Yaz saati boşluğunda önerilen düzeltmeyi kaydetmeden önce onayla.
- **Yazma hatasından dönüş** (S3): kaydetme başarısız olursa form/taslak açık kalır; aynı girdiyi yeniden denemek çift kayıt oluşturmaz (pending fingerprint → update). Güncelleme iptal edilen alarmları geri yükler
- Tekrarlayan öğeler; birden fazla hatırlatma offset’i; **Bu seferi atla** (seriyi silmeden; tombstone `isSkipped`)
- Hızlı ekleme (doğal dil + sesli: `yarın 15:00 doktor`, `alışkanlık su`, `eve gelince süt`, `@anne ara`)
- **Türkçe hızlı ekleme** (T4): `Her salı ve perşembe 18.30 yüzme 45 dk` için günler, saat ve süre kaydetmeden chip olarak görünür; istemediğin ipucuna dokununca ifade başlıkta kalır. Süre `estimatedMinutes`, “her …” haftalık tekrara yazılır. Birden çok gün algılandığında seri, bunlardan bugüne denk gelen veya sıradaki en yakın gün için haftalık tekrar olarak oluşturulur.
- **Çok satırlı ekleme** (T2): yapıştırılan satırlar ayrı işler veya tek kontrol listesi olarak önizlenir; boş satırlar atlanır, hatalı satır metni kaybetmeden düzeltilir
- **Android paylaşımından yakala** (T3): başka uygulamadan metin, bağlantı veya dosya gönderince düzenlenebilir görev taslağı açılır; dosya okunamazsa metin/başlıkla devam edilebilir
- **Kayıt kopyalama** (T5): liste ⋮ → Kopyala… ile yeni tarih seçilir; alt görevler gelir, tamamlanma / eski seri / erteleme geçmişi taşınmaz
- **Çoklu etiketler** (T6): forma “telefon” ve “okul” gibi etiketler eklenir; filtrede ikisini seçince yalnız ikisine de sahip kayıtlar kalır (AND). Etiketleri birleştirince aynı kayıttaki çakışmalar tekilleşir, yeni kayıt oluşmaz
- **Kayıtlı görünümler** (T7): yer, süre üst sınırı, açık/etiket/alan vb. filtreyi adlandırıp sabitleyebilirsin (ör. “Evde, ≤15 dk, açık”). Anlık kopya değil; yeni eşleşen işler seçili görünümde otomatik görünür. DataStore’da kalır (Room/yedek şeması değişmez)
- **Günlük** (`journal_entries`); Bugün hub’da “bugünün günlüğü”; FAB’dan da
- **Ekler** (`attachments`): app files kopyası; görev/kişi/varlık/proje FK; yedekte dosya içeriği
- Paylaşılan liste **alışveriş / checklist** şablonları
- Not → göreve çevirme; rutin şablonları (sabah / akşam)
- Alışkanlık tamamlaması `habit_logs` üzerinden (görev tamamlamadan ayrı); isteğe bağlı **haftalık gün hedefi** (`habitTargetPerWeek`, hub’da “3/5 gün”); kaçırılan gün yargısız
- İlaç / doz alanları + doz penceresi / kaçırma durumu (hatırlatma dili; tıbbi cihaz / teşhis iddiası yok)
- **GTD**: `inbox` / `next` / `waiting` / `someday` (scheduled = NEXT veya WAITING)
- Görev bağımlılığı: `blockedByTaskId` (engellenen tamamlamada uyarı)

### Organizasyon (Faz H) ve hedefler (Faz J)
- **Projeler** (`projects` + `tasks.projectId`); form ve Bugün/Alanlar filtre
- **Proje panosu ve beklenen yanıtlar (W-A).** Projeyi açıp Gelen, Sıradaki, Bekleyen ve Biten sütunları arasında kart menüsünden taşı. **Liste** aynı kayıtların güncel durumunu gösterir. **Bekleme kaydı ekle** ile kişi, tarih ve bildirim saatini seç. **Yanıt geldi** ile kaydı Gelen veya Sıradaki sütununa alırken takip uyarısını kapatabilirsin. Kişi ve tarih kayıtta kalır. Durum ve takip bilgileri mevcut JSON yedeği ve G1 eşitlemesiyle taşınır.
- **Görev önkoşulları (W-B).** Görev formunda birden çok önkoşul seçebilir, açık ve tamamlanan bağlantıları görebilirsin. Proje panosu ile liste görünümü açık önkoşulları ve kalan sayıyı gösterir. Doğrudan veya dolaylı döngü oluşturan seçim kaydedilmez ve kaldırılacak bağlantı gösterilir. Eski tekli bağlantılar korunur.
- **Kilometre taşları ve proje şablonu (W-C).** Proje ayrıntısında kilometre taşlarını oluştur, tek seferlik görevleri bağla ve kalan işleri gör. Ara teslim tarihi kayınca bağlı açık görevlerin plan ve son tarihleri kayıttan önce listelenir. **Şablondan proje oluştur** ile kaynak projenin en erken tarihini seçtiğin başlangıca taşı ve yeni tarihleri, kilometre taşlarını ve iç önkoşulları topluca önizle. Yeni proje açık görevler ve işaretlenmemiş kontrol listeleriyle başlar. Özel görevler, kişisel ekler, notlar ve proje dışı bağlantılar aktarılmaz.
- **Proje ve toplantı kararları (W-F)**. Proje ayrıntısında **Proje notları** üzerinden seçenekleri, gerekçeyi ve tekrar bakma tarihini kaydedebilirsin. Tekrar bakma görevi Plan’da görünür, varsayılan bildirim saatini kullanır ve **Kaynak notu aç** ile asıl nota götürür. Kayıtlı etkinlikte **Toplantı notu** üzerinden gündemi, kararları ve sorumluları yazabilirsin. Seçtiğin kararlar gelen kutusunda kaynak nota bağlı görevler olarak açılır. Sorumlu adı görev açıklamasına eklenir.
- **Hedefler** (`goals`: metrik, dönem, `categoryId`, isteğe bağlı `projectId` / `linkedHabitId`); ilerleme habit log veya proje görevlerinden
- **Hedef geçmişi ve haftalık tempo (W-D)**. Sayısal hedefte **İlerleme geçmişi** üzerinden tarih ve miktar gir. Bir kayda dokunarak tarihini veya miktarını düzelt. Birikimli grafik ve hedef toplamı birlikte güncellenir. Tarihli girişler, varsa alışkanlık veya proje ilerlemesine ya da tarihsiz başlangıç ilerlemesine eklenir. Hedef kartı bitiş tarihine göre gereken haftalık tempoyu gösterir. Bitiş tarihi belirtilmezse hazır dönemler başlangıçtan itibaren hesaplanır. Özel dönem için bitiş tarihini hedefi düzenlerken gir. Duraklatılan hedefin tempo ve dönem sonu uyarısı gizlenir.
- Alanlar dashboard: açık proje, hedef ilerleme, haftalık yük
- Üst çubuktan tek global arama. Görev, kişi, varlık, proje, hedef, alan, **yer**, **liste**, **alt görev** ve **ek** sonuçları tür etiketiyle görünür; seçilen kayıt (veya ekin bağlı olduğu kayıt) açılır (T8). İlk 12 sonucun ötesindeki eşleşmeler **Daha fazla** ile açılır. Geri dönünce arama sorgusu korunur. Ayarlar, Yedek ve Yerler komutları Plan filtresinden bağımsız çalışır.
- **Yazım toleransı** (T9): `cagri` sorgusu «Çağrı»yı bulur (Türkçe aksan / ı–i katlama); Plan ve global aramada tam eşleşmeler katlanmış eşleşmelerden önce gelir. Sonuç yokken açık daraltan filtreler **Filtreleri kaldır** ile tek hamlede temizlenir (arama metni kalır).
- **Toplu düzenleme** (T10): çoklu seçimde seçilen işleri istediğin tarihe, alana veya projeye taşıyabilirsin. Kısmi hatada yalnızca başarısız olanlar seçimde kalır; aynı işlemle yeniden deneyebilirsin.
- **Şablon kitaplığı** (T11): Daha fazla → Şablon kitaplığı (veya formdaki Şablonları yönet / arama komutu). Ad, başlık ve açıklamayı düzenleyebilir, çoğaltabilir ve yukarı/aşağı sıralayabilirsin. Şablonu silmek ondan üretilmiş görevleri silmez (şablonlar DataStore’da; görevlere FK yok).
- **Haftalık değerlendirme (W-E)**. Bugün’deki haftalık özetten açılır. Sıradaki adımı olmayan aktif projelere görev ekleyebilir, en az iki kez ertelenmiş açık işleri tek tek düzenleyebilirsin. Düzenleyici kapanınca değerlendirmeye dönersin. Sonraki kayda geçtiğinde ilerleme bu cihazda saklanır. Son yedi güne planlanan görev ve etkinlikleri alan bazında karşılaştırabilirsin. Planlanan süre tahminden, gerçekleşen süre kaydedilen odak dakikalarından gelir. Paylaşmadan önce süreleri ve kayıt sayılarını ayrı ayrı seçebilir ve metni önizleyebilirsin. Özel kayıtlar paylaşım toplamlarına girmez.

### Bugün, Plan, Alanlar

- **Esnek tekrar (U8)**. Tarihli görev veya etkinlikte Tekrar’ı aç. Haftalık tekrar için birden çok gün, aylık tekrar için ayın son iş günü (pazartesi–cuma) veya ikinci pazartesi seçilebilir. Düzenleyici sıradaki en fazla beş tarihi gösterir. Yeni seri, planlanan güne denk gelen ya da onu izleyen ilk uygun tarihte başlar. Bitiş tarihi dahildir ve toplam sayıya ilk kayıt dahildir. İki sınır da varsa önce dolan uygulanır. Hızlı eklemede belirtilen hafta günleri de seriye aktarılır.
- **Seri düzenleme (U9)**. Bir tekrar kaydını kaydederken **Yalnız bu**, **Bu ve sonrası** veya **Tüm seri** kapsamını seç. Tamamlanmış ve atlanmış kayıtlar korunur. **Bu ve sonrası** yeni bir seri başlatır. Önceki seri kendi tarihlerinde kalır. Tek kayıt başka güne taşınırsa eski tarih yeniden üretilmez. Aynı serinin dolu bir gününe taşıma engellenir ve form açık kalır.

- **Tamamlamaya bağlı tekrar (U10)**. Tarihli kayıtta **Tekrar → Tamamlamadan sonra** seçeneğini açıp gün aralığını gir. Örneğin 30 günlük bakımın sıradaki tarihi, kaydı tamamladığın günden 30 gün sonrasıdır. Tamamlamayı geri aldığında oluşturulan açık kayıt kaldırılır. Sonraki kayıtta ilerleme veya ek dosya varsa uygulama geri almayı durdurur ve kaydı korur. JSON yedek ve G1 eşitleme bu bağlantıyı korur. ICS dışa aktarma, oluşmuş tarihli kayıtları içerir.

- **Tam gün ve çok günlük etkinlik (U3)**. Etkinlik düzenleyicisinde Tam gün seçeneğiyle gün sayısı belirlenir. Plan, tam günlük etkinlikleri kapsadıkları günlerde ayrı gösterir. Saatli etkinlikler plan saati ve dakika cinsinden süreyle tanımlanır. Gece yarısını geçen bloklar ilgili günlere bölünür.
- **Son teslim tarihi (U2)**. Göreve planlanan günden bağımsız bir teslim tarihi eklenebilir. Görev taşındığında teslim tarihi korunur. Açık görevlerde planlanan gün veya bugünün tarihi teslim tarihini aştığında görev satırında uyarı görünür. Tekrarlanan görevde teslim tarihi düzenlenen oluşuma aittir.
- **Bugün** hub: gecikenler (toplu bugüne/yarına), görevler, etkinlikler, alışkanlıklar (üst üste gün), not inbox, bağlamlı hatırlatmalar, iletişim / bakım şeritleri, yük özeti, **bugün bitti** boş hali; tür/rutin chip’ler “Daha fazla” altında
- **Plan** sekmesinde Takvim, Ajanda ve Hafta görünümleri bulunur. Geniş ekranda takvim ve liste yan yana açılır.
- **Haftalık çizelge (U4)**. Hafta görünümü pazartesiden pazara saatli blokları ve tam günlük etkinlikleri gösterir. Bloğa dokunarak hedef gün ve saat seçilebilir. Geri al, planı ve alarmı önceki zamanına döndürür.
- **Plan saati ve bildirim saati** (U1). Tarihli görev ve etkinliklerde plan saati zaman bloğunun başlangıcını, bildirim saati hatırlatmayı belirler. Bildirim kapalıyken blok kalır. Plan saati boşsa blok oluşmaz.
- **Günlük kapasite (U6)**. Plan, seçili güne ait açık görevlerin bilinen tahmini sürelerini toplar ve süresi bilinmeyen görevleri ayrı sayar. Kapasiteye dokunarak görevlere ayırabileceğin net süreyi dakika olarak gir. Başlangıç değeri 480 dakikadır ve Plan’da gün değiştirirken aynı değer kullanılır. 180 dakika kapasiteye 240 dakikalık görev planlandığında 60 dakika aşım görünür.
- **Çakışma ve boşluk bulma (U5)**. Plan sekmesinde aranan süreyi ve isteğe bağlı hazırlık ile yol paylarını gir. Araç, saatli blokların önüne hazırlık ve sonuna yol payı ekleyerek çakışan kayıtları ve yeterli uzunluktaki aralıkları gösterir. Tam günlük etkinlikler günü kapatır. Başka bir gün seçimi yalnızca aramayı değiştirir. Arama ayarları açık aramaya aittir.
- **Haftaya dağıt (U7)**. Bugün ekranındaki Gecikenler bölümünde tek seferlik görevleri seçip önizle. Bugün dahil yedi günün 09:00–21:00 aralığındaki mevcut plan blokları ve tüm gün etkinlikleri korunur. Dağıtım, Plan’daki günlük kapasiteyi kullanır. Tahmini süresi olmayan görev için 30 dakika ayrılır. Sığmayan görevler önizlemede görünür. Onay sırasında boş saatler tekrar kontrol edilir ve yalnızca önizlemede yerleştirilmiş görevlerin planı güncellenir.
- Zaman blokları (`estimatedMinutes` / EVENT) ve haftalık yoğunluk ısı şeridi
- Takvimde etkinlik ve **doğum günü** işaretleri
- **Alanlar** yaşam alanı omurgası; **Daha fazla** hub (İnsanlar, Varlıklar, Finans, Projeler, Yerler, paylaşılan listeler, yedek, ayarlar)
- FAB **Oluştur** menüsü: görev / alışkanlık / etkinlik / hatırlatma / not / kişi / varlık / proje / hedef / günlük
- Odak sayacı duraklatılabilir ve sürdürülebilir. Ekran değişiminde ve uygulama yeniden açıldığında oturum korunur. Bugün’deki **Odağa dön** seçeneği kayıtlı oturumu açar. **Odak geçmişi** (X2): tamamlanan veya yarım oturum süresini göreve işleyebilir (`loggedMinutes`) veya atabilirsin; işlenen süre tahminle yan yana görünür. **Çalışma/mola döngüsü** (X3): çalışma süresi, kısa mola ve tur sayısını seçebilirsin (N tur = N çalışma + N−1 mola); **Molayı atla** görevi tamamlamaz, sonraki çalışmaya geçer. Haftalık içgörü (yargılamayan dil).
- İnsanlar ve Varlıklar (bağ + bakım / fatura hatırlatması; **Contacts import** + birleştirme / geri alma)
- Paylaşılan listeler (sahip/üye, davet süresi/yenileme; ince **aile panosu**; sosyal feed yok)
  - Aile panosu: açık işler + **son tamamlananlar**; **son sync zamanı** + “push yok, klasör/WebDAV” netliği (yerel kopya)

### Yerler ve takvim (Faz I)
- **Yer kartları** (`places`: Ev / İş / özel); eski geofence Ev/İş tercihleri migrate edilir
- Konum (geofence) hatırlatmalarında kayıtlı yerlerden seçim
- **ICS içe aktarma kontrolü (U13)**. Yedekleme ekranında bir takvim dosyası seçtiğinde yeni, değişen ve yinelenen etkinlikler ayrı listelenir. Onayla yeni etkinlikleri ekleyebilir ve eşleşen kayıtların takvim bilgilerini güncelleyebilirsin. Yinelenenler atlanır. UID bulunamazsa aynı içerik karşılaştırılır. Dosyadaki açık etkinlik kayıtları okunur ve tekrar kurallarından yeni tarihler türetilmez.
- **Takvim kaynakları (U12)**. Ayarlar → Cihaz takvimi senkronu → **Takvim kaynaklarını seç** yoluyla birden çok okuma kaynağı ve isteğe bağlı tek yazılabilir hedef seç. Seçimleri kaydettikten sonra **Şimdi senkronize et** düğmesini kullan. Okuma izni kaldırıldığında yerel plan kullanılabilir. Yazma izni kaldırıldığında seçili kaynaklar okunmaya devam eder. Önceki takvim seçimi varsa her iki rolde korunur. Seçimler bu cihaza aittir ve JSON yedeğe veya G1 eşitleme kopyasına eklenmez.

### Finans ve sağlık (Faz L)
- **Finans panosu**: tekrarlayan Finans alanı TASK’ları + `CreateBillReminderUseCase`
- İnce **`expense_logs`** (tam muhasebe / banka agregasyonu değil)
- Fiş **OCR** (ML Kit on-device; kullanıcı onayından sonra kayıt)
- **Health Connect** opt-in → Bugün habit bağlamında adım; kapalıyken okuma yok
- İlaç programı cilası: `doseWindowMinutes` + yaklaşıyor / doz zamanı / pencere geçti / alındı

### Bildirimler ve bağlam
- Varış ve ayrılış hatırlatmalarına yedek saat ekleyebilirsin. Seçilen saatin bir sonraki gelişinde konum izni yoksa ve kayıt hâlâ açıksa bir kez bildirim gelir.
- Exact alarm; bildirimden **1 saat / bu akşam / yarın / tamamla**
- Liste swipe ve seçim çubuğunda **bu akşam** erteleme (19:00)
- Bağlam bildiriminde **neden** satırı (Eve vardın / Wi‑Fi / BT)
- Hafta içi ve hafta sonu için ayrı sessiz saatler ayarlanabilir. Gece yarısını aşan aralık başladığı güne aittir. Görev ve etkinlik formu sıradaki bildirimleri sessiz saat bitişine göre önizler, geçmiş uyarılar için zaman seçicilerini ve izin eksikse sistem ayarlarını açar.
- Konum, Wi‑Fi ve Bluetooth hatırlatmalarında günleri, saat aralığını ve iki uyarı arasındaki bekleme süresini kayda özel ayarlayabilirsin. Örneğin, eve varış uyarısını hafta içi 18.00–22.00 arasında alabilirsin. Sessiz saatlerde ertelenen bağlam uyarısı yalnızca seçili aralıkta gösterilir.
- **Ayarlar → Tatil modu** bölümünde dönüş tarihi seçebilirsin. Dönüş günü yeni bağlam olayları yeniden değerlendirilir. Tatilde susturulan uyarılar birikmez ve saatli alarmlar çalışmaya devam eder.
- Plan listesindeki kayıt menüsünden veya görev düzenleyicisinden son bildirimin durumunu, zamanını ve varsa nedenini görebilirsin. Bildirimdeki **Tarih ve saat seç** işlemi de aynı pencereyi açar. Seçtiğin yeni uyarı teslim tarihini ve tekrar kuralını korur. Bildirim geçmişi ve bekleyen özel ertelemeler cihazda saklanır.
- **Ayarlar → Günlük özet** bölümünde özet saatini ve alanları seçebilirsin. Alan seçildiğinde, o alanlarda zamanı gelen yıldızsız saatli uyarılar tek bildirimde alanlarına göre gruplanır. Bir kaydı yıldızlayarak saatli uyarısını ayrı alabilirsin. İlaç, bağlam ve tek seferlik uyarılar kendi akışlarında kalır. Alan seçmeden günlük Bugün brifingini alabilirsin.
- Özet alanı seçimi ve bekleyen uyarılar cihazda saklanır. JSON yedeği ve G1 eşitlemesi kayıtların yıldız durumunu taşır.

### Veri, yedek ve süreklilik
- Room + DataStore, çevrimdışı çalışır. Geçiş tanımlanmayan şema değişikliklerinde veri sürekliliği yedek ve eşitlemeyle sağlanır.
- JSON yedek **v36** ve G1 eşitleme kopyası, karar notlarını ve bağlı görevleri, tarihli hedef ilerlemesini, proje kilometre taşlarını, görev önkoşullarını, esnek tekrar kurallarını, ICS etkinlik kimliğini ve bağlam hatırlatmalarının gün, saat, tekrar ve yedek saat ayarlarını taşır. Tatil modu ve son bağlam uyarısı zamanı cihazda saklanır. Eski yedeklerde tekrarlar önceki kurallarıyla açılır. Plan saati, teslim tarihi ve tam gün bilgileri de yedeğe dahildir. .ics içe/dışa aktarma desteklenir.
- Opt-in şifreli yedek (PBKDF2 + AES-GCM zarf). **Yedeği denetle** (S5): geri yüklemeden önce sürüm, tarih, kayıt/ek sayıları ve ek bütünlüğü (eksik/bozuk içerik) görünür; yanlış parola veya bozuk dosyada tekrar deneyebilir veya başka dosya seçebilirsin. Geri yükleme açık onayla başlar.
- **Sürümlü yedekler** (S6): seçilen SAF klasöründe tarihli şifreli kopyalar listelenir; yeni kopya yazıldıktan sonra okunup doğrulanır. Doğrulama başarısızsa yalnızca yeni dosya silinir, son sağlam kopya korunur.
- Opt-in sync: **SAF DocumentTree** veya **WebDAV** (varsayılan kapalı). WorkManager, uzak hedef boşsa veya kopya bu cihazın son gönderdiği ya da onaylayarak aldığı kopyaysa şifreli yedek gönderir. Diğer uzak kopyalar manuel inceleme bekler. Uzak kopyayı yerelde geri yüklemek için önizleme ve onay gerekir.
- **Eşitleme farkı** (S7): parola sonrası önizlemede kayıt sayıları eşit olsa da değişen başlıklar ile yalnız bir taraftaki görev/kişi/kategori/liste kayıtları görünür. İncelemeyi kapatınca iki kopya korunur; otomatik gönderim uzak değişikliği ezmez.
- **Bağlantıyı onar** (S8): SAF klasör izni kalkınca veya WebDAV erişimi kesilince son başarılı işlem ile hata zamanı ayrı görünür. Klasörü yeniden seçince veya hedefi kontrol edince erişim tekrar doğrulanır.
- **Depolama yönetimi** (S9): ekler boyuta ve bağlı kayda göre listelenir. Temizlik öncesi silinecek kullanılmayan dosyalar görünür; kullanımda olan ekler otomatik silinmez. Veri yönetimi ve aramadan açılır.
- **Gizli içerik** (S10): kayıt özel işaretlenince bildirim ve widget’ta başlık/detay gizlenir; özel içerik ekrandayken veya uygulama kilitliyken son uygulamalar önizlemesi kapanır (`FLAG_SECURE`). Uygulama kilidi açıkken bildirim/kısayoldan özel kayda erişmek için önce kilit açılır.
- **Android Auto Backup** kuralları (Room + DataStore; sync secrets hariç)
- Tema, dinamik renk, quiet hours, uygulama kilidi (biyometri)

### Widget, kısayollar ve platform (Faz M)
- Glance **Bugün** widget’ı: özet, görev/alışkanlık tamamla, Bugün / Odak / Günlük deep link
- Launcher kısayolları + **App Functions** (ekle, özetle, odak, journal)

### Günlük kullanım
- **Daha fazla** bölümünde en fazla üç favori seçilebilir, sıralanabilir ve kaldırılabilir. Tüm araçlar aynı ekrandaki tam listeden açılabilir.
- Hızlı eklemede **Ayrıntılı düzenle**, girilen metin ve zaman bilgisiyle görev formunu açar. Görev formu türe uygun alanları, tekrar kurallarını ve bağlantıları doğrudan gösterir.
- Ayarlar’daki Ev ve İş bağlantıları ilgili Yerler kartını açar. Etkilenen hatırlatmalar konum değişikliği onayından önce görünür.
- **Veri yönetimi** Bugün, Ayarlar ve Daha fazla’dan açılır. Yerel yedek ve son başarılı eşitleme tarihleri ayrı görünür. Bağlantı ayarları eşitleme açıldığında gösterilir.
- Bugün’ün başlangıç kartından **Kendi görevimi ekle** ile görev formu açılır veya **Örneklerle başla** ile kartta bir görev ve alışkanlık denenir. **Örnekleri kaldır** kişisel kayıtları korur. Karşılama kartı Ayarlar’dan yeniden açılabilir.
- Bugün’de **Şimdi ne?** önerisi görev satırında vurgulanır. Geciken işin tarihi ve erteleme düğmeleri aynı satırda görünür. Sırada alışkanlık varsa öneri kartından işaretlenebilir.
- Bugün ekranı günlük, haftalık içgörü, rutin kısayolları, ilaç doz durumu ve bağlı Health Connect adımlarını gösterir. Odaktaki işler ve “Sonra” grubu aynı ekranda görünür. **Akşam kapanışı** 18.00’den sonra yarına bırakma ve günlük işlemlerini sunar.
- “Bugün bitti”: sıcak metin + günlük kısayolu
- Yedek nagsi: **3 gün ertele** / **30 gün sorma**; yedek alınca susturma kalkar
- Daha fazla: **Sık kullanılan** (yedek · paylaşılan · insanlar) + **Diğer**
- Plan filtreleri durum ve proje seçimini içerir. Finans panosu faturaları, abonelikleri ve harcamaları gösterir. Fiş tarama ve gider ekleme doğrudan panodan açılır.
- FAB birincil **Ekle** = görev; **Diğer…** ile alışkanlık/etkinlik/kişi/…
- Yedek ekranı 3 adımlık rehber; aile panosu sync/push sınırını açık yazar
- QuickAdd **örnek chip’leri** + parse **ne anlaşıldı** chip/snackbar (T4: gün/saat/süre; chip ile geri alma; sessiz yanlış tarih yok); üst barda **arama**
- Daha fazla’da **yedek** öne alındı; Bugün’de 14 günden eski/yok hatırlatması
- Glance widget: görev **ve** alışkanlık kutudan tamamlanır

## Mimari

```
UI (Compose + ViewModel) → Domain (UseCase, modeller, repository arayüzleri)
Data (Room, DataStore, repository uygulamaları) → Domain
Hilt → repository arayüzlerini uygulamalarına bağlar
```

- **MVVM + UDF**: `TaskUiState` / `TaskUserAction` / `TaskUserMessage`
- **Navigation 3**: üst seviye sekmeler + ikincil rotalar (`NavDisplay`)
- **Domain**: UI Room entity görmez
- **Hilt**, bildirim coordinator’ları, Glance widget

| Paket | Rol |
| --- | --- |
| `ui/` | Ekranlar, bileşenler, ViewModel, navigasyon, tema |
| `domain/` | Modeller, use case’ler, repository arayüzleri |
| `data/` | Room, mapper, repository, backup, sync, calendar, preferences |
| `notification/` | Alarm, geofence, Wi‑Fi, Bluetooth, digest |
| `widget/` | Bugün widget’ı |
| `appfunctions/` | App Functions (ekle / özet / odak / journal) |
| `di/` | Hilt modülleri |

## Teknolojiler

| Alan | Seçim |
| --- | --- |
| Dil | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Navigasyon | Navigation 3 |
| DI | Hilt |
| Veritabanı | Room |
| Ayarlar | DataStore Preferences |
| Asenkron | Coroutines + Flow |
| Widget | Glance AppWidget |
| Arka plan | WorkManager (opt-in otomatik G1 sync) |
| Agent / kısayol | App Functions + launcher shortcuts |
| Güvenlik | BiometricPrompt ve eşitleme parolaları için Android Keystore destekli Tink AEAD |
| Build | AGP 9.x (built-in Kotlin), KSP, Compose BOM, R8 + Baseline Profiles |

## Modüller

| Modül | Açıklama |
| --- | --- |
| `:app` | Ana uygulama |
| `:baseline-profile` | Baseline Profile üretimi |

## Gereksinimler

- Android Studio (güncel)
- JDK 17
- minSdk 36 (Android 16+)
- compileSdk / targetSdk 37

## Kurulum

```bash
git clone <repository-url>
cd Reminder_Android
```

1. Projeyi Android Studio’da açın
2. Gradle sync tamamlayın
3. Emülatör veya cihazda Run ile çalıştırın

## Kullanım özeti

1. **Bugün** hub’dan güne bakın; hızlı ekleme veya form ile öğe oluşturun
2. Plan’da gün seçin veya Ajanda ile yaklaşanlara bakın; Alanlar / proje / GTD ile filtreleyin
3. Daha fazla → İnsanlar / Varlıklar / Finans / Projeler / Yerler / Paylaşılan listeler
4. Yedekleme: düz JSON, şifreli zarf veya .ics (içe/dışa)
5. Ayarlar: tema, kilit, konum hatırlatma, quiet hours, isteğe bağlı sync klasörü, isteğe bağlı cihaz takvimi / Health Connect
6. İsteğe bağlı Bugün widget’ı ve launcher kısayolları

## İzinler

| İzin | Amaç |
| --- | --- |
| `POST_NOTIFICATIONS` | Hatırlatma bildirimleri |
| `SCHEDULE_EXACT_ALARM` | Tam zamanlı alarm |
| `RECEIVE_BOOT_COMPLETED` | Açılış sonrası alarmları yeniden kurma |
| `ACCESS_FINE_LOCATION` / arka plan konum | Bağlamlı (geofence) hatırlatmalar — Ayarlar’dan |
| `NEARBY_WIFI_DEVICES` | Wi‑Fi SSID bağlam tetikleri (`neverForLocation`) |
| `READ_CALENDAR` / `WRITE_CALENDAR` | Opt-in cihaz takvimi senkronu — Ayarlar’dan |
| `READ_CONTACTS` | Opt-in rehber → İnsanlar import (birleştirme / geri alma) |
| `INTERNET` | Opt-in WebDAV sync — Ayarlar’dan |
| `health.READ_STEPS` | Opt-in Health Connect adım bağlamı — Ayarlar’dan |
| `WAKE_LOCK` | Bildirim anında cihazı uyandırma |
| `VIBRATE` | Titreşim |
| `USE_BIOMETRIC` | Uygulama kilidi |

## Testler

```bash
./gradlew :app:testDebugUnitTest
```
