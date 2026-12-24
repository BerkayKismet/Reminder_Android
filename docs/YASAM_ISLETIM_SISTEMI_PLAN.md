# LifeOS — Yaşam asistanı yol haritası

LifeOS’un amacı, aklıma geleni kaydetmekten günün planını değiştirmeye kadar bana eşlik etmek. Örneğin toplantım uzadığında hangi sözümün aksayacağını görebilmeli, boş saatlerimi sorabilmeli ve yalnızca seçtiğim işleri taşıyabilmeliyim. Haftalık değerlendirmede aynı kayıtlar üzerinden hedeflerime ne kadar zaman ayırdığımı görebilmeliyim.

## Bir sohbet, bir paket

> `docs/YASAM_ISLETIM_SISTEMI_PLAN.md` dosyasındaki sıradaki açık paketi uygula.

[Çalışma kurallarını](../AGENTS.md) uygula. Plandan bu bölümü, seçim için gereken öncelik satırlarını, ilgili bölüm girişini ve tek kutuyu oku.

- Kod verildiyse o kutuyu bul. Aksi halde P1’den P2’ye, yukarıdan aşağıya ve soldan sağa ilerle. Her bölümde dosya sırasıyla önkoşulları karşılanan ilk açık kutuyu seç. Parantezdeki eski kimlikler kapsamı gösterir.
- **Önkoşul** gerekli davranışı, **ilgili paket** ortak akışı gösterir. Tamamlanmış bağımlılığı koddan ve [ilgili özellik belgesinden](../README.md#özellikler) doğrula.
- Kutunun tüm kabul koşullarını ve hatadan dönüşü doğrula. Tamamlanınca sonucu ilgili özellik belgesine yaz, README’yi güncelle, kutuyu ve atıflarını kaldır, tablodaki ilk açık kodları yenile. Diğer kodları koru. Kısmen biten işi kalan kapsamıyla aynı kodda açık bırak.

### Ortak ürün kuralları

- Bugün, Plan, Alanlar ve Daha fazla sekmelerini koru. Arama, hızlı ekleme ve şablon kitaplığını kullan. Haftalık değerlendirmeyi haftalık özetten, toplantı notunu etkinlikten aç. Karşılamada örnek kayıtlarla ilerle. Aynı iş için ikinci kayıt veya ayrı asistan gelen kutusu oluşturma.
- Önerinin dayandığı kaydı ve gerekçeyi göster. Toplu değişiklikte önce etkilenecek kayıtları göster, onay anında yeniden kontrol et. Vazgeçince hiçbir şeyi değiştirme. Geri alırken sonraki elle düzenlemeleri koru.
- Temel akışlar çevrimdışı çalışsın. Günlük, sağlık ve özel kayıtları kendiliğinden ortak listelere, dış özetlere veya öneri metinlerine taşıma.
- [Veri, yedek ve eşitleme rehberini](data-backup-sync.md) izle. Cihaza özgü tercihleri belirt. Bildirim izni yoksa ilgili iş uygulamada bulunabilsin.
- LifeOS yalnızca Türkiye’de kullanılacak. Arayüz, bildirim ve yardım metinlerini Türkçe yaz. Tarih, saat ve sayılarda Türkiye biçimlerini kullan. Dil veya bölge seçimi ekleme.
- Push sunucusu, rozet marketi ve yedek parolasını atlama da kapsam dışıdır.

## Öncelikler

| Öncelik | Kullanıcı ihtiyacı | Bölüm ve ilk açık paket |
| --- | --- | --- |
| P1 | Araçlara kolay ulaşayım, verilerimi kaybetmeden cihaz değiştireyim | [Kişiselleştirme · AF-B](#af), [kurtarma · AG-C](#ag) ve AG-D |
| P2 | Evi, alışverişi ve bütçeyi birlikte yöneteyim | [Envanter · AA-B](#aa), [mutfak · AB-A](#ab), [bütçe · AC-A](#ac) |
| P2 | Sağlığımı, öğrenmemi, işimi ve seyahatlerimi takip edeyim | [Kişisel takip · AD-A](#ad), [okul, iş ve seyahat · AE-A](#ae) |
| P2 | Sık yaptığım işlemleri hızlandırayım | P1 dışında kalan [kişiselleştirme · AF-C](#af) ve [otomasyon · AG-A](#ag) paketleri |

<a id="aa"></a>

### AA — Ev, envanter ve bakım

Bir eşyanın nerede olduğunu, ne zaman bakım istediğini ve belgesini aynı karttan bulabileyim.

- [x] **AA-A · Ev envanterini oda ve kutuya göre düzenle, QR etiketiyle aç** —
  Varlıkta oda, kutu, seri numarası ve fotoğraf tutabilirim. Oda değiştirdiğimde bağlı bakım işleri kaybolmaz. Bir kutu için yazdırılabilir QR etiketi oluşturabilirim. Kod kişisel içerik taşımadan uygulamada ilgili envanteri açar, bulunamazsa elle arayabilirim.

- [ ] **AA-B · Garanti, iade ve belge yenileme uyarılarını yönet** —
  Satın alma tarihinden iade ve garanti sonunu ayrı izleyebilirim. İlgili uyarıdan fişe veya belgeye ulaşabilirim. Pasaport, üyelik veya sözleşme için birden fazla yenileme uyarısı kurabilirim. Belge yenilenince eski tarihin uyarıları iptal edilir.

- [ ] **AA-C · Bakım defterinde tarih ve kilometreye göre sonraki işi belirle** —
  Yapılan bakım, maliyet ve servis notunu varlıkta görebilirim. Geçmiş kaydı düzeltince sonraki bakım tarihi yeniden hesaplanır. Tarih ve kilometre eşiklerini birlikte tanımlayabilirim. İkisi de dolduğunda aynı bakım için tek iş açılır.

- [ ] **AA-D · Evcil hayvan ve bitki bakımını ortak listeden takip et** —
  Varlığa uygun bakım şablonundan seçtiğim işleri üretirim. Ortak listede en son kimin hangi işi yaptığını görebilirim.

- [ ] **AA-E · Ev ve araç giderlerini bakım geçmişine bağla** · İlgili paket **AA-C** —
  Bakım kartından mevcut gideri seçebilir veya Finans’a bir kez işleyebilirim. Aracın yakıt ve bakım giderlerini dönem ve para birimine göre ayrı görebilirim. Bağı kaldırmak gideri silmez.

- [ ] **AA-F · Ev için çevrimdışı hazırlık listesi oluştur** · İlgili paket **AA-B** —
  Ev kartından buluşma yeri, ulaşılacak kişiler, çanta içeriği ve kontrol tarihlerini seçerek çevrimdışı açabilirim. Yazdırılacak kopyada yalnız işaretlediğim bilgiler bulunur. Aynı kontrol tarihini güncellediğimde eski uyarı kapanır.

<a id="ab"></a>

### AB — Mutfak ve tüketim

Alışveriş listesi, evdeki malzemeler ve haftalık yemek planı birlikte çalışsın.

- [ ] **AB-A · Kilerle alışveriş listesi arasında miktarları iki yönde aktar** —
  Miktarı eşik altına düşen ürünü alışverişe ekleyebilirim. Zaten listedeyse ikinci satır oluşturmadan miktarı güncelleyebilirim. İşaretlediğim ürünleri miktarlarını düzelterek stoğa aktarabilirim. Aynı alışverişin yeniden açılması stoğu iki kez artırmaz.

- [ ] **AB-B · Stok partilerini son kullanma tarihine göre takip et** · Önkoşul **AB-A** —
  Aynı ürünü farklı tarihli partilere ayırabilir, önce bitecekleri görebilirim. Tüketilen parti için uyarı durur.

- [ ] **AB-C · Tarifleri porsiyonlandır ve haftalık menüden alışveriş listesi çıkar** · Önkoşul **AB-A** —
  Malzemeleri, adımları ve hazırlık süresini kaydedip tarifleri haftanın öğünlerine yerleştirebilirim. Porsiyon değişince miktarlar yeniden hesaplanır. Haftalık ihtiyaçtan evdeki miktar bir kez çıkarılır. Uyumsuz birimler toplanmaz, liste hazırlamak fiziksel stoğu azaltmaz.

- [ ] **AB-D · Pişirilen öğünü ve israfı stoğa işle** · Önkoşul **AB-B**, **AB-C** —
  Yemeği hazırladığımda kullanılan miktarları önce süresi dolacak partilerden seçip düzeltebilirim. Atılan miktarı ayrı görebilirim. Kaydı yeniden açmak stoğu ikinci kez düşürmez, geri alma ilgili partileri düzeltir.

<a id="ac"></a>

### AC — Faturalar ve kişisel bütçe

Finans görevlerini, fiş okumayı ve gider kayıtlarını kullanalım. Tüm toplamları para birimine göre ayıralım. Örneğin 500 TL ile 20 avro iki ayrı toplam olarak görünsün. Banka bağlantısı gerekmemeli.

- [ ] **AC-A · Finans görevleriyle faturaları ve abonelik yenilemelerini takip et** —
  Tutar, vade ve ödenme durumunu ay içinde görebilirim. Ödendi dediğimde bu dönem için en fazla bir gider oluşur. Aylık ve yıllık yenilemeleri para birimine göre ayrı toplamlarla görebilirim. Deneme süresi bitmeden hatırlatma kurup iptal edince gelecekteki yenilemeleri durdurabilirim.

- [ ] **AC-B · Aylık giderleri düzelt ve alan bütçesini hesapla** —
  Giderin tarihini, tutarını ve alanını değiştirebilirim. İadeyi kaydedince ilgili dönemin toplamı ve kalan bütçe düzelir. Silmeyi geri aldığımda aylık toplam eski haline döner. Farklı para birimleri aynı toplama katılmaz.

- [ ] **AC-C · Okunan fişi kalemlere ayır ve kaydetmeden önce mükerrer kayıtları kontrol et** —
  Okunan fişi birkaç alana paylaştırabilirim. Kalemler toplamla uyuşmuyorsa farkı görüp elle düzeltebilirim. Aynı gün, mağaza ve tutarda ikinci kayıt için önceki fişi inceleyebilirim. Gerçekten ayrı bir alışverişse yine de kaydedebilirim.

- [ ] **AC-D · Ortak masrafları kuruş farkı bırakmadan böl** —
  Seçili gideri eşit veya farklı paylarla bölebilirim. Kuruş farkı dağıtıldığında paylar toplam tutara eşit olur.

- [ ] **AC-E · Birikim hedefine eklenen ve hedeften çekilen tutarları izle** —
  Manuel ekleme ve geri çekmeleri tarihli olarak bir hedefe işleyebilirim. Gider toplamları bu hareketlerden etkilenmez.

- [ ] **AC-F · Gelirleri ve yaklaşan ödemeleri aynı takvimde gör** · Önkoşul **AC-A**, **AC-B** —
  Düzenli veya tek seferlik gelir için beklenen tarih ve gerçekleşen tutarı kaydedebilirim. Bir sonraki gelire kadar vadesi gelenleri, ödenenleri ve henüz beklenenleri ayrı görürüm. Ödenen fatura hem beklenen hem gerçekleşen gider olarak sayılmaz.

- [ ] **AC-G · Borç, alacak ve taksitleri takip et** · İlgili paket **AC-D** —
  Kişiye bağlı bir borç veya alacağı vadeye bölebilir, kısmi ödeme kaydedebilirim. 1.000 TL borcun 400 TL’sini kapatınca 600 TL kalır. Ödemeyi geri alınca kalan tutar ve vade uyarısı düzelir. Kişiyle otomatik paylaşım yapılmaz.

- [ ] **AC-H · Dönem dökümünü CSV’ye aktar** —
  Finans’ta seçtiğim dönemin giderlerini tarih, para birimi, alan ve tutarla önizleyip dışa aktarabilirim. Kişisel notlar varsayılan olarak eklenmez. İptal veya yazma hatasında giderler ve dönem seçimim korunur.

<a id="ad"></a>

### AD — Kişisel takip ve iyi oluş

Kişisel takip araçları ilgili ekrandan doğrudan açılır. Uygulama kişisel kayıtları ve izin verilen Health Connect verilerini gösterir. Teşhis ve tedavi önerileri kapsam dışıdır.

- [ ] **AD-A · Günlük durum, uyku ve hareketi kaydet, kişisel eğilimleri karşılaştır** —
  İstersem ruh hali, enerji ve kısa not kaydedebilirim. Bu bilgiler paylaşım özetlerinde ve kilit ekranında görünmez. Uyku aralığı ve etkinlik süresini elle girebilirim. Geceyi aşan uyku iki kez sayılmaz. Seçtiğim dönemde alışkanlık, uyku ve ruh hali kayıtlarını yan yana görebilirim. Eksik günler sıfır olarak çizilmez.

- [ ] **AD-B · İzin verilen Health Connect verilerini kaynaklarıyla göster** —
  Health Connect’ten seçtiğim veri türlerinin kaynağını ve son okuma zamanını görürüm. İzin iptalinde okuma durur ve manuel kayıt devam eder.

- [ ] **AD-C · Randevuya hazırlan ve takip işlerini bağla** —
  Etkinlikten mevcut toplantı notunu randevu şablonuyla açıp sorular, belgeler ve takip işleri bağlayabilirim. Dışa aktarmadan önce yalnızca seçtiğim notları içeren özeti inceleyebilirim.

- [ ] **AD-F · İlaç işaretleme geçmişini incele ve düzelt** —
  İlaç kartında kendi işaretlediğim saatleri ve düzeltmeleri görebilirim. Aynı zaman aralığını tekrar işaretlerken önceki kayıt gösterilir. Yanlış işareti geri almak geçmişteki diğer günleri değiştirmez.

- [ ] **AD-D · Özel döngü günlüğünü ve verilerin saklanmasını yönet** —
  İstersem başlangıç, bitiş ve kişisel notları özel takvimde tutabilirim. Takibi kapatırken verileri saklama veya silme seçeneklerini görürüm.

- [ ] **AD-E · Mevcut odak molalarına hareket veya dinlenme seçeneği ekle** —
  Çalışma turları arasında mola türünü seçebilirim. Molayı atlayınca veya oturumu bitirince o molanın uyarısı durur.

- [ ] **AD-G · Antrenman planını gerçekleşen etkinlikle karşılaştır** · Önkoşul **AD-A** —
  Bir antrenman şablonunda hareket, set, tekrar veya süre belirleyip gerçekleşen değerleri değiştirebilirim. Seansı günlük hareket kaydıyla eşleştirince süre bir kez sayılır. Tek seferlik düzeltme şablonu değiştirmez.

<a id="ae"></a>

### AE — Okul, öğrenme, iş ve seyahat

Bu senaryoların şablonlarını ilgili proje, liste, not ve takvim akışlarından doğrudan aç.

- [ ] **AE-A · Ders ve vardiya takvimlerini döngülerden üret, istisnaları uygula** —
  Dönem tarihleri ve dönüşümlü haftalarla dersleri üretebilirim. Tatil günlerini çıkarınca kalan haftaların düzeni korunur. Çalışma ve izin günü döngüsünü başlangıç tarihinden çoğaltabilirim. Bir vardiyayı değiştirmek diğer haftaları etkilemez.

- [ ] **AE-B · Okuma ve izleme ilerlemesini kaydet, not kartlarıyla aralıklı tekrar yap** —
  Kitap, dizi veya kurs için sayfa ya da bölüm ilerlemesini kaydedebilirim. Sonraki oturumda kaldığım yer açılır. Notlardan soru ve yanıt kartları oluşturabilirim. Verdiğim değerlendirmeye göre sonraki tekrar tarihini görür ve değiştirebilirim.

- [ ] **AE-C · Başvuru aşamalarını ve takip uyarılarını projeden yönet** —
  Başvuru aşaması, görüşme ve geri dönüş tarihlerini proje içinde görebilirim. Sonuçlanan başvurunun takip uyarıları durur.

- [ ] **AE-D · Çevrimdışı seyahat dosyası ve yolculuğa özel bavul listesi hazırla** —
  Rezervasyonları, yerel saatleri, belgeleri ve yapılacakları günlere göre çevrimdışı görebilirim. Bir günün planını özel ekler olmadan paylaşabilirim. Seyahat süresine ve seçtiğim etkinliklere göre şablonları birleştirebilirim. Aynı malzeme iki listede geçiyorsa miktarı onaylayabilirim.

- [ ] **AE-E · Sınav, etkinlik veya taşınma tarihinden geriye doğru plan oluştur** —
  Konuları kalan çalışma günlerine dağıtabilirim. Kaçırılan konuyu yeniden planlayınca sınav tarihi sabit kalır. Mevcut proje şablonuyla hedef günden geriye doğru görevleri ve alışverişi önizleyebilirim. Tarih kayınca sabitlediğim işler yerinde kalır. Ortak işlerde sorumlular aile panosundan seçilir.

- [ ] **AE-F · Ders bazında notları ve teslimleri birlikte izle** —
  Ders kartından sınav ve ödevleri mevcut takvim kayıtlarına bağlayabilir, puan ve ağırlık girebilirim. Sonucu açıklanmayan ödev sıfır sayılmaz. Ağırlıklar eksikse ortalamanın hangi sonuçlara dayandığını görürüm.

- [ ] **AE-G · Mesai ve izin geçmişini tut** · İlgili paket **AE-A** —
  Vardiya veya iş etkinliği üzerinde gerçekleşen giriş, çıkış ve mola sürelerini kaydedebilirim. Gece yarısını geçen vardiya iki kez sayılmaz. Seçtiğim dönemde planlanan saatler, çalıştığım süre ve izin günleri ayrı görünür.

<a id="af"></a>

### AF — Kişiselleştirme ve erişilebilirlik

Erişilebilirlik ve sıralama tercihlerini ilgili ekranda sunalım.

- [ ] **AF-B · Büyük yazı, yüksek kontrast, TalkBack ve işlem menüleriyle erişilebilirliği iyileştir** —
  Büyük yazıda işlem düğmelerine kaydırarak ulaşabilirim. Yüksek kontrastta durumlar simge veya metinle de ayırt edilir. TalkBack ile görevin durumunu, tarihini ve alt görev ilerlemesini tek sırada duyabilirim. Kaydırma veya sürükleme gerektiren her işlem menüden de yapılabilir.
  Plan’daki görev menüsü ve satır özeti ile görev formundaki işlem düğmeleri güncellendi. Kalan kabul kontrolü, cihazda TalkBack ve büyük yazıyla görev menüsü, elle sıralama ve form düğmelerinin doğrulanmasıdır.

- [ ] **AF-C · Klavye kısayolları ekle ve pencere daralınca ekran durumunu koru** —
  Klavyeyle arama, yeni iş ve kaydetme işlemlerine ulaşabilirim. Pencere daralınca seçili kayıt, taslak ve kaydırma konumu korunur.

- [ ] **AF-D · Liste bileşenini ve hızlı kayıt kutucuğunu yapılandır** —
  Ana ekran bileşenine istediğim listeyi veya kayıtlı görünümü sabitleyebilirim. İki bileşenin ayarı birbirini etkilemez. Android hızlı ayarlarından kısa kayıt açabilirim. Kilitliyken var olan içerik görünmez, vazgeçince boş kayıt kalmaz.

- [ ] **AF-E · Arama, tekrar ve yedekleme için çevrimdışı örnekler sun** —
  İlgili ekranda örnekle arama, tekrar veya yedekleme yardımına ulaşabilirim. Örneği denemeden çıkınca gerçek veri değişmez.

<a id="ag"></a>

### AG — Otomasyon ve veri taşınabilirliği

Tekrarlanan işleri kurallarla azaltalım. Her öneri açıklanabilir ve geri alınabilir olsun.

- [ ] **AG-A · Kuralı dene, tetikleme döngülerini önle ve işlem günlüğünden geri al** —
  “Bu proje bitince değerlendirme görevi aç” kuralını örnek kayıtla deneyebilirim. Birbirini sürekli tetikleyecek kurallar için kaydetmeden önce uyarı alırım. Döngüyü kaldırmadan kuralları etkinleştiremem. Aynı olay tekrar işlendiğinde ikinci görev oluşmaz. Hangi kaydın neden değiştiğini görebilir, kuralı durdurabilir ve sonraki elle düzenlemeleri koruyarak işlemi geri alabilirim.

- [ ] **AG-B · CSV sütunlarını eşle ve hatalı satırları yeniden içe aktar** —
  CSV sütunlarını başlık, tarih ve alanla eşleyip örnek satırları görebilirim. Hatalı satırları düzeltip yalnız onları tekrar aktarabilirim.

- [ ] **AG-C · Yedekten seçilen kayıtları ekleriyle kurtar** —
  Doğrulanan yedekten tek proje veya kaydı ilişkili ekleriyle seçebilirim. Kimlik çakışmasında ayrı kopya oluşturabilir veya mevcut kaydı koruyabilirim.

- [ ] **AG-D · Cihaz değişiminde geri yükleme sonrası eksikleri göster** —
  Yeni cihazda geri yükleme sonrası eksik izinleri, yeniden bağlanacak klasörleri ve kurulabilen alarmları görebilirim. Eksik erişim yerel kullanımı engellemez.

- [ ] **AG-E · Tek alanı özel bağlantıları koruyarak dışa aktar** —
  Seçtiğim alanı görevler, notlar ve isteğe bağlı eklerle dışa aktarabilirim. Bağlantılı başka alanlardaki özel kayıtlar açık onay olmadan eklenmez.

- [ ] **AG-F · İzinleri ve dış veri bağlantılarını tek yerden yönet** —
  Ayarlar’da takvim, rehber, Health Connect, konum ve eşitleme için hangi özelliğin hangi erişimi kullandığını ve varsa son başarılı işlemi görürüm. Bağlantıyı kapatınca yeni erişim ve ilgili arka plan işi durur. Yerel kayıtlar korunur, yeniden bağlama aynı ekrandan başlar.
