# LifeOS — Yaşam asistanı yol haritası

LifeOS’un amacı, aklıma geleni kaydetmekten günün planını değiştirmeye kadar bana eşlik etmek. Örneğin toplantım uzadığında hangi sözümün aksayacağını görebilmeli, boş saatlerimi sorabilmeli ve yalnızca seçtiğim işleri taşıyabilmeliyim. Haftalık değerlendirmede aynı kayıtlar üzerinden hedeflerime ne kadar zaman ayırdığımı görebilmeliyim.

## Bir sohbet, bir paket

> `docs/YASAM_ISLETIM_SISTEMI_PLAN.md` dosyasındaki sıradaki açık paketi uygula.

[Çalışma kurallarını](../AGENTS.md) uygula. Plandan bu bölümü, seçim için gereken öncelik satırlarını, ilgili bölüm girişini ve tek kutuyu oku.

- Kod verildiyse o kutuyu bul. Aksi halde tablo sırasıyla, yukarıdan aşağıya ve soldan sağa ilerle. Her bölümde dosya sırasıyla önkoşulları karşılanan ilk açık kutuyu seç. **P3** işaretli kutulara P2 kutuları bitince geç. Parantezdeki eski kimlikler kapsamı gösterir.
- **Önkoşul** gerekli davranışı, **ilgili paket** ortak akışı gösterir. Tamamlanmış bağımlılığı koddan ve [ilgili özellik belgesinden](../README.md#özellikler) doğrula.
- Kutunun tüm kabul koşullarını ve hatadan dönüşü doğrula. Tamamlanınca sonucu ilgili özellik belgesine yaz, README’yi güncelle, kutuyu ve atıflarını kaldır, tablodaki ilk açık kodları yenile. Diğer kodları koru. Kısmen biten işi kalan kapsamıyla aynı kodda açık bırak.
- Paketi tamamlamak için emülatör veya cihaz doğrulaması gerekmez. Kabul koşulları uygulandıysa, ilgili JVM testleri geçiyorsa ve kod derleniyorsa paket tamamlanmıştır. Kutuyu kaldır, cihazda denenmeyenleri plana yazmadan sonuç özetinde belirt.

### Ortak ürün kuralları

- Bugün, Plan, Alanlar ve Daha fazla sekmelerini koru. Arama, hızlı ekleme ve şablon kitaplığını kullan. Haftalık değerlendirmeyi haftalık özetten, toplantı notunu etkinlikten aç. Karşılamada örnek kayıtlarla ilerle. Aynı iş için ikinci kayıt veya ayrı asistan gelen kutusu oluşturma.
- Önerinin dayandığı kaydı ve gerekçeyi göster. Toplu değişiklikte önce etkilenecek kayıtları göster, onay anında yeniden kontrol et. Vazgeçince hiçbir şeyi değiştirme. Geri alırken sonraki elle düzenlemeleri koru.
- Temel akışlar çevrimdışı çalışsın. Günlük, sağlık ve özel kayıtları kendiliğinden ortak listelere, dış özetlere veya öneri metinlerine taşıma.
- [Veri, yedek ve eşitleme rehberini](data-backup-sync.md) izle. Cihaza özgü tercihleri belirt. Bildirim izni yoksa ilgili iş uygulamada bulunabilsin.
- İnternetten veri alan araçlar varsayılan olarak kapalı gelsin. Açmadan önce hangi bilginin nereye gönderileceğini göster ve yalnız gerekli olanı gönder. Sonucun yanında kaynağı ve son güncelleme zamanını yaz. Bağlantı yoksa son sonucu tarihiyle göster. Kaynağın kullanım koşullarını pakete başlarken resmi sayfasından kontrol et.
- LifeOS yalnızca Türkiye’de kullanılacak. Arayüz, bildirim ve yardım metinlerini Türkçe yaz. Tarih, saat ve sayılarda Türkiye biçimlerini kullan. Dil veya bölge seçimi ekleme.
- Push sunucusu, rozet marketi ve yedek parolasını atlama da kapsam dışıdır.

## Öncelikler

| Öncelik | Kullanıcı ihtiyacı | Bölüm ve ilk açık paket |
| --- | --- | --- |
| P2 | Evi, alışverişi ve bütçeyi birlikte yöneteyim | [Envanter · AA-E](#aa), [mutfak · AB-A](#ab), [bütçe · AC-A](#ac) |
| P2 | Sağlığımı, öğrenmemi, işimi ve seyahatlerimi takip edeyim | [Kişisel takip · AD-A](#ad), [okul, iş ve seyahat · AE-A](#ae) |
| P2 | Sık yaptığım işlemleri hızlandırayım | Kalan [kişiselleştirme · AF-C](#af) ve [otomasyon · AG-A](#ag) paketleri |
| P2 | Yazdığımı veya söylediğimi anlasın, günümü etkileyen bilgiyi göstersin | [Türkçe asistan · AJ-A](#aj), [günlük araçlar · AK-A](#ak) |
| P3 | Ev, para, sağlık ve iş kayıtlarımı ayrıntılandırayım | [AA-G](#aa), [AB-F](#ab), [AC-I](#ac), [AD-K](#ad), [AE-H](#ae), [AF-H](#af), [AG-H](#ag), [AJ-F](#aj), [AK-F](#ak) |
| P3 | Anılarımı ve yakınlarımı takip edeyim, LifeOS’u saatimde de kullanayım | [Anılar ve yakınlar · AL-A](#al), [saat ve ortak ekran · AM-A](#am) |

<a id="aa"></a>

### AA — Ev, envanter ve bakım

Bir eşyanın nerede olduğunu, ne zaman bakım istediğini ve belgesini aynı karttan bulabileyim.

- [ ] **AA-E · Ev ve araç giderlerini bakım geçmişine bağla** —
  Bakım kartından mevcut gideri seçebilir veya Finans’a bir kez işleyebilirim. Aracın yakıt ve bakım giderlerini dönem ve para birimine göre ayrı görebilirim. Bağı kaldırmak gideri silmez.

- [ ] **AA-F · Ev için çevrimdışı hazırlık listesi oluştur** —
  Ev kartından buluşma yeri, ulaşılacak kişiler, çanta içeriği ve kontrol tarihlerini seçerek çevrimdışı açabilirim. Yazdırılacak kopyada yalnız işaretlediğim bilgiler bulunur. Aynı kontrol tarihini güncellediğimde eski uyarı kapanır.

- [ ] **AA-G · Temizlik işlerini odalara ve son yapıldıkları güne göre sırala** · P3 —
  Oda için temizlik işleri ve kaç günde bir yapılacaklarını belirleyebilirim. En çok geciken iş üstte görünür. Yarım saatim olduğunu seçince bu süreye sığan işler önerilir. İşi erken yapınca sonraki tarih o günden hesaplanır.

- [ ] **AA-H · Elektrik, su ve doğalgaz sayaçlarının tüketimini karşılaştır** · P3 —
  Sayaç değerini tarihiyle girip iki okuma arasındaki günlük ortalamayı görebilirim. Önceki değerden küçük giriş için uyarı alır, sayaç değiştiyse yeni başlangıç yapabilirim. Eksik ay sıfır tüketim olarak çizilmez.

- [ ] **AA-I · Sipariş, kargo ve iadeleri teslimata kadar izle** · P3 —
  Mağaza, takip numarası ve beklenen tarihi elle veya başka uygulamadan paylaştığım metinden kaydedebilirim. Geciken teslimat Bugün’de görünür. Teslim aldığımda siparişi onayımla varlığa dönüştürüp iade tarihini kurabilirim. Aynı takip numarasını ikinci kez eklerken önceki kayıt gösterilir.

- [ ] **AA-J · Gardırobu düzenle ve kombin planla** · P3 —
  Kıyafetleri fotoğraf, mevsim ve türle varlık olarak saklayabilirim. Parçalardan kombin oluşturup bir güne yerleştirebilirim. Son giyilme tarihi güncellenir, uzun süredir giyilmeyenler süzülebilir. Arşivlenen parça geçmiş kombinlerde adıyla kalır.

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

- [ ] **AB-E · Ürünü barkodundan tanıyıp kilere ekle** · Önkoşul **AB-A** —
  Barkodu ilk okuttuğumda ürün adını ve birimini girerim, sonraki okutmada bu bilgiler hazır gelir. Eşleştirme cihazda saklanır ve internet gerektirmez. Kamera kullanılamıyorsa barkodu elle yazabilirim. Yanlış eşleştirmeyi düzeltmek stok geçmişini silmez.

- [ ] **AB-F · Ürünlerin mağazalara göre fiyat geçmişini tut** · P3 · İlgili paket **AC-C** —
  Alışveriş satırına mağaza ve fiyat ekleyip kilogram, litre veya adet başına fiyatları karşılaştırabilirim. Son fiyat tarihiyle görünür. Farklı para birimleri ve çevrilemeyen birimler karşılaştırılmaz.

- [ ] **AB-G · Tarifi adım adım pişirme görünümünde izle** · P3 · Önkoşul **AB-C**, **AK-C** —
  Tarif açıkken ekran kapanmaz ve adımlar büyük yazıyla görünür. Bir adımın süresinden adlandırılmış zamanlayıcı başlatabilirim. Uygulamadan çıkıp döndüğümde aynı adım açılır, zamanlayıcılar çalışmaya devam eder.

- [ ] **AB-H · Paylaşılan metni tarife dönüştür** · P3 · Önkoşul **AB-C** —
  Başka uygulamadan paylaştığım tarifin malzemeleri ve adımları kaydetmeden önce ayrı ayrı görünür. Tanınmayan satırlar silinmez, malzeme veya adım olarak işaretleyebilirim. Kaynak bağlantısı tarifte kalır.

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

- [ ] **AC-I · Harcama eğilimlerini aylara göre karşılaştır** · P3 · Önkoşul **AC-B** —
  Alan veya mağaza için son on iki ayı para birimine göre ayrı görebilirim. Bir ay son üç ayın ortalamasını belirgin biçimde aştığında farkı oluşturan giderler listelenir. Yeterli geçmiş yoksa karşılaştırma yapılmaz ve nedeni yazılır.

- [ ] **AC-J · Döviz tutarlarının yaklaşık TL karşılığını göster** · P3 · Önkoşul **AC-B** —
  İstersem TCMB kurunu alabilir veya kuru elle girebilirim. Yaklaşık toplam, kur tarihiyle ayrı bir satırda görünür. Asıl tutarlar ve para birimine göre toplamlar değişmez. Kur alınamazsa son kur tarihiyle kullanılır.

- [ ] **AC-K · Nakit, altın, döviz ve borçlardan oluşan birikim durumunu izle** · P3 · İlgili paket **AC-G**, **AC-J** —
  Hesap veya birikim için tarihli bakiye girip değişimini görebilirim. Bakiye güncellemesi gelir veya gider sayılmaz. Birimi çevrilemeyen varlıklar toplamın dışında, ayrı listelenir. Yatırım önerisi sunulmaz.

- [ ] **AC-L · Vergi, sigorta, muayene ve kira ödemelerini şablonla planla** · P3 · Önkoşul **AC-A** —
  Araç, konut veya iş yeri için ilgili yıllık ödemeleri seçip tarih ve taksitleri onaylayabilirim. Önerilen dönemler resmi tarih yerine geçmez, her yıl kontrol etmem istenir. Aracı veya evi arşivleyince gelecekteki uyarılar durur, ödenenler kalır.

- [ ] **AC-M · Satın alma isteklerini bekletip karar ver** · P3 —
  Almak istediğim ürünü fiyatı, gerekçesi ve bekleme süresiyle kaydedebilirim. Süre dolunca almayı, beklemeyi veya vazgeçmeyi seçerim. Aldığımda onayımla bir gider oluşur, vazgeçilen tutar gider toplamlarına girmez.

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

- [ ] **AD-H · İlaç stoğunu izle ve bitmeden hatırlat** —
  İlaç kartına kalan miktarı ve doz başına kullanımı girebilirim. Alındı işareti miktarı bir kez düşürür, işareti geri almak aynı miktarı ekler. Tahmini bitiş tarihinden seçtiğim gün kadar önce tek uyarı gelir. Stok bilgisi eksik olsa da doz hatırlatmaları çalışır.

- [ ] **AD-I · Kilo, tansiyon ve diğer ölçümleri kaydet** · İlgili paket **AD-B** —
  Ölçüm türünü, birimini, zamanını ve notunu girip değişimi grafikte görebilirim. Tansiyonun iki değeri aynı kayıtta kalır. Birimi değiştirince eski ölçümler doğru çevrilir. Grafik teşhis veya normal aralık yorumu içermez.

- [ ] **AD-J · Acil durumda gösterilecek sağlık kartını hazırla** · İlgili paket **AA-F** —
  Kan grubu, alerji, kullanılan ilaç ve aranacak kişileri tek kartta toplayabilirim. Kart varsayılan olarak kilitlidir. Yazdırılacak kopyada yalnız işaretlediğim satırlar bulunur. İlaç listem değiştiğinde kartın eski bilgi içerdiği gösterilir.

- [ ] **AD-K · Aşı, tahlil ve kontrol geçmişini kişiye göre tut** · P3 · İlgili paket **AD-C** —
  Kendim veya İnsanlar’daki bir yakınım için işlemi, tarihi, sonucu ve belgeyi kaydedebilirim. Sonraki kontrol tarihinden hatırlatma kurabilirim. Kişiler arasında geçince başka birinin kaydı görünmez. Kayıtlar paylaşılan listelere eklenmez.

- [ ] **AD-L · Azaltmak veya bırakmak istediğim alışkanlığı izle** · P3 —
  Sigara, şeker veya sosyal medya gibi bir alışkanlık için günlük üst sınır ya da bırakma tarihi belirleyebilirim. Sınırı aştığım gün yargılamayan bir dille gösterilir ve geçmişim sıfırlanmaz. Kayıt girilmeyen gün başarı sayılmaz.

- [ ] **AD-M · Belirti ve öğün günlüğü tut** · P3 · İlgili paket **AD-C** —
  Belirtinin zamanını, şiddetini ve olası not ettiğim etkenleri kaydedebilirim. Seçtiğim aralıkta belirti ve öğünler zaman sırasıyla görünür. Uygulama neden sonuç ilişkisi kurmaz. Randevu özetine yalnız seçtiğim kayıtlar eklenir.

- [ ] **AD-N · Nefes ve kısa dinlenme egzersizlerini çevrimdışı uygula** · P3 · İlgili paket **AD-E** —
  Süre ve ritim seçip ekran, titreşim veya sesle yönlendirme alabilirim. Hareketi azaltma tercihi açıksa animasyon yerine metin görünür. Yarıda bıraktığım oturum tamamlanmış sayılmaz.

- [ ] **AD-O · Ekran süresini odak hedefiyle karşılaştır** · P3 —
  Kullanım erişimini istersem açıp seçtiğim uygulamaların günlük süresini görebilirim. Uygulama adları yedeğe ve paylaşım özetlerine girmez. Erişimi kapatınca okuma durur, odak geçmişim korunur.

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

- [ ] **AE-H · Bağlantıları sonra okumak üzere sakla** · P3 · İlgili paket **AE-B** —
  Paylaştığım bağlantıyı etiket ve tahmini okuma süresiyle okuma listesine ekleyebilirim. Aynı adresi yeniden paylaşınca mevcut kayıt açılır. Okurken aldığım not kaynağa bağlı kalır. Sayfa silinse de başlık ve notlarım korunur.

- [ ] **AE-I · Seyahat bütçesini ve günlüğünü yolculuğa bağla** · P3 · Önkoşul **AC-B**, **AE-D** —
  Yolculuk sırasında girdiğim giderleri para birimine ve güne göre görebilirim. Günlük yazısı ve fotoğraf aynı günün planında açılır. Gideri yolculuktan çıkarmak aylık toplamı değiştirmez.

- [ ] **AE-J · Gitmek istediğim yerleri biriktir** · P3 —
  Restoran, müze veya şehir için not, etiket ve bağlantı saklayabilirim. Kayıtlı yer olarak ekleyip harita uygulamasında açabilir veya bir güne planlayabilirim. Gittiğimde kısa değerlendirme yazarım, yer listede ziyaret edildi olarak kalır.

- [ ] **AE-K · Serbest çalışma süresini müşteri ve projeye göre ücretlendir** · P3 · İlgili paket **AC-F** —
  Odak kayıtlarından ücretlendirilecek olanları seçip saat ücretiyle dönem dökümü çıkarabilirim. Döküme giren süre ikinci kez seçilirken uyarı alırım. Ücret değişince önceki dökümler aynı kalır. Döküm resmi fatura yerine geçmez.

- [ ] **AE-L · Başarıları, eğitimleri ve sertifikaları özgeçmiş için topla** · P3 · İlgili paket **AE-C** —
  Tamamlanan projeden veya elle kısa bir başarı kaydı oluşturup belge ekleyebilirim. Dönem ve etikete göre seçtiklerimi Markdown olarak dışa aktarabilirim. Süresi dolacak sertifika için mevcut yenileme uyarısı kullanılır.

<a id="af"></a>

### AF — Kişiselleştirme ve erişilebilirlik

Erişilebilirlik ve sıralama tercihlerini ilgili ekranda sunalım.

- [ ] **AF-C · Klavye kısayolları ekle ve pencere daralınca ekran durumunu koru** —
  Klavyeyle arama, yeni iş ve kaydetme işlemlerine ulaşabilirim. Pencere daralınca seçili kayıt, taslak ve kaydırma konumu korunur.

- [ ] **AF-D · Liste bileşenini ve hızlı kayıt kutucuğunu yapılandır** —
  Ana ekran bileşenine istediğim listeyi veya kayıtlı görünümü sabitleyebilirim. İki bileşenin ayarı birbirini etkilemez. Android hızlı ayarlarından kısa kayıt açabilirim. Kilitliyken var olan içerik görünmez, vazgeçince boş kayıt kalmaz.

- [ ] **AF-E · Arama, tekrar ve yedekleme için çevrimdışı örnekler sun** —
  İlgili ekranda örnekle arama, tekrar veya yedekleme yardımına ulaşabilirim. Örneği denemeden çıkınca gerçek veri değişmez.

- [ ] **AF-F · Süren odak oturumunu canlı bildirimde göster** —
  Başlattığım odak veya molanın kalan süresini durum çubuğunda ve kilit ekranında görebilirim. Duraklat, sürdür ve bitir işlemleri uygulamadaki oturumla aynı sonucu verir. Bildirimi kapatırsam o oturum için yeniden çıkmaz. Canlı bildirim izni yoksa normal bildirim kullanılır. Özel görevin adı görünmez.

- [ ] **AF-G · Kullanmadığım araçları Bugün ve Daha fazla’dan gizle** —
  Öğrenci, ev veya iş gibi bir başlangıç düzeni seçip araçları tek tek açıp kapatabilirim. Gizlenen aracın verisi ve hatırlatmaları korunur, aramadan yine açılır. Güncellemeyle gelen yeni araç mevcut düzenimi bozmaz. Varsayılan düzene tek adımda dönebilirim.

- [ ] **AF-H · Alışkanlık, alışveriş ve geri sayım bileşenleri ekle** · P3 · Önkoşul **AF-D**, **AK-B** —
  Her bileşen için gösterilecek kaydı ayrı seçebilirim. Alışveriş satırını ana ekrandan işaretleyince uygulamadaki liste güncellenir. Kaynak kayıt silinirse bileşen boş kalmaz, yeni seçim ister. Özel içerik görünmez.

<a id="ag"></a>

### AG — Otomasyon ve veri taşınabilirliği

Tekrarlanan işleri kurallarla azaltalım. Her öneri açıklanabilir ve geri alınabilir olsun.

- [ ] **AG-A · Kuralı dene, tetikleme döngülerini önle ve işlem günlüğünden geri al** —
  “Bu proje bitince değerlendirme görevi aç” kuralını örnek kayıtla deneyebilirim. Birbirini sürekli tetikleyecek kurallar için kaydetmeden önce uyarı alırım. Döngüyü kaldırmadan kuralları etkinleştiremem. Aynı olay tekrar işlendiğinde ikinci görev oluşmaz. Hangi kaydın neden değiştiğini görebilir, kuralı durdurabilir ve sonraki elle düzenlemeleri koruyarak işlemi geri alabilirim.

- [ ] **AG-B · CSV sütunlarını eşle ve hatalı satırları yeniden içe aktar** —
  CSV sütunlarını başlık, tarih ve alanla eşleyip örnek satırları görebilirim. Hatalı satırları düzeltip yalnız onları tekrar aktarabilirim.

- [ ] **AG-E · Tek alanı özel bağlantıları koruyarak dışa aktar** —
  Seçtiğim alanı görevler, notlar ve isteğe bağlı eklerle dışa aktarabilirim. Bağlantılı başka alanlardaki özel kayıtlar açık onay olmadan eklenmez.

- [ ] **AG-F · İzinleri ve dış veri bağlantılarını tek yerden yönet** —
  Ayarlar’da takvim, rehber, Health Connect, konum ve eşitleme için hangi özelliğin hangi erişimi kullandığını ve varsa son başarılı işlemi görürüm. Bağlantıyı kapatınca yeni erişim ve ilgili arka plan işi durur. Yerel kayıtlar korunur, yeniden bağlama aynı ekrandan başlar.

- [ ] **AG-G · Kuralları zaman, yer ve eşik değerleriyle tetikle** · Önkoşul **AG-A** —
  “Bütçenin yüzde 80’i dolunca” veya “işten çıkınca” gibi bir koşulu hazır örneklerden seçip düzenleyebilirim. Eşik bir dönemde bir kez tetiklenir. Gerekli izin veya araç kapalıysa kural beklemeye geçer ve nedeni görünür.

- [ ] **AG-H · Seçilen dönem için PDF yaşam raporu hazırla** · P3 —
  Görev, hedef, alışkanlık ve gider bölümlerinden istediklerimi önizleyip PDF’ye aktarabilirim. Sağlık, günlük ve özel kayıtlar ayrı onay olmadan eklenmez. Yazma hatasında seçimlerim korunur.

- [ ] **AG-I · Yeni kayıt türlerini App Functions’a aç** · P3 · Önkoşul **AB-A**, **AC-B** —
  Desteklenen asistan uygulamasından alışveriş satırı veya gider ekleyebilirim. Eksik ya da belirsiz tutarda kayıt oluşmaz ve hangi bilginin gerektiği döner. Uygulama kilidi açıkken özel kayıtlar sonuçlara girmez. Aynı istek yinelenince ikinci kayıt oluşmaz.

<a id="aj"></a>

### AJ — Türkçe asistan

Yazdığımı veya söylediğimi mevcut arama ve hızlı ekleme alanından anlayalım. Kaydetmeden önce sonucu göster, belirsiz ifadeyi tahminle tamamlama.

- [ ] **AJ-A · Tek cümleden gider, alışveriş ve alışkanlık kaydı oluştur** · İlgili paket **AB-A**, **AC-B** —
  “Markete 450 lira verdim”, “listeye iki kilo elma ekle” veya “10 sayfa okudum” yazınca kayıt türünü ve alanlarını önizlerim. Birden fazla liste veya alışkanlık uyuyorsa seçmem istenir. Türü değiştirince yazdığım cümle kaybolmaz.

- [ ] **AJ-B · Kayıtlarımla ilgili soruları aramadan yanıtla** · Önkoşul **AC-B** —
  “Geçen ay markete ne kadar harcadım?”, “Matkap nerede?” ve “Annemle en son ne zaman görüştüm?” sorularının yanıtını dayandığı kayıtlarla görebilirim. Kayıt yoksa bu açıkça yazılır. Özel kayıtlar uygulama kilidi açılmadan yanıtta kullanılmaz.

- [ ] **AJ-C · Önceki soruya ve komuta kaldığı yerden devam et** · Önkoşul **AJ-B** —
  “Yarın ne var?” sorusundan sonra “ya cuma?” diyebilirim. “Bunu akşama al” komutunda seçilecek kayıt gösterilir. Eksik bilgi tek soruyla istenir. Aramayı temizleyince önceki bağlam kullanılmaz ve sohbet geçmişi saklanmaz.

- [ ] **AJ-D · Tahmini süreleri geçmiş kayıtlardan iyileştir** —
  Yeni işin formunda benzer tamamlanmış işlerin gerçekleşen odak süresinden bir öneri görürüm. Önerinin dayandığı işleri açabilirim. En az üç uygun kayıt yoksa öneri çıkmaz. Kabul etmedikçe tahmin değişmez.

- [ ] **AJ-E · Elle tekrarladığım kayıtlardan seri öner** —
  Aynı işi düzenli aralıklarla eklediğimde tarihleriyle birlikte tekrar önerisi görürüm. Kabul edince yeni seri sonraki tarihten başlar, eski kayıtlar değişmez. Reddettiğim öneri aynı iş için yeniden çıkmaz.

- [ ] **AJ-F · Bugün özetini sesli dinle** · P3 —
  Etkinlik, öncelikli iş ve seçtiğim diğer bölümleri Türkçe dinleyebilirim. Duraklatabilir, sonraki bölüme geçebilirim. Özel kayıtların adı okunmaz. Cihazda Türkçe ses yoksa aynı özet metin olarak açılır.

- [ ] **AJ-G · Sesli notu cihazda yazıya dök** · P3 —
  Desteklenen cihazda kayıtlı sesin metnini düzeltip nota ekleyebilirim. Ses kaydı cihaz dışına gönderilmez ve asıl dosya korunur. Türkçe model yoksa indirme boyutu ve seçeneği gösterilir. Başarısız olursa elle yazmaya devam edebilirim.

- [ ] **AJ-H · Uzun notu cihaz içi modelle özetle ve işlerini çıkar** · P3 —
  Önce seçilecek modelin Türkçe desteğini resmi belgeden doğrula, destek yoksa paketi açık bırak. Araç varsayılan olarak kapalıdır ve notu cihaz dışına göndermez. Özeti kaynak metnin yanında inceler, önerilen işleri tek tek seçerim. Desteklenmeyen cihazda düğme görünmez, satırlardan iş oluşturma çalışmaya devam eder.

<a id="ak"></a>

### AK — Günlük araçlar, hava ve yol

Günün planını etkileyen bilgileri ve sık açılan küçük araçları Bugün ve Plan içinde kullanalım.

- [ ] **AK-A · Seçtiğim yerin hava durumunu Bugün ve Plan’da göster** —
  Kayıtlı bir yer için sıcaklık, yağış ve rüzgâr tahminini açabilirim. Servise yalnız o yerin yuvarlanmış koordinatı gönderilir, anlık konum gerekmez. İlk aday Open-Meteo’dur. Ücretsiz erişim ticari olmayan kullanımla sınırlıdır ve kaynak gösterilmelidir. Aracı kapatınca istekler durur.

- [ ] **AK-B · Önemli tarihlere geri sayım ve geçen gün sayacı ekle** —
  Sınava kaç gün kaldığını veya bir başlangıcın üzerinden kaç gün geçtiğini görebilirim. Mevcut etkinlik ve özel gün bağlanabilir, tarihi değişince sayaç da değişir. Artık yıl ve saat dilimi değişimi gün sayısını bozmaz.

- [ ] **AK-C · Adlandırılmış zamanlayıcıları ve kronometreyi birlikte kullan** · İlgili paket **AF-F** —
  Birden çok zamanlayıcı kurup adlarıyla izleyebilirim. Uygulama kapansa veya telefon yeniden başlasa da bitiş zamanı korunur. Bildirim izni yoksa biten zamanlayıcı uygulamada görünür. İstersem kronometre süresini bir göreve işlerim.

- [ ] **AK-D · Resmî ve dinî tatilleri planlamada kullan** —
  Türkiye tatillerini ve yarım günleri Plan’da görebilirim. Tekrarlanan iş için tatilde atla, önceki veya sonraki iş gününe al seçeneklerini önizlerim. Liste uygulamayla gelir. Tarihleri doğrulanmamış yıl için tahmin üretilmez ve bu durum gösterilir.

- [ ] **AK-E · Etkinlik için evden çıkış saatini hesapla** —
  İki kayıtlı yer arasındaki süreyi ulaşım türüne göre elle saklayabilirim. Hazırlık ve yol payından çıkış saati hesaplanıp tek hatırlatma kurulur. Etkinlik taşınınca çıkış saati güncellenir. Süre bilinmiyorsa tahmin üretilmez, girmem istenir.

- [ ] **AK-F · Havaya göre hazırlık önerisi al** · P3 · Önkoşul **AK-A** —
  Dışarıdaki etkinliğimde yağış bekleniyorsa şemsiye, sıcaklık düşecekse kalın giysi önerisini tahmin saatiyle görürüm. Bahçe sulama ve çamaşır gibi işler için kendi koşulumu yazabilirim. Tahmin eskiyse öneri çıkmaz.

- [ ] **AK-G · Park yerini fotoğraf ve süreyle kaydet** · P3 —
  Tek dokunuşla konumu, kat bilgisini ve fotoğrafı saklayıp ücretli park süresi için uyarı kurabilirim. Konum izni yoksa not ve fotoğraf yeterlidir. Arabayı aldığımda uyarı kapanır ve konum silinir.

- [ ] **AK-H · Üyelik kartlarını ve biletleri barkodlarıyla sakla** · P3 —
  Kartın barkodunu okutup kasada yüksek parlaklıkla gösterebilirim. Bilet ilgili etkinlikten açılır ve çevrimdışı çalışır. Okunamayan barkodun numarasını elle girebilirim. Banka ve kredi kartı kaydedilmez.

- [ ] **AK-I · İsteğe bağlı namaz ve oruç vakitlerini planla** · P3 —
  Araç varsayılan olarak kapalıdır. Seçtiğim yer ve hesaplama yöntemiyle günün vakitlerini çevrimdışı görebilir, birkaç dakikalık düzeltme girebilirim. İstediğim vakitler Plan’da dolu aralık olur. Yer veya saat dilimi değişince eski uyarılar kaldırılır.

<a id="al"></a>

### AL — Anılar, yakınlar ve uzun dönem

Günlük, hedef ve kişi kayıtlarını daha uzun bir dönem içinde görelim. Bu bölümdeki paketlerin tümü **P3** önceliğindedir.

- [ ] **AL-A · Günlük kaydına fotoğraf ve yer ekle** · P3 —
  O güne birden çok görsel ve kayıtlı yer bağlayabilirim. Fotoğraftaki konum bilgisi onayım olmadan kullanılmaz. Ekler yedekle taşınır, görsel okunamazsa günlük metni açılır.

- [ ] **AL-B · Geçmiş yıllarda bugün yazdıklarımı göster** · P3 —
  Bugün’den önceki yılların günlük kayıtlarını ve fotoğraflarını açabilirim. Hatırlamak istemediğim günü, kişiyi veya dönemi gizleyebilirim. Kart bildirim göndermez, uygulama kilitliyken içeriği görünmez.

- [ ] **AL-C · Önemli olayları yaşam çizelgesinde topla** · P3 —
  Mezuniyet, taşınma veya yeni iş gibi olayları tam tarih, ay ya da yalnız yılla kaydedebilirim. Kişi, proje, not ve fotoğraf bağlanabilir. Bağlı kaydı silmek olayı silmez.

- [ ] **AL-D · Ay ve yıl değerlendirmesi yap** · P3 —
  Haftalık değerlendirmeden aylık veya yıllık döneme geçip hedef, alışkanlık ve zaman özetini görebilirim. Yanıtlarımı kaydedip önceki dönemle yan yana okuyabilirim. Eksik dönem başarısızlık olarak gösterilmez.

- [ ] **AL-E · Yaşam alanlarındaki memnuniyetimi izle** · P3 —
  Alanlarıma dönem dönem 1–10 arası puan ve kısa not verebilirim. Puanlar kaydedilen süreden ayrı gösterilir. Düşük puanlı alan için hedef veya görev açmayı ben seçerim.

- [ ] **AL-F · Hayaller listesini hedeflere bağla** · P3 —
  “Bir gün” durumundaki kayıtları fotoğraf ve tahmini bütçeyle hayal listesi olarak görebilirim. Birini hedefe veya projeye dönüştürünce kaynak bağı kalır ve ikinci kopya oluşmaz.

- [ ] **AL-G · Buluşmadan önce kişi özetini aç** · P3 —
  Etkinliğe bağlı kişinin son görüşme notunu, açık sözlerimi, ödünç eşyaları ve tercihlerini tek ekranda görebilirim. Kişi kartına beden, sevdiği yemek veya alerji gibi bilgiler ekleyebilirim. Özet paylaşılmaz, bildirimde yalnız kişi adı yer alır.

- [ ] **AL-H · Bakımını üstlendiğim kişinin planını ayrı izle** · P3 · İlgili paket **AD-K** —
  Çocuğum veya yakınım için okul, randevu, ilaç ve görevleri kişi kartında birlikte görebilirim. Onun ilaç kaydı benim alışkanlıklarıma ve sağlık özetime eklenmez. Bir işi aile listesine ancak ben seçince aktarırım.

- [ ] **AL-I · Davet ve kutlamaları konuk listesiyle düzenle** · P3 · İlgili paket **AB-C**, **AE-E** —
  Konukların yanıtını, kişi sayısını ve beslenme notunu etkinlikte tutabilirim. Bütçe, alışveriş ve yapılacaklar aynı etkinlikten açılır. Konuk sayısı değişince menü miktarları onayımla güncellenir. Uygulama davet göndermez.

- [ ] **AL-J · Güvendiğim kişi için önemli bilgiler dosyası hazırla** · P3 · İlgili paket **AA-F** —
  Belgelerin yerini, sigortaları, abonelikleri ve aranacak kişileri seçip şifreli dosyaya aktarabilirim. Parola ve kart numarası alanı bulunmaz. Dosya kendiliğinden gönderilmez. Seçtiğim aralıkla bilgileri gözden geçirmem hatırlatılır.

<a id="am"></a>

### AM — Saat ve ortak ekran

Telefonu elime almadan günün işlerine ulaşayım. Asıl kayıt telefonda kalsın. Bu bölümdeki paketlerin tümü **P3** önceliğindedir.

- [ ] **AM-A · Wear OS saatinde günün işlerini gör ve tamamla** · P3 —
  Bugünün işlerini, alışkanlıklarını ve ilaçlarını saatte görebilirim. Bağlantı yokken verdiğim işaret telefona ulaşınca bir kez uygulanır. Telefonda değişen kayıtta güncel durum gösterilir. Özel içerik saate gönderilmez.

- [ ] **AM-B · Saatten sesle kayıt ekle ve odağı yönet** · P3 · Önkoşul **AM-A** —
  Söylediğim cümle telefondaki hızlı ekleme kurallarıyla yorumlanır ve sonuç saatte görünür. Telefona ulaşılamazsa metin bekler, aynı kayıt iki kez oluşmaz. Odak oturumunu saatten duraklatıp sürdürebilirim.

- [ ] **AM-C · Tablette aile panosunu ortak ekran olarak aç** · P3 —
  Seçtiğim paylaşılan listeleri, takvimi ve haftalık sorumluları büyük yazıyla sürekli açık tutabilirim. Kişisel kayıtlar bu görünüme eklenmez. İşi yapan üyeyi seçerek tamamlayabilirim. Çıkmak için uygulama kilidi istenebilir.
