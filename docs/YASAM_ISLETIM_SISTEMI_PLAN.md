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
| P1 | Rutinlerimi sürdüreyim, zamanımı doğru hesaplayayım | [Odak ve rutinler · X-C](#x) |
| P1 | Soru sorayım, önerinin nedenini göreyim ve günümü yeniden planlayayım | [Günlük asistan · AH-A](#ah) |
| P1 | Araçlara kolay ulaşayım, verilerimi kaybetmeden cihaz değiştireyim | [Kişiselleştirme · AF-A](#af) ve AF-B, [kurtarma · AG-C](#ag) ve AG-D |
| P1 | Bilgiyi bulayım ve işe dönüştüreyim | [Notlar ve günlük · Y-A](#y) |
| P2 | Ailemle neyi paylaştığımı yöneteyim | [İnsanlar ve aile · Z-A](#z) |
| P2 | Evi, alışverişi ve bütçeyi birlikte yöneteyim | [Envanter · AA-A](#aa), [mutfak · AB-A](#ab), [bütçe · AC-A](#ac) |
| P2 | Sağlığımı, öğrenmemi, işimi ve seyahatlerimi takip edeyim | [Kişisel takip · AD-A](#ad), [okul, iş ve seyahat · AE-A](#ae) |
| P2 | Sık yaptığım işlemleri hızlandırayım | P1 dışında kalan [kişiselleştirme · AF-C](#af) ve [otomasyon · AG-A](#ag) paketleri |

<a id="x"></a>

### X — Odak, alışkanlık ve rutinler

Plan değiştiğinde kullanıcının tercihi puanlamanın önüne geçsin.

- [ ] **X-C · Alışkanlık takviminde miktarları kaydet, düzelt ve geri al** (X8, X7) —
  Sayfa, dakika veya adet girebilirim. Günlük hedefim 20 sayfaysa 8 ve 12 sayfalık iki girişten sonra hedefe ulaşırım. Son girişi geri aldığımda 8 sayfam korunur. Bugün ve widget üzerinden tamamlama önceki miktarı silmez. Geçmiş ayda kayıtlı günleri görüp bir günü düzelttiğimde seri, haftalık gün sayısı ve bağlı hedef birlikte güncellenir.

- [ ] **X-D · Kişisel rutin oluştur ve bir adımı yalnız bugün atla** (X10) —
  Sabah veya akşam şablonundan ya da boş bir rutinden başlayıp adımları sıralayabilir ve süre verebilirim. Yarıda bıraktığım rutine aynı gün kaldığım yerden dönebilirim. Bir adımı atlamak ertesi günün şablonunu değiştirmez.

- [ ] **X-E · Alışkanlığa tarih aralığıyla ara ver** (X9) —
  Ara günlerinde alışkanlık kaçırılmış sayılmaz, seri korunur ve o günler tamamlanmış gibi hedefe eklenmez. Bitişte veya erken dönüşte geçmiş uyarılar birikmez. Bu seçim diğer alışkanlıkları ve ilaç hatırlatmalarını etkilemez.

- [ ] **X-F · Çalışma parçalarını süre ve hedeflerde bir kez say** —
  120 dakikalık işi aynı haftanın iki gününe eşit böldüğümde Plan’da her güne 60 dakika, haftalık yüke toplam 120 dakika eklenir. Ana işin tarihi korunur. İlk parçayı bitirince 60 dakika kalır. Parçalar proje hedefindeki iş sayısını artırmaz, ana işi kapatma kararı bende kalır.

<a id="ah"></a>

### AH — Günlük asistan ve yeniden planlama

“Şimdi ne?”, Bugün odak, boşluk bulma ve Haftaya dağıt aynı planı kullansın. Sorular mevcut aramadan, değişiklikler ilgili kaydın önizlemesinden ilerlesin. Örnek sorular internet veya model indirme gerektirmesin.

- [ ] **AH-A · Şimdi ne? önerisini odak seçimimle uyumlu hale getir** —
  Uygun bir işi sabitlediğimde daha yüksek puanlı bir görev onu geçmez. Diğer öneriler süre ve enerji seçimime uyar. Önkoşulu açık bir iş, gecikmiş olsa bile önerilmez. Engelini görebilirim. Uygun görev yoksa filtreleri gevşetebilir veya sıradaki alışkanlığı açabilirim.

- [ ] **AH-B · Aramada Türkçe soruları kayıtlarıyla yanıtla** —
  “Bu hafta kimden yanıt bekliyorum?” ve “Yarın 45 dakikalık boşluğum ne zaman?” sorularında anlaşılan tarih aralığını, kişi veya süreyi düzeltebilirim. Sonuç ilgili bekleme kaydını veya Plan’daki boşluğu açar. Anlaşılmayan soruda metin normal aramada kalır, kayıt oluşmaz.

- [ ] **AH-C · Bulduğum kayıt üzerinde Türkçe komutla işlem yap** · Önkoşul **AH-B** —
  “Sunumu yarın 14.00’e taşı” dediğimde aynı başlıklı iki görev varsa birini seçerim. Eski ve yeni plan saatini, bildirim etkisini ve olası çakışmayı görürüm. Onayla yalnız seçilen kayıt taşınır, teslim tarihi korunur. İşlemi geri alabilirim.

- [ ] **AH-D · Haftalık uygun saatlerimi ve istisnaları belirle** —
  Plan’da hafta içi iki çalışma aralığı, pazar için sıfır kapasite ve tek bir pazar için 60 dakikalık istisna tanımlayabilirim. Boşluk arama, saat önerisi ve Haftaya dağıt bu sınırları uygular. Tercih girmediysem mevcut varsayılanlar korunur.

- [ ] **AH-E · Gün aksadığında kalan işleri yeniden yerleştir** · Önkoşul **AH-D**, **X-F** —
  Toplantıyı uzattığımda çakışan tek seferlik işleri ve kalan boşlukları Plan’da görürüm. Yalnız seçtiğim işler taşınır. Sabitlediğim işler ve etkinlikler yerinde kalır. Teslime kadar sığmayan veya önkoşulu açık işler gerekçesiyle ayrı görünür. Önizleme eskirse seçimlerimi kaybetmeden yenileyebilirim.

- [ ] **AH-F · Gelen kutusunu sırayla işle** —
  Bugün’den tarihsiz kayıtları tek tek planlayabilir, projeye ekleyebilir, yanıt beklemeye alabilir veya geçebilirim. İşlenen kayıt çoğalmaz. Yarıda çıkınca ilk işlenmemiş kayda dönerim. Yazma hatasında metin ve seçimlerim korunur.

- [ ] **AH-G · Haftalık değerlendirmeden hedefe zaman ayır** · İlgili paket **AH-D** —
  Haftalık özette bir hedef için gereken tempoyu, bağlı projedeki planlanmış işleri ve kaydettiğim odak süresini görürüm. Örneğin üç çalışma beklediğim hafta iki oturum planlıysa üçüncü oturum için boş saat seçebilirim. Planlanan oturum, tamamlanmadan gerçekleşen ilerlemeye yazılmaz.

- [ ] **AH-H · Akşam kapanışında yarının hazırlıklarını göster** —
  Yarınki ilk etkinliğin bağlı işlerini, teslimi yaklaşan ama planlanmamış görevleri ve takip tarihi gelen sözleri tek listede görürüm. Aynı görev iki koşula uyuyorsa iki gerekçe tek satırda görünür. Hazırlığı bu akşama alabilir veya öneriyi geçebilirim. Kendiliğinden yeni bildirim kurulmaz.

- [ ] **AH-I · Dışarı çıkmadan aynı yerdeki işleri bir araya getir** —
  Kayıtlı bir yer seçtiğimde oraya bağlı açık işleri ve o yerdeki etkinlikleri birlikte görebilirim. Örneğin iş yerindeki toplantıdan önce teslim edilecek evrakı seçip hazırlık listeme ekleyebilirim. Konum izni olmadan da yer seçebilirim. Aynı işi iki kez seçmek ikinci görev oluşturmaz.

<a id="y"></a>

### Y — Notlar, günlük ve dosyalar

Yazdığım bir şeyi aylar sonra bağlamıyla bulabileyim. Günlük kişisel kalsın.

- [ ] **Y-A · Günlük arşivinde tarihe göre ara ve şablonla yaz** (Y1, Y2) —
  Takvimden geçmiş bir günü açıp yazabilir ve düzenleyebilirim. Günlük içinde arama yapınca sonuç doğru tarihe gider. Kendi sorularımı veya boş sayfayı seçebilirim. Şablon değişince eski yazılar korunur.

- [ ] **Y-B · Notları defterlerde düzenle, seçilen not ve günlükleri Markdown olarak aktar** (Y3, Y10) —
  Notları defterlere ayırabilir, sabitleyebilir ve arşivleyebilirim. Defteri kaldırırken notları başka yere taşıyabilirim. Seçtiğim notları ve tarih aralığındaki günlüğü okunabilir Markdown olarak dışa aktarabilirim. Özel içerik açıkça seçilmeden pakete girmez.

- [ ] **Y-C · Çift yönlü not bağlantıları kur ve seçili satırlardan iş oluştur** (Y5, Y4) —
  Nota kişi, görev, proje, varlık veya başka bir not bağlayabilirim. Hedefte geri bağlantı görünür, bağ kaldırılınca iki kayıt da kalır. Seçili satırları görev ya da alt göreve dönüştürebilirim. Kaynak metin korunur ve oluşturulan kayıttan nota dönebilirim.

- [ ] **Y-D · Not ve günlük sürümlerini karşılaştır ve geri yükle** (Y6) —
  Not veya günlükte eski metni güncel sürümle karşılaştırabilirim. Geri yükleme öncesindeki sürüme tekrar dönebilirim.

- [ ] **Y-E · Sesli not kaydet, dinle ve sil** (Y7) —
  Ses kaydını dinleyip saklayabilir veya silebilirim. Mikrofon izni verilmezse yazıyla devam edebilirim.

- [ ] **Y-F · Ekleri bağlı kayıttan önizle** (Y9) —
  Görselleri ve PDF’leri bağlı kayıttan önizleyebilirim. Desteklenmeyen dosyayı seçtiğim uygulamayla açabilirim. Eksik dosyada bağlı kaydı düzenlemeye devam edebilirim.

- [ ] **Y-G · Belgeyi tara ve cihazda çıkarılan metinde ara** (Y8) · İlgili paket **Y-F** —
  Seçtiğim belgeyi kırpıp ek olarak kaydedebilir, çıkarılan metni düzeltebilirim. Arama sonucu ilgili sayfayı açar. Okuma başarısızsa özgün görüntü korunur. Özel belgelerin metni genel arama önerilerine girmez.

- [ ] **Y-H · Bir konunun geçmişini tek yerde gör** · Önkoşul **Y-C** —
  Kişi, proje veya varlık kartından bağlı notları, kararları, görevleri ve ekleri tarihe göre inceleyebilirim. Örneğin bir araç için son servis notundan faturaya dönebilirim. Bağlantıyı kaldırınca kayıt geçmişten çıkar, kaynağı korunur. Günlük otomatik bağlanmaz.

<a id="z"></a>

### Z — İnsanlar, aile ve ortak işler

Paylaşımda önce kimin neyi göreceği belirlensin. Tam cihaz yedeğini aileyle paylaşmak gerekmemeli.

- [ ] **Z-A · Kişi kartında özel günleri ve gizli hediye fikirlerini yönet** (Z1, Z3) —
  Rehberden aktarmadan doğum günü, yıl dönümü veya yılı bilinmeyen özel gün ekleyebilirim. Yaklaşan gün takvimde bir kez görünür. Yılı bilinmiyorsa yaş gösterilmez. Kişiye özel fikirleri, bütçeyi ve alınanları takip edebilirim. Kişisel fikirler aile panosunda görünmez.

- [ ] **Z-B · Kişi kartında iletişimi, verilen sözleri ve ödünç alınan veya verilen eşyaları takip et** (Z2, AA5) —
  Kişi kartında görüşme notlarını ve verilen sözleri tarihe göre görebilirim. Yanlış işaretlenen görüşmeyi geri alınca sonraki iletişim önerisi düzelir. Eşyayı kişiye ve dönüş tarihine bağlayabilirim. İade edince açık hatırlatma kapanır.

- [ ] **Z-C · Yalnız seçilen listeyi önizle, paylaş ve diğer cihazda aç** (Z4) —
  SAF veya WebDAV üzerinden göndermeden önce paylaşılacak satırları görürüm. Günlük, özel notlar ve görevler, kişi kartları, ekler ve başka listeler pakete girmez. Alıcı listeyi önizleyip mevcut verisini değiştirmeden ekleyebilir. Aynı paketi tekrar açmak listeyi çoğaltmaz.

- [ ] **Z-D · İki cihazdan gelen liste değişikliklerini uzlaştır** (Z5) · Önkoşul **Z-C** —
  İki cihazdan gelen farklı satırlardaki değişiklikleri birlikte önizleyebilirim. Aynı satırda çelişki varsa karar verene kadar iki sürüm de korunur. Buna birimizin silip diğerimizin düzenlediği satırlar da dahildir. Aynı güncellemeyi tekrar almak silinen işi geri getirmez.

- [ ] **Z-G · Ortak listeye erişimi ve paylaşımı sonlandır** · Önkoşul **Z-D** —
  Liste sahibi olarak katılımcıyı çıkarabilir veya paylaşımı durdurabilirim. Eski davetle yeniden katılım engellenir. Klasör erişimi sürüyorsa uygulama paylaşımın kesildiğini varsaymaz. Yeni gönderimleri durdurur, erişimi nereden kaldıracağımı ve indirilmiş kopyaların diğer cihazlarda kalabileceğini gösterir.

- [ ] **Z-E · Aile panosunda sorumlu ata, işi devret ve haftalık sırayı yönet** (Z6, Z7) · Önkoşul **Z-D** —
  Ortak işin sorumlusunu seçebilir, aile panosunu üyeye göre süzebilirim. Son değişikliğin hangi eşitlemede alındığı görünür. Haftalık işi üyeler arasında sırayla paylaştırabilirim. Tek seferlik değişiklik sonraki sırayı bozmaz.

- [ ] **Z-F · Alışveriş listesini grupla, miktarları birleştir ve önceki alışverişten ürün seç** (Z8, Z9) —
  Ürünleri miktar, birim ve reyonla gruplayabilirim. Aynı ürün tekrar eklenince uyumlu miktarları birleştirmeyi seçebilirim. Önceki alışverişten seçtiğim ürünleri yeni listeye alabilirim. İşaretler sıfırlanır ve eski liste değişmez.

- [ ] **Z-H · Aile takviminde ortak zamanı bul** · Önkoşul **Z-D** —
  Seçtiğim gün için yalnız paylaşmak istediğim meşgul saatleri liste üyelerine açabilirim. Etkinlik adı, yer ve notlar görünmez. Son alınan saatlere göre ortak boşluğu ve bilgilerin güncelliğini görürüm. Yanıt vermeyen üye müsait sayılmaz.

<a id="aa"></a>

### AA — Ev, envanter ve bakım

Bir eşyanın nerede olduğunu, ne zaman bakım istediğini ve belgesini aynı karttan bulabileyim.

- [ ] **AA-A · Ev envanterini oda ve kutuya göre düzenle, QR etiketiyle aç** (AA1, AA8) —
  Varlıkta oda, kutu, seri numarası ve fotoğraf tutabilirim. Oda değiştirdiğimde bağlı bakım işleri kaybolmaz. Bir kutu için yazdırılabilir QR etiketi oluşturabilirim. Kod kişisel içerik taşımadan uygulamada ilgili envanteri açar, bulunamazsa elle arayabilirim.

- [ ] **AA-B · Garanti, iade ve belge yenileme uyarılarını yönet** (AA2, AA7) —
  Satın alma tarihinden iade ve garanti sonunu ayrı izleyebilirim. İlgili uyarıdan fişe veya belgeye ulaşabilirim. Pasaport, üyelik veya sözleşme için birden fazla yenileme uyarısı kurabilirim. Belge yenilenince eski tarihin uyarıları iptal edilir.

- [ ] **AA-C · Bakım defterinde tarih ve kilometreye göre sonraki işi belirle** (AA3, AA4) —
  Yapılan bakım, maliyet ve servis notunu varlıkta görebilirim. Geçmiş kaydı düzeltince sonraki bakım tarihi yeniden hesaplanır. Tarih ve kilometre eşiklerini birlikte tanımlayabilirim. İkisi de dolduğunda aynı bakım için tek iş açılır.

- [ ] **AA-D · Evcil hayvan ve bitki bakımını ortak listeden takip et** (AA6) · Önkoşul **Z-E** —
  Varlığa uygun bakım şablonundan seçtiğim işleri üretirim. Ortak listede en son kimin hangi işi yaptığını görebilirim.

- [ ] **AA-E · Ev ve araç giderlerini bakım geçmişine bağla** · İlgili paket **AA-C** —
  Bakım kartından mevcut gideri seçebilir veya Finans’a bir kez işleyebilirim. Aracın yakıt ve bakım giderlerini dönem ve para birimine göre ayrı görebilirim. Bağı kaldırmak gideri silmez.

- [ ] **AA-F · Ev için çevrimdışı hazırlık listesi oluştur** · İlgili paket **AA-B** —
  Ev kartından buluşma yeri, ulaşılacak kişiler, çanta içeriği ve kontrol tarihlerini seçerek çevrimdışı açabilirim. Yazdırılacak kopyada yalnız işaretlediğim bilgiler bulunur. Aynı kontrol tarihini güncellediğimde eski uyarı kapanır.

<a id="ab"></a>

### AB — Mutfak ve tüketim

Alışveriş listesi, evdeki malzemeler ve haftalık yemek planı birlikte çalışsın.

- [ ] **AB-A · Kilerle alışveriş listesi arasında miktarları iki yönde aktar** (AB1, AB5) · Önkoşul **Z-F** —
  Miktarı eşik altına düşen ürünü alışverişe ekleyebilirim. Zaten listedeyse ikinci satır oluşturmadan miktarı güncelleyebilirim. İşaretlediğim ürünleri miktarlarını düzelterek stoğa aktarabilirim. Aynı alışverişin yeniden açılması stoğu iki kez artırmaz.

- [ ] **AB-B · Stok partilerini son kullanma tarihine göre takip et** (AB2) · Önkoşul **AB-A** —
  Aynı ürünü farklı tarihli partilere ayırabilir, önce bitecekleri görebilirim. Tüketilen parti için uyarı durur.

- [ ] **AB-C · Tarifleri porsiyonlandır ve haftalık menüden alışveriş listesi çıkar** (AB3, AB4) · Önkoşul **AB-A** —
  Malzemeleri, adımları ve hazırlık süresini kaydedip tarifleri haftanın öğünlerine yerleştirebilirim. Porsiyon değişince miktarlar yeniden hesaplanır. Haftalık ihtiyaçtan evdeki miktar bir kez çıkarılır. Uyumsuz birimler toplanmaz, liste hazırlamak fiziksel stoğu azaltmaz.

- [ ] **AB-D · Pişirilen öğünü ve israfı stoğa işle** · Önkoşul **AB-B**, **AB-C** —
  Yemeği hazırladığımda kullanılan miktarları önce süresi dolacak partilerden seçip düzeltebilirim. Atılan miktarı ayrı görebilirim. Kaydı yeniden açmak stoğu ikinci kez düşürmez, geri alma ilgili partileri düzeltir.

<a id="ac"></a>

### AC — Faturalar ve kişisel bütçe

Finans görevlerini, fiş okumayı ve gider kayıtlarını kullanalım. Tüm toplamları para birimine göre ayıralım. Örneğin 500 TL ile 20 avro iki ayrı toplam olarak görünsün. Banka bağlantısı gerekmemeli.

- [ ] **AC-A · Finans görevleriyle faturaları ve abonelik yenilemelerini takip et** (AC1, AC2) —
  Tutar, vade ve ödenme durumunu ay içinde görebilirim. Ödendi dediğimde bu dönem için en fazla bir gider oluşur. Aylık ve yıllık yenilemeleri para birimine göre ayrı toplamlarla görebilirim. Deneme süresi bitmeden hatırlatma kurup iptal edince gelecekteki yenilemeleri durdurabilirim.

- [ ] **AC-B · Aylık giderleri düzelt ve alan bütçesini hesapla** (AC3, AC4) —
  Giderin tarihini, tutarını ve alanını değiştirebilirim. İadeyi kaydedince ilgili dönemin toplamı ve kalan bütçe düzelir. Silmeyi geri aldığımda aylık toplam eski haline döner. Farklı para birimleri aynı toplama katılmaz.

- [ ] **AC-C · Okunan fişi kalemlere ayır ve kaydetmeden önce mükerrer kayıtları kontrol et** (AC5, AC6) —
  Okunan fişi birkaç alana paylaştırabilirim. Kalemler toplamla uyuşmuyorsa farkı görüp elle düzeltebilirim. Aynı gün, mağaza ve tutarda ikinci kayıt için önceki fişi inceleyebilirim. Gerçekten ayrı bir alışverişse yine de kaydedebilirim.

- [ ] **AC-D · Ortak masrafları kuruş farkı bırakmadan böl** (AC7) —
  Seçili gideri eşit veya farklı paylarla bölebilirim. Kuruş farkı dağıtıldığında paylar toplam tutara eşit olur.

- [ ] **AC-E · Birikim hedefine eklenen ve hedeften çekilen tutarları izle** (AC8) —
  Manuel ekleme ve geri çekmeleri tarihli olarak bir hedefe işleyebilirim. Gider toplamları bu hareketlerden etkilenmez.

- [ ] **AC-F · Gelirleri ve yaklaşan ödemeleri aynı takvimde gör** · Önkoşul **AC-A**, **AC-B** —
  Düzenli veya tek seferlik gelir için beklenen tarih ve gerçekleşen tutarı kaydedebilirim. Bir sonraki gelire kadar vadesi gelenleri, ödenenleri ve henüz beklenenleri ayrı görürüm. Ödenen fatura hem beklenen hem gerçekleşen gider olarak sayılmaz.

- [ ] **AC-G · Borç, alacak ve taksitleri takip et** · İlgili paket **AC-D** —
  Kişiye bağlı bir borç veya alacağı vadeye bölebilir, kısmi ödeme kaydedebilirim. 1.000 TL borcun 400 TL’sini kapatınca 600 TL kalır. Ödemeyi geri alınca kalan tutar ve vade uyarısı düzelir. Kişiyle otomatik paylaşım yapılmaz.

- [ ] **AC-H · Dönem dökümünü CSV’ye aktar** (AC9) —
  Finans’ta seçtiğim dönemin giderlerini tarih, para birimi, alan ve tutarla önizleyip dışa aktarabilirim. Kişisel notlar varsayılan olarak eklenmez. İptal veya yazma hatasında giderler ve dönem seçimim korunur.

<a id="ad"></a>

### AD — Kişisel takip ve iyi oluş

Kişisel takip araçları ilgili ekrandan doğrudan açılır. Uygulama kişisel kayıtları ve izin verilen Health Connect verilerini gösterir. Teşhis ve tedavi önerileri kapsam dışıdır.

- [ ] **AD-A · Günlük durum, uyku ve hareketi kaydet, kişisel eğilimleri karşılaştır** (AD1, AD2, AD4) —
  İstersem ruh hali, enerji ve kısa not kaydedebilirim. Bu bilgiler paylaşım özetlerinde ve kilit ekranında görünmez. Uyku aralığı ve etkinlik süresini elle girebilirim. Geceyi aşan uyku iki kez sayılmaz. Seçtiğim dönemde alışkanlık, uyku ve ruh hali kayıtlarını yan yana görebilirim. Eksik günler sıfır olarak çizilmez.

- [ ] **AD-B · İzin verilen Health Connect verilerini kaynaklarıyla göster** (AD3) —
  Health Connect’ten seçtiğim veri türlerinin kaynağını ve son okuma zamanını görürüm. İzin iptalinde okuma durur ve manuel kayıt devam eder.

- [ ] **AD-C · Randevuya hazırlan ve takip işlerini bağla** (AD5) —
  Etkinlikten mevcut toplantı notunu randevu şablonuyla açıp sorular, belgeler ve takip işleri bağlayabilirim. Dışa aktarmadan önce yalnızca seçtiğim notları içeren özeti inceleyebilirim.

- [ ] **AD-F · İlaç işaretleme geçmişini incele ve düzelt** (AD6) —
  İlaç kartında kendi işaretlediğim saatleri ve düzeltmeleri görebilirim. Aynı zaman aralığını tekrar işaretlerken önceki kayıt gösterilir. Yanlış işareti geri almak geçmişteki diğer günleri değiştirmez.

- [ ] **AD-D · Özel döngü günlüğünü ve verilerin saklanmasını yönet** (AD7) —
  İstersem başlangıç, bitiş ve kişisel notları özel takvimde tutabilirim. Takibi kapatırken verileri saklama veya silme seçeneklerini görürüm.

- [ ] **AD-E · Mevcut odak molalarına hareket veya dinlenme seçeneği ekle** (AD8) —
  Çalışma turları arasında mola türünü seçebilirim. Molayı atlayınca veya oturumu bitirince o molanın uyarısı durur.

- [ ] **AD-G · Antrenman planını gerçekleşen etkinlikle karşılaştır** · Önkoşul **AD-A** —
  Bir antrenman şablonunda hareket, set, tekrar veya süre belirleyip gerçekleşen değerleri değiştirebilirim. Seansı günlük hareket kaydıyla eşleştirince süre bir kez sayılır. Tek seferlik düzeltme şablonu değiştirmez.

<a id="ae"></a>

### AE — Okul, öğrenme, iş ve seyahat

Bu senaryoların şablonlarını ilgili proje, liste, not ve takvim akışlarından doğrudan aç.

- [ ] **AE-A · Ders ve vardiya takvimlerini döngülerden üret, istisnaları uygula** (AE1, AE5) —
  Dönem tarihleri ve dönüşümlü haftalarla dersleri üretebilirim. Tatil günlerini çıkarınca kalan haftaların düzeni korunur. Çalışma ve izin günü döngüsünü başlangıç tarihinden çoğaltabilirim. Bir vardiyayı değiştirmek diğer haftaları etkilemez.

- [ ] **AE-B · Okuma ve izleme ilerlemesini kaydet, not kartlarıyla aralıklı tekrar yap** (AE4, AE3) —
  Kitap, dizi veya kurs için sayfa ya da bölüm ilerlemesini kaydedebilirim. Sonraki oturumda kaldığım yer açılır. Notlardan soru ve yanıt kartları oluşturabilirim. Verdiğim değerlendirmeye göre sonraki tekrar tarihini görür ve değiştirebilirim.

- [ ] **AE-C · Başvuru aşamalarını ve takip uyarılarını projeden yönet** (AE7) —
  Başvuru aşaması, görüşme ve geri dönüş tarihlerini proje içinde görebilirim. Sonuçlanan başvurunun takip uyarıları durur.

- [ ] **AE-D · Çevrimdışı seyahat dosyası ve yolculuğa özel bavul listesi hazırla** (AE8, AE9) —
  Rezervasyonları, yerel saatleri, belgeleri ve yapılacakları günlere göre çevrimdışı görebilirim. Bir günün planını özel ekler olmadan paylaşabilirim. Seyahat süresine ve seçtiğim etkinliklere göre şablonları birleştirebilirim. Aynı malzeme iki listede geçiyorsa miktarı onaylayabilirim.

- [ ] **AE-E · Sınav, etkinlik veya taşınma tarihinden geriye doğru plan oluştur** (AE2, AE10) —
  Konuları kalan çalışma günlerine dağıtabilirim. Kaçırılan konuyu yeniden planlayınca sınav tarihi sabit kalır. Mevcut proje şablonuyla hedef günden geriye doğru görevleri ve alışverişi önizleyebilirim. Tarih kayınca sabitlediğim işler yerinde kalır. Ortak işlerde sorumlular aile panosundan seçilir.

- [ ] **AE-F · Ders bazında notları ve teslimleri birlikte izle** —
  Ders kartından sınav ve ödevleri mevcut takvim kayıtlarına bağlayabilir, puan ve ağırlık girebilirim. Sonucu açıklanmayan ödev sıfır sayılmaz. Ağırlıklar eksikse ortalamanın hangi sonuçlara dayandığını görürüm.

- [ ] **AE-G · Mesai ve izin geçmişini tut** · İlgili paket **AE-A** —
  Vardiya veya iş etkinliği üzerinde gerçekleşen giriş, çıkış ve mola sürelerini kaydedebilirim. Gece yarısını geçen vardiya iki kez sayılmaz. Seçtiğim dönemde planlanan saatler, çalıştığım süre ve izin günleri ayrı görünür.

<a id="af"></a>

### AF — Kişiselleştirme ve erişilebilirlik

Erişilebilirlik ve sıralama tercihlerini ilgili ekranda sunalım.

- [ ] **AF-A · Bugün bölümlerini yeniden sırala** (AF1) —
  Bugün bölümlerini sıralayabilir ve varsayılan sıraya dönebilirim. Her bölüm seçilen sırada erişilebilir kalır.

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
  “Bu proje bitince değerlendirme görevi aç” kuralını örnek kayıtla deneyebilirim. Birbirini sürekli tetikleyecek kurallar için kaydetmeden önce uyarı alırım. Döngüyü kaldırmadan kuralları etkinleştiremem. Aynı olay tekrar işlendiğinde ikinci görev oluşmaz. Hangi kaydın neden değiştiğini görebilir, kuralı durdurabilir ve sonraki elle düzenlemeleri koruyarak işlemi geri alabilirim.

- [ ] **AG-B · CSV sütunlarını eşle ve hatalı satırları yeniden içe aktar** (AG5) —
  CSV sütunlarını başlık, tarih ve alanla eşleyip örnek satırları görebilirim. Hatalı satırları düzeltip yalnız onları tekrar aktarabilirim.

- [ ] **AG-C · Yedekten seçilen kayıtları ekleriyle kurtar** (AG6) —
  Doğrulanan yedekten tek proje veya kaydı ilişkili ekleriyle seçebilirim. Kimlik çakışmasında ayrı kopya oluşturabilir veya mevcut kaydı koruyabilirim.

- [ ] **AG-D · Cihaz değişiminde geri yükleme sonrası eksikleri göster** (AG7) —
  Yeni cihazda geri yükleme sonrası eksik izinleri, yeniden bağlanacak klasörleri ve kurulabilen alarmları görebilirim. Eksik erişim yerel kullanımı engellemez.

- [ ] **AG-E · Tek alanı özel bağlantıları koruyarak dışa aktar** (AG8) —
  Seçtiğim alanı görevler, notlar ve isteğe bağlı eklerle dışa aktarabilirim. Bağlantılı başka alanlardaki özel kayıtlar açık onay olmadan eklenmez.

- [ ] **AG-F · İzinleri ve dış veri bağlantılarını tek yerden yönet** —
  Ayarlar’da takvim, rehber, Health Connect, konum ve eşitleme için hangi özelliğin hangi erişimi kullandığını ve varsa son başarılı işlemi görürüm. Bağlantıyı kapatınca yeni erişim ve ilgili arka plan işi durur. Yerel kayıtlar korunur, yeniden bağlama aynı ekrandan başlar.
