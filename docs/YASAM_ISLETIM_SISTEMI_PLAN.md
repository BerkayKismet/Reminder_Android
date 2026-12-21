# LifeOS — Sıradaki işler

Tamamlanan özellikler [README.md](../README.md) dosyasında, çalışma kuralları [AGENTS.md](../AGENTS.md#yeni-özellikler) dosyasında yer alır. Room geçişleri, yedek sürümleri ve eşitleme kuralları için [veri, yedek ve eşitleme rehberine](data-backup-sync.md) bak.

## Bir sohbet, bir paket

> `docs/YASAM_ISLETIM_SISTEMI_PLAN.md` dosyasındaki V-C paketini uygula. Plandan yalnız ortak kuralları, öncelik tablosunu, ilgili bölüm girişini ve seçilen kutuyu oku.

Örnekteki kodu değiştirebilir veya her sohbette “sıradaki açık paket” diyebilirsin. Bu durumda dosya sırasına göre önkoşulları karşılanan ilk açık kutuyu seç. Her kutu bir sohbet için planlandı. Parantezdeki eski kimlikler o kutunun kapsamını gösterir. Paketi uygularken aşağıdaki kuralları izle.

- Paket kodunu planda ara ve kutudaki tüm davranışları birlikte ele al. İlgili giriş noktası, çağıran kod ve testlerle başla. Başka bir paketi aynı sohbete ekleme.
- Önkoşulları uygulamada kontrol et. İlgili paketler ortak kodu bulmaya yardımcı olur. Liste paylaşımı ve çakışma çözümü tamamlandıktan sonra sorumlu atama ve dönüşümlü işlere geç.
- Öncelik tablosu eski kimliklerin bölümüne göre geçerlidir. P2 araçlarını ilgili alan veya şablondan aç. Toplantı notlarını etkinlikten başlatılan isteğe bağlı bir şablon olarak sun. Otomasyon önerileri açıklanabilir ve geri alınabilir olsun.
- Kutudaki kabul koşullarını ve hatadan dönüşü proje kurallarına göre doğrula. Tamamlanan sonucu README’ye taşı, kutuyu ve ilgili atıfları kaldır. Kalan paket kodlarını koru. İş kısmen bittiyse kalan kapsamı aynı kod altında açık bırak.
- LifeOS yalnızca Türkiye’de kullanılacak. Arayüz, bildirim ve yardım metinlerini Türkçe yaz. Tarih, saat ve sayılarda Türkiye biçimlerini kullan. Dil veya bölge seçimi ekleme.
- Push sunucusu, rozet marketi ve yedek parolasını atlama kapsam dışıdır. Haftalık değerlendirme isteğe bağlı kalır. Karşılama akışı örnek kayıtlarla ilerler.

## Öncelikler

| Öncelik | Kullanıcı ihtiyacı | İlgili işler |
| --- | --- | --- |
| P1 | Hatırlatmalarımı yöneteyim | [Hatırlatmalar](#v) |
| P1 | Uzun işleri sürdüreyim, rutinlerimi ve notlarımı yöneteyim | [Projeler](#w), [odak ve rutinler](#x), [notlar ve günlük](#y) |
| P2 | Evde işleri birlikte yönetelim | [İnsanlar ve aile](#z), [envanter](#aa), [mutfak](#ab) |
| P2 | İhtiyacım olan alanları seçeyim | [Bütçe](#ac), [kişisel takip](#ad), [okul, iş ve seyahat](#ae) |
| P1–P2 | Uygulamayı kendime uyarlayayım | [Erişilebilirlik ve kişiselleştirme](#af), [otomasyon ve taşınabilirlik](#ag) |

<a id="v"></a>

### V — Hatırlatmalar ve bağlam

Hatırlatmayı kurarken ne zaman çalışacağını, kaçırdığımda ne olduğunu anlayabileyim.

- [ ] **V-C · Düşük öncelikli uyarıları alan bazında tek özette topla** (V4) —
  Seçili alanlardaki düşük öncelikli uyarıları belirlediğim özette alırım. Ayrı gelmesini istediğim saatli uyarı özette ikinci kez çalmaz.

- [ ] **V-D · Bağlam uyarılarını zaman aralığı, tekrar süresi ve tatil dönüşüne göre yönet** (V6, V8) —
  “Hafta içi akşam eve gelince” koşulunda sabah uyarı gelmez. Kısa süre içinde tekrar bağlanınca belirlediğim bekleme süresi boyunca aynı uyarı tekrarlanmaz. Tatil moduna dönüş tarihi verebilirim. Dönüşte susturulmuş bağlam uyarıları topluca çalmaz, normal saatli alarmlar korunur.

- [ ] **V-E · Konum izni yokken yedek saat kullan** (V7) —
  Konum izni yoksa seçtiğim yedek saati kullanabilirim. Konumla zaten tamamlanan iş için yedek uyarı gelmez.

<a id="w"></a>

### W — Projeler, hedefler ve kararlar

“Bir sonraki adım ne, kimden ne bekliyorum?” sorusu için ayrı bir iş takip sistemi gerekmemeli.

- [ ] **W-A · Proje panosunda işleri ve beklenen yanıtları yönet** (W1, W3) —
  Gelen, sıradaki, bekleyen ve biten işleri sütunlarda görürüm. Kartı taşıyınca aynı iş liste görünümünde de güncellenir. Kişiye bağladığım bekleme kaydına takip tarihi verebilirim. Yanıt geldiğinde takip uyarısını kaldırıp sıradaki adımı seçebilirim.

- [ ] **W-B · Birden çok önkoşulu ve döngüleri denetle** (W2) —
  İşi engelleyen tüm kayıtları ve kalanları görebilirim. Döngü oluşturacak bağlantı reddedildiğinde hangi bağı değiştireceğim gösterilir.

- [ ] **W-C · Kilometre taşlarını ve şablondan üretilen proje tarihlerini önizle** (W5, W4) · İlgili paket **W-B** —
  Projeyi ara teslimlere bölebilir, her teslimin kalan işlerini görebilirim. Tarih değişince etkilenen işler onaydan önce listelenir. Başlangıç tarihine göre kayan görevleri ve bağımlılıkları topluca önizlerim. Yeni proje önceki projenin kişisel eklerini veya tamamlanmalarını devralmaz.

- [ ] **W-D · Hedef geçmişinden haftalık tempoyu hesapla** (W6, W7) —
  Sayısal hedefe tarihli ilerleme ekleyebilirim. Yanlış girişi düzeltince grafik ve toplam birlikte değişir. Dönem sonunda hedefe ulaşmak için haftada kaç birim kaldığını görebilirim. Hedefi duraklatınca o dönem için uyarı gelmez.

- [ ] **W-E · Haftalık rapordan isteğe bağlı değerlendirmeye geç** (W8, AG4) —
  İstersem sıradaki adımı olmayan projeleri ve sürekli ertelenen işleri tek tek işleyebilirim. Yarıda bırakırsam kaldığım yerden devam ederim. Seçtiğim alanlarda planlanan ve gerçekleşen süreyi, tamamlananları ve bekleyenleri karşılaştırabilirim. Paylaşmadan önce dahil edilecek bölümleri seçerim.

- [ ] **W-F · Proje ve toplantı kararlarını nota bağla, göreve dönüştür ve takip et** (W9, AE6) —
  Proje notunda seçenekleri, karar gerekçesini ve tekrar bakma tarihini tutabilirim. Tarih geldiğinde asıl nota dönebilirim. Etkinlikte gündem, karar ve sorumluları kaydedebilirim. Seçilen kararlar ilişkili görevlere dönüşür.

<a id="x"></a>

### X — Odak, alışkanlık ve rutinler

Plan değiştiğinde kullanıcının tercihi puanlamanın önüne geçsin.

- [ ] **X-A · Süre ve enerjiye göre bugünün üç işini seçip sabitle** (X5, X4) —
  “10 dakikam var, düşük enerji” seçince uygun ve engelsiz işler gerekçesiyle görünür. Eşleşme yoksa koşulu gevşetebilirim. Odak listesindeki öneriyi değiştirebilir ve kendi seçimimi sabitleyebilirim. Otomatik sıralama gün içinde bu seçimi bozmaz.

- [ ] **X-B · Ertelenen işler için çevrimdışı öneri sun ve uzun işleri günlere böl** (X6, AG3) —
  Uzun işi farklı günlere çalışma parçaları olarak dağıtabilirim. Bir parçayı bitirmek ana işi otomatik kapatmaz. Sık ertelediğim işe bölme veya başka saat önerisi alabilirim. Öneriyi reddedince tarih değişmez ve aynı öneriyi susturabilirim.

- [ ] **X-C · Alışkanlık takviminde miktarları kaydet, düzelt ve geri al** (X8, X7) —
  Sayfa, dakika veya adet hedefi için aynı gün parça parça giriş yapabilirim. Son girişi geri alınca toplam düzelir. Geçmiş ayda hangi günlerde kayıt olduğunu görebilir, unutulan günü düzeltebilirim. Seri ve haftalık hedef birlikte yeniden hesaplanır.

- [ ] **X-D · Kişisel rutin oluştur, adım atla ve alışkanlığa ara ver** (X9, X10) —
  Hastalık veya tatil için alışkanlığa ara verebilirim. Ara günleri kaçırılmış sayılmaz ve bitişte rutin geri döner. Sıralı ve süreli adımlardan rutin oluşturabilirim. Bir adımı o gün atlamak şablonu değiştirmez.

<a id="y"></a>

### Y — Notlar, günlük ve dosyalar

Yazdığım bir şeyi aylar sonra bağlamıyla bulabileyim. Günlük kişisel kalsın.

- [ ] **Y-A · Günlük arşivinde tarihe göre ara ve şablonla yaz** (Y1, Y2) —
  Takvimden geçmiş bir günü açıp yazabilir ve düzenleyebilirim. Günlük içinde arama yapınca sonuç doğru tarihe gider. Kendi sorularımı veya boş sayfayı seçebilirim. Şablon değişince eski yazılar korunur.

- [ ] **Y-B · Notları defterlerde düzenle, seçilen not ve günlükleri Markdown olarak aktar** (Y3, Y10) —
  Notları defterlere ayırabilir, sabitleyebilir ve arşivleyebilirim. Defteri kaldırırken notları başka yere taşıyabilirim. Seçtiğim notları ve tarih aralığındaki günlüğü okunabilir Markdown olarak dışa aktarabilirim. Özel içerik açıkça seçilmeden pakete girmez.

- [ ] **Y-C · Çift yönlü not bağlantıları kur ve seçili satırlardan iş oluştur** (Y5, Y4) —
  Nota kişi, görev, varlık veya başka bir not bağlayabilirim. Hedefte geri bağlantı görünür, bağ kaldırılınca iki kayıt da kalır. Seçili satırları görev ya da alt göreve dönüştürebilirim. Kaynak metin korunur ve oluşturulan kayıttan nota dönebilirim.

- [ ] **Y-D · Not ve günlük sürümlerini karşılaştır ve geri yükle** (Y6) —
  Not veya günlükte eski metni güncel sürümle karşılaştırabilirim. Geri yükleme öncesindeki sürüme tekrar dönebilirim.

- [ ] **Y-E · Sesli not kaydet, dinle ve sil** (Y7) —
  Ses kaydını dinleyip saklayabilir veya silebilirim. Mikrofon izni verilmezse yazıyla devam edebilirim.

- [ ] **Y-F · Ekleri önizle, belgeyi tara ve cihazda çıkarılan metinde arama yap** (Y9, Y8) —
  Görselleri ve PDF’leri bağlı kayıttan önizleyebilirim. Desteklenmeyen dosyayı seçtiğim uygulamayla açabilirim. Seçtiğim belgeyi kırpıp ek olarak kaydedebilir, cihazda çıkarılan metni düzeltebilirim. Metin okunamazsa özgün görüntü korunur.

<a id="z"></a>

### Z — İnsanlar, aile ve ortak işler

Paylaşımda önce kimin neyi göreceği belirlensin. Tam cihaz yedeğini aileyle paylaşmak gerekmemeli.

- [ ] **Z-A · Kişi kartında özel günleri ve gizli hediye fikirlerini yönet** (Z1, Z3) —
  Rehberi aktarmadan doğum günü veya yıl dönümü ekleyebilirim. Yılı bilinmeyen tarih için yaş gösterilmez ve yaklaşan gün takvimde görünür. Kişiye özel fikirleri, bütçeyi ve alınanları takip edebilirim. Kişisel fikirler aile panosunda görünmez.

- [ ] **Z-B · Kişi kartında iletişimi, verilen sözleri ve ödünç alınan veya verilen eşyaları takip et** (Z2, AA5) —
  Kişi kartında görüşme notlarını ve verilen sözleri tarihe göre görebilirim. Yanlış işaretlenen görüşmeyi geri alınca sonraki iletişim önerisi düzelir. Eşyayı kişiye ve dönüş tarihine bağlayabilirim. İade edince açık hatırlatma kapanır.

- [ ] **Z-C · Yalnız seçilen listeyi önizle ve paylaş** (Z4) —
  SAF veya WebDAV üzerinden ayrı liste paketini göndermeden önce içeriğini görebilirim. Günlük, özel not, kişi kartı ve diğer listeler pakete girmez.

- [ ] **Z-D · İki cihazdan gelen liste değişikliklerini uzlaştır** (Z5) · Önkoşul **Z-C** —
  İki cihazın farklı satırlardaki değişikliklerini birlikte önizleyebilirim. Aynı satırda çelişki varsa karar verene kadar iki sürüm de korunur.

- [ ] **Z-E · Aile panosunda sorumlu ata, işi devret ve haftalık sırayı yönet** (Z6, Z7) · Önkoşul **Z-D** —
  Ortak işin sorumlusunu seçebilir, aile panosunu üyeye göre süzebilirim. Son değişikliğin hangi eşitlemede alındığı görünür. Haftalık işi üyeler arasında sırayla paylaştırabilirim. Tek seferlik değişiklik sonraki sırayı bozmaz.

- [ ] **Z-F · Alışveriş listesini grupla, miktarları birleştir ve önceki alışverişten ürün seç** (Z8, Z9) —
  Ürünleri miktar, birim ve reyonla gruplayabilirim. Aynı ürün tekrar eklenince uyumlu miktarları birleştirmeyi seçebilirim. Önceki alışverişten seçtiğim ürünleri yeni listeye alabilirim. İşaretler sıfırlanır ve eski liste değişmez.

<a id="aa"></a>

### AA — Ev, envanter ve bakım

Bir eşyanın nerede olduğunu, ne zaman bakım istediğini ve belgesini aynı karttan bulabileyim.

- [ ] **AA-A · Ev envanterini oda ve kutuya göre düzenle, QR etiketiyle aç** (AA1, AA8) —
  Varlıkta oda, kutu, seri numarası ve fotoğraf tutabilirim. Oda değiştirdiğimde bağlı bakım işleri kaybolmaz. Bir kutu için yazdırılabilir QR etiketi oluşturabilirim. Kod kişisel içerik taşımadan uygulamada ilgili envanteri açar, bulunamazsa elle arayabilirim.

- [ ] **AA-B · Garanti, iade ve belge yenileme uyarılarını yönet** (AA2, AA7) —
  Satın alma tarihinden iade ve garanti sonunu ayrı izleyebilirim. İlgili uyarıdan fişe veya belgeye ulaşabilirim. Pasaport, üyelik veya sözleşme için birden fazla yenileme uyarısı kurabilirim. Belge yenilenince eski tarihin uyarıları iptal edilir.

- [ ] **AA-C · Bakım defterinde tarih ve kilometreye göre sonraki işi belirle** (AA3, AA4) —
  Yapılan bakım, maliyet ve servis notunu varlıkta görebilirim. Geçmiş kaydı düzeltince sonraki bakım tarihi yeniden hesaplanır. Tarih ve kilometre eşiklerini birlikte tanımlayabilirim. İkisi de dolduğunda aynı bakım için tek iş açılır.

- [ ] **AA-D · Evcil hayvan ve bitki bakımını ortak listeden takip et** (AA6) · İlgili paket **Z-E** —
  Varlığa uygun bakım şablonundan seçtiğim işleri üretirim. Ortak listede en son kimin hangi işi yaptığını görebilirim.

<a id="ab"></a>

### AB — Mutfak ve tüketim

Alışveriş listesi, evdeki malzemeler ve haftalık yemek planı birlikte çalışsın.

- [ ] **AB-A · Kilerle alışveriş listesi arasında miktarları iki yönde aktar** (AB1, AB5) · İlgili paket **Z-F** —
  Miktarı eşik altına düşen ürünü alışverişe ekleyebilirim. Zaten listedeyse ikinci satır oluşturmadan miktarı güncelleyebilirim. İşaretlediğim ürünleri miktarlarını düzelterek stoğa aktarabilirim. Aynı alışverişin yeniden açılması stoğu iki kez artırmaz.

- [ ] **AB-B · Stok partilerini son kullanma tarihine göre takip et** (AB2) · Önkoşul **AB-A** —
  Aynı ürünü farklı tarihli partilere ayırabilir, önce bitecekleri görebilirim. Tüketilen parti için uyarı durur.

- [ ] **AB-C · Tarifleri porsiyonlandır, haftalık menüyü planla ve stokta eksik olanları listele** (AB3, AB4) · Önkoşul **AB-A** —
  Tarife malzemeler, adımlar ve hazırlık süresi ekleyebilirim. Porsiyon değişince ölçülebilir miktarlar yeniden hesaplanır. Tarifleri haftanın öğünlerine yerleştirebilirim. Eksikleri listeye aktarırken stok düşülür ve farklı birimler yanlışlıkla toplanmaz.

<a id="ac"></a>

### AC — Faturalar ve kişisel bütçe

Mevcut Finans görevlerini ve gider kayıtlarını kullanalım. Banka bağlantısı gerektirmeyen bir görünüm sunalım.

- [ ] **AC-A · Finans görevleriyle faturaları ve abonelik yenilemelerini takip et** (AC1, AC2) —
  Tutar, vade ve ödenme durumunu ay içinde görebilirim. Ödendi dediğimde bu dönem için en fazla bir gider oluşur. Aylık ve yıllık yenilemeleri para birimine göre ayrı toplamlarla görebilirim. Deneme süresi bitmeden hatırlatma kurup iptal edince gelecekteki yenilemeleri durdurabilirim.

- [ ] **AC-B · Aylık giderleri düzelt, alan bütçesini hesapla ve dönem dökümünü CSV’ye aktar** (AC3, AC4, AC9) —
  Giderin tarihini, tutarını ve alanını değiştirebilirim. Silmeyi geri aldığımda aylık toplam eski haline döner. Alan bazlı bütçenin ne kadarının kaldığını görebilirim. İadeyi kaydedince ilgili dönemin toplamı düzelir. Seçtiğim dönemi tarih, para birimi, alan ve tutarla CSV’ye aktarabilirim. İptal veya yazma hatasında giderler korunur.

- [ ] **AC-C · Okunan fişi kalemlere ayır ve kaydetmeden önce mükerrer kayıtları kontrol et** (AC5, AC6) —
  Okunan fişi birkaç alana paylaştırabilirim. Kalemler toplamla uyuşmuyorsa farkı görüp elle düzeltebilirim. Aynı gün, mağaza ve tutarda ikinci kayıt için önceki fişi inceleyebilirim. Gerçekten ayrı bir alışverişse yine de kaydedebilirim.

- [ ] **AC-D · Ortak masrafları kuruş farkı bırakmadan böl** (AC7) —
  Seçili gideri eşit veya farklı paylarla bölebilirim. Kuruş farkı dağıtıldığında paylar toplam tutara eşit olur.

- [ ] **AC-E · Birikim hedefine eklenen ve hedeften çekilen tutarları izle** (AC8) —
  Manuel ekleme ve geri çekmeleri tarihli olarak bir hedefe işleyebilirim. Gider toplamları bu hareketlerden etkilenmez.

<a id="ad"></a>

### AD — Kişisel takip ve iyi oluş

Bu araçları kullanıcı açar. Kullanıcının kendi kayıtlarını gösteririz, teşhis veya tedavi önerisi üretmeyiz.

- [ ] **AD-A · Günlük durum, uyku ve hareketi kaydet, kişisel eğilimleri karşılaştır** (AD1, AD2, AD4) —
  İstersem ruh hali, enerji ve kısa not kaydedebilirim. Bu bilgiler paylaşım özetlerinde ve kilit ekranında görünmez. Uyku aralığı ve etkinlik süresini elle girebilirim. Geceyi aşan uyku iki kez sayılmaz. Seçtiğim dönemde alışkanlık, uyku ve ruh hali kayıtlarını yan yana görebilirim. Eksik günler sıfır olarak çizilmez.

- [ ] **AD-B · İsteğe bağlı Health Connect verilerini kaynaklarıyla göster** (AD3) —
  Health Connect’ten seçtiğim veri türlerinin kaynağını ve son okuma zamanını görürüm. İzin iptalinde okuma durur ve manuel kayıt devam eder.

- [ ] **AD-C · Randevuya hazırlan, notları seçerek aktar ve ilaç geçmişini incele** (AD5, AD6) —
  Bir etkinliğe sorular, belgeler ve takip işleri bağlayabilirim. Yalnızca seçtiğim notları dışa aktarabilirim. Kendi işaretlediğim zamanları ve düzelttiğim kayıtları görebilirim. Aynı zaman aralığını tekrar işaretlerken önceki kayıt gösterilir.

- [ ] **AD-D · Özel döngü günlüğünü ve verilerin saklanmasını yönet** (AD7) —
  İstersem başlangıç, bitiş ve kişisel notları özel takvimde tutabilirim. Takibi kapatırken verileri saklama veya silme seçeneklerini görürüm.

- [ ] **AD-E · Odak oturumlarına hareket ve dinlenme molaları ekle** (AD8) —
  Odak oturumları arasında hareket veya dinlenme molası seçebilirim. Oturum bitince mola bildirimleri de durur.

<a id="ae"></a>

### AE — Okul, öğrenme, iş ve seyahat

Bu senaryolar mevcut proje, liste, not ve takvimden başlatılabilen isteğe bağlı şablonlar olsun.

- [ ] **AE-A · Ders ve vardiya takvimlerini döngülerden üret, istisnaları uygula** (AE1, AE5) —
  Dönem tarihleri ve dönüşümlü haftalarla dersleri üretebilirim. Tatil günlerini çıkarınca kalan haftaların düzeni korunur. Çalışma ve izin günü döngüsünü başlangıç tarihinden çoğaltabilirim. Bir vardiyayı değiştirmek diğer haftaları etkilemez.

- [ ] **AE-B · Okuma ve izleme ilerlemesini kaydet, not kartlarıyla aralıklı tekrar yap** (AE4, AE3) —
  Kitap, dizi veya kurs için sayfa ya da bölüm ilerlemesini kaydedebilirim. Sonraki oturumda kaldığım yer açılır. Notlardan soru ve yanıt kartları oluşturabilirim. Verdiğim değerlendirmeye göre sonraki tekrar tarihini görür ve değiştirebilirim.

- [ ] **AE-C · Başvuru aşamalarını ve takip uyarılarını projeden yönet** (AE7) —
  Başvuru aşaması, görüşme ve geri dönüş tarihlerini proje içinde görebilirim. Sonuçlanan başvurunun takip uyarıları durur.

- [ ] **AE-D · Çevrimdışı seyahat dosyası ve yolculuğa özel bavul listesi hazırla** (AE8, AE9) —
  Rezervasyonları, yerel saatleri, belgeleri ve yapılacakları günlere göre çevrimdışı görebilirim. Bir günün planını özel ekler olmadan paylaşabilirim. Seyahat süresine ve seçtiğim etkinliklere göre şablonları birleştirebilirim. Aynı malzeme iki listede geçiyorsa miktarı onaylayabilirim.

- [ ] **AE-E · Sınav, etkinlik veya taşınma tarihinden geriye doğru plan oluştur** (AE2, AE10) —
  Konuları kalan çalışma günlerine dağıtabilirim. Kaçırılan konuyu yeniden planlayınca sınav tarihi sabit kalır. Hedef güne göre geriye doğru görevler, alışveriş ve sorumlular oluşturabilirim. Tarih kayınca sabitlediğim işler yerinde kalır.

<a id="af"></a>

### AF — Kişiselleştirme ve erişilebilirlik

Herkes aynı yoğunlukta bilgi istemiyor. Tercihleri ilgili ekranda sunalım.

- [ ] **AF-A · Bugün bölümlerinin sırasını ve görünürlüğünü kişiselleştir** (AF1) —
  Bölümleri sıralayabilir, gizleyebilir ve varsayılana dönebilirim. Bölüm gizlemek içindeki kayıtları silmez.

- [ ] **AF-B · Büyük yazı, yüksek kontrast, TalkBack ve işlem menüleriyle erişilebilirliği iyileştir** (AF2, AF3) —
  Büyük yazıda işlem düğmelerine kaydırarak ulaşabilirim. Yüksek kontrastta durumlar simge veya metinle de ayırt edilir. TalkBack ile görevin durumunu, tarihini ve alt görev ilerlemesini tek sırada duyabilirim. Kaydırma veya sürükleme gerektiren her işlem menüden de yapılabilir.

- [ ] **AF-C · Klavye kısayolları ekle ve pencere daralınca ekran durumunu koru** (AF4) —
  Klavyeyle arama, yeni iş ve kaydetme işlemlerine ulaşabilirim. Pencere daralınca seçili kayıt, taslak ve kaydırma konumu korunur.

- [ ] **AF-D · Liste bileşenini ve hızlı kayıt kutucuğunu yapılandır** (AF6, AF7) —
  Ana ekran bileşenine istediğim listeyi veya kayıtlı görünümü sabitleyebilirim. İki bileşenin ayarı birbirini etkilemez. Android hızlı ayarlarından kısa kayıt açabilirim. Kilitliyken var olan içerik görünmez, vazgeçince boş kayıt kalmaz.

- [ ] **AF-E · Arama, tekrar ve yedekleme için çevrimdışı örnekler sun** (AF8) —
  İlgili ekranda örnekle arama, tekrar veya yedekleme yardımına ulaşabilirim. Örneği denemeden çıkınca gerçek veri değişmez.

<a id="ag"></a>

### AG — Otomasyon ve veri taşınabilirliği

Tekrarlanan işleri kurallarla azaltalım. Her öneri açıklanabilir ve geri alınabilir olsun.

- [ ] **AG-A · Kuralı dene, tetikleme döngülerini önle ve işlem günlüğünden geri al** (AG1, AG2) —
  “Bu proje bitince değerlendirme görevi aç” kuralını örnek kayıtla deneyebilirim. Birbirini tetikleyen kurallar kaydedilmeden önce uyarı verilir. Bir otomasyonun hangi kaydı neden değiştirdiğini görebilir, kuralı durdurabilirim. Geri alma sırasında sonradan elle yapılan değişiklikler korunur.

- [ ] **AG-B · CSV sütunlarını eşle ve hatalı satırları yeniden içe aktar** (AG5) —
  CSV sütunlarını başlık, tarih ve alanla eşleyip örnek satırları görebilirim. Hatalı satırları düzeltip yalnız onları tekrar aktarabilirim.

- [ ] **AG-C · Yedekten seçilen kayıtları ekleriyle kurtar** (AG6) —
  Doğrulanan yedekten tek proje veya kaydı ilişkili ekleriyle seçebilirim. Kimlik çakışmasında ayrı kopya oluşturabilir veya mevcut kaydı koruyabilirim.

- [ ] **AG-D · Cihaz değişiminde geri yükleme sonrası eksikleri göster** (AG7) —
  Yeni cihazda geri yükleme sonrası eksik izinleri, yeniden bağlanacak klasörleri ve kurulabilen alarmları görebilirim. Eksik erişim yerel kullanımı engellemez.

- [ ] **AG-E · Tek alanı özel bağlantıları koruyarak dışa aktar** (AG8) —
  Seçtiğim alanı görevler, notlar ve isteğe bağlı eklerle dışa aktarabilirim. Bağlantılı başka alanlardaki özel kayıtlar açık onay olmadan eklenmez.
