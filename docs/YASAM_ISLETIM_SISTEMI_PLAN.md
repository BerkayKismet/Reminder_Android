# LifeOS — Sıradaki işler

Yalnızca **bundan sonra eklenecekler**. Mevcut ürün ve tamamlananlar: [README.md](../README.md). Mimari: [AGENTS.md](../AGENTS.md).

Kişisel uygulama. Ağır entegrasyonlar kullanıcı tercihiyle açılır. Room şeması ve yedek biçimi değişikliklerinde ilgili sürümleri ayrı değerlendir. Güncel faz ve sürüm bilgileri README’de yer alır.

### STI
Zamanlı taahhüt → `tasks` / `LifeItemKind` veya alan. Kalıcı ilişki · envanter · medya → ayrı tablo (`LifeItemKind` şişirme).

### DoD (her faz)
Kullanıcıya dönük her yeni akış için plan maddesine bir veya iki gözlemlenebilir kabul ölçütü yaz. Akışta bir hata durumundan dönülebiliyorsa bunu ölçütlerden birine yansıt. Örneğin “Fiş okunamadığında kullanıcı tutarı elle girebilir.”

[AGENTS.md kontrol listesini](../AGENTS.md#yeni-özellik-kontrol-listesi) uygula. Kabul ölçütlerini ve değişiklikten etkilenen [doğrulama senaryolarını](../AGENTS.md#riskli-akışlarda-doğrulama-senaryoları) kontrol ettikten sonra sonucu README’ye taşı ve plan maddesini çıkar.

### Dışarıda
Sosyal feed/beğeni, tam e-posta istemcisi, tam banka agregasyonu, rozet marketi, parolasız yedek arka kapısı.

---

## Kilitli kararlar

| Konu | Karar |
| --- | --- |
| Room | Migration yok; `version` bump + destructive recreate. Süreklilik yedek/sync ile |
| Journal | Ayrı `journal_entries` (NOTE inbox’tan ayrı) |
| Ek depolama | İçerik `app files` altına **kopyalanır**; DB’de app-relative path + MIME. Yedek = meta + dosya içerikleri |
| Bulut | Tek taşıyıcı ailesi: **SAF + WebDAV** (opt-in). Firebase/Drive API yok |
| Abonelik/fatura | Yeni kind yok; mevcut tekrarlayan TASK + Finans + `CreateBillReminderUseCase` + pano/OCR |
| Faz Q | Yeni kind / sosyal / banka yok. Önce sürtünme ve güven |

```text
Alan → Proje → Görev/… ↔ Kişi ↔ Varlık ↔ Liste ↔ Hedef ↔ Ek ↔ Finans/sağlık
Hatırlatma tetik: saat | konum/places | Wi‑Fi | araç/BT
```

---

## Sıradaki

Her yeni ekranın tek bir amacı olsun. Aşağıdakiler kullanıcı açısından önerilen işlerdir. Henüz takvim veya sürüm taahhüdü yok. Her kutuda kalın yazılan işin ardından kabul ölçütleri gelir.

| Öncelik | Kullanıcı ihtiyacı | İlgili işler |
| --- | --- | --- |
| P0 | İşimi bulayım, dikkatimi ve verimi kaybetmeyeyim | [Veri güveni](#s), [odak sayacı](#x) |
| P1 | Aklımdakini yazayım, gerçekçi bir gün planlayayım | [Kayıt ve arama](#t), [takvim](#u), [hatırlatmalar](#v) |
| P1 | Uzun işleri sürdüreyim, yazdığımı bulayım | [Projeler](#w), [rutinler](#x), [notlar ve günlük](#y) |
| P2 | Evde işleri birlikte yönetelim | [İnsanlar ve aile](#z), [envanter](#aa), [mutfak](#ab) |
| P2 | İhtiyacım olan alanları seçeyim | [Bütçe](#ac), [kişisel takip](#ad), [okul, iş ve seyahat](#ae) |
| P1–P2 | Uygulamayı kendime uyarlayayım | [Erişilebilirlik ve kişiselleştirme](#af), [otomasyon ve taşınabilirlik](#ag) |

**Sıralama ve kapsam**

- Önce temel akışları düzelt. Erişilebilirlik ve gizlilik her işin parçası. P2 araçları ilgili alan veya şablon içinden açılır. Her özellik için ayrı sekme, FAB seçeneği, ayar veya günlük kart ekleme.
- U1 ile plan saatini ayırdıktan sonra boşluk ve kapasiteyi hesapla (U5–U6). Haftaya dağıtmayı (U7) bunların üzerine kur. T4’teki doğal dil ile tekrar girişi U8’deki kuralları kullansın.
- Yedeği denetleme (S5) seçerek kurtarmadan (AG6) önce gelsin. Şema gerektiren işleri birlikte değerlendir. Yerel veritabanını yeniden oluşturan güncellemeden **önce** eski sürümde alınmış yedeğin yeni sürümde açıldığını kontrol et.
- Ortak liste paketini ve çakışma incelemesini (Z4–Z5) sorumlu atama ve dönüşümden (Z6–Z7) önce tamamla. Aile panosunda son alınan kopyanın zamanını koru. Otomatik gönderimde G1’in uzak kopyayı koruma kuralı geçerli.
- Görev, etkinlik, not, hatırlatma ve alışkanlık türlerini tekrar kullan. Örneğin ders bir etkinlik, sınava çalışma bir proje, abonelik bir Finans görevi olabilir. Bağımsız geçmiş ve envanter kayıtlarını ayrı değerlendir.
- Bir işi README’ye taşırken bu özetteki ilgili atıfları da güncelle. Kalan maddelerin kimliklerini değiştirme.

<a id="s"></a>

### S — Kayıp işi geri getirme ve veri güveni

Yanlış silme, yarım kalan düzenleme ve yanlış yedeği seçme durumlarını geri döndürülebilir kılalım.

- [ ] **S1 · Çöp kutusu** — Geri al süresi geçse bile silinen görevi 30 gün içinde alt görevleri ve ekleriyle geri getirebilirim. Çöpteyken bildirim gelmez, geri dönünce yalnızca gelecek alarmlar kurulur.
- [ ] **S2 · Yerel taslak** — Görev veya günlük yazarken uygulama kapansa da taslağa dönebilirim. Vazgeçtiğim taslak asıl kaydın üzerine yazılmaz.
- [ ] **S3 · Yazma hatasından dönüş** — Kaydetme başarısız olursa girdiğim alanlar korunur. Yeniden denediğimde tek kayıt oluşur.
- [ ] **S5 · Yedeği denetle** — Seçtiğim yedeğin açılabildiğini, sürümünü ve ek bütünlüğünü geri yüklemeden kontrol edebilirim. Bozuk dosya veya yanlış parola durumunda başka dosya seçebilir ya da tekrar deneyebilirim.
- [ ] **S6 · Sürümlü yedekler** — Seçtiğim klasörde tarihli şifreli kopyalar arasında gezinebilirim. Yeni kopya doğrulanamazsa son sağlam kopya silinmez.
- [ ] **S7 · Eşitleme farkı** — Eşitleme parolasını girdikten sonra kayıt sayıları eşit olsa da değişen başlıkları ve yalnızca bir tarafta bulunan kayıtları görebilirim. İncelemeden çıkınca iki kopya da korunur ve otomatik gönderim uzak değişikliği ezmez.
- [ ] **S8 · Bağlantıyı onar** — Klasör izni kalkarsa veya WebDAV erişimi kesilirse son başarılı işlem ile hatanın zamanı ayrı görünür. Erişimi yenileyince hedef tekrar kontrol edilir.
- [ ] **S9 · Depolama yönetimi** — Ekleri boyuta ve bağlı kayda göre inceleyebilirim. Temizlik öncesi hangi dosyaların silineceğini görürüm, kullanımda olan dosyalar otomatik silinmez.
- [ ] **S10 · Gizli içerik** — Kilitliyken bildirim, widget ve son uygulamalar görünümünde seçtiğim özel içerik gizlenir. Kısayoldan özel bir kayda erişmek veya onu değiştirmek için kilidi açarım.

<a id="t"></a>

### T — Hızlı kayıt ve tekrar bulma

Bir fikri kaydetmek için tarih uydurmayayım. Sonra nerede olduğunu hatırlamasam da bulabileyim.

- [ ] **T1 · Tarihsiz gelen kutusu** — Yalnızca başlıkla kaydettiğim tarihsiz iş gecikenlere, zaman bloklarına veya alarmlara girmez. Planladığımda aynı kayıt seçilen güne taşınır.
- [ ] **T2 · Çok satırlı ekleme** — Yapıştırılan satırları ayrı işler veya tek kontrol listesi olarak önizleyebilirim. Boş satırlar atlanır, hatalı satırı metni kaybetmeden düzeltebilirim.
- [ ] **T3 · Android paylaşımından yakala** — Başka bir uygulamadan metin, bağlantı veya dosya gönderince düzenlenebilir taslak açılır. Dosya okunamazsa metinle devam edebilirim.
- [ ] **T4 · Türkçe hızlı ekleme** — “Her salı ve perşembe 18.30 yüzme 45 dk” için günler, saat ve süre kaydetmeden görünür. Belirsiz ifadeyi tek dokunuşla başlığa geri alabilirim.
- [ ] **T5 · Kayıt kopyalama** — Bir işi yeni tarihe alt görevleriyle kopyalayabilirim. Tamamlanma, eski seri ve erteleme geçmişi yeni işe taşınmaz.
- [ ] **T6 · Çoklu etiketler** — Aynı öğeye “telefon” ve “okul” etiketleri verip ikisini birlikte süzebilirim. Etiketleri birleştirince kayıtlar çoğalmaz.
- [ ] **T7 · Kayıtlı görünümler** — “Evde, 15 dakikadan kısa, açık” filtresini adlandırıp sabitleyebilirim. Yeni eşleşen işler otomatik görünür.
- [ ] **T8 · Arama kapsamı** — Yer, liste, alt görev ve ek adlarını türlerine göre arayabilirim. İlk 12 sonuç dışında kalan eşleşmelere de ulaşabilirim.
- [ ] **T9 · Yazım toleransı** — “cagri” sorgusu “Çağrı”yı bulur ve tam eşleşmeler önce gelir. Sonuç yoksa daraltan filtreleri tek hamlede kaldırabilirim.
- [ ] **T10 · Toplu düzenleme** — Seçilen işleri istediğim tarihe, alana veya projeye taşıyabilirim. Kısmi hatada yalnızca başarısız olanları tekrar deneyebilirim.
- [ ] **T11 · Şablon kitaplığı** — Kendi şablonlarımı düzenleyebilir, çoğaltabilir ve sıralayabilirim. Şablonu silince ondan üretilmiş görevler korunur.

<a id="u"></a>

### U — Zaman, takvim ve tekrarlar

Önce zaman bilgisini netleştirelim. Boşluk önerileri ve otomatik planlama bu ayrımlara dayansın.

- [ ] **U1 · Plan saati ve bildirim saati** — 14.00’te başlayacak bir işi 13.30’da hatırlatabilirim. Bildirimi kapatınca blok 14.00’te kalır, saatsiz iş varsayılan saatten blok üretmez.
- [ ] **U2 · Son teslim tarihi** — Cuma teslimli işi çarşambaya planlayabilirim. İş gününü cumartesiye aldığımda teslim tarihi korunur ve aşım görünür.
- [ ] **U3 · Tam gün ve çok günlük etkinlik** — Gece yarısını geçen etkinlik iki günün doğru saatlerinde görünür. Tam günlük kayıt saatli boşlukları yanlışlıkla doldurmaz.
- [ ] **U4 · Haftalık çizelge** — Plan’da yedi günü saat ekseninde görebilir, bloğu sürükleyerek veya saat seçerek taşıyabilirim. Geri alınca alarm da eski saatine döner.
- [ ] **U5 · Çakışma ve boşluk bulma** — Yol ve hazırlık payı dahil çakışan kayıtları görürüm. Uygun aralık yoksa mevcut işler taşınmadan başka gün seçebilirim.
- [ ] **U6 · Günlük kapasite** — Kullanılabilir üç saate dört saatlik iş koyarsam bir saatlik taşma görünür. Süresi bilinmeyenler ayrıca sayılır.
- [ ] **U7 · Haftaya dağıt** — Gecikenler arasından seçtiklerimi boş aralıklara dağıtılmış halde önizleyebilirim. Onaylamadan hiçbir tarih değişmez, sığmayanlar açıkça listelenir.
- [ ] **U8 · Esnek tekrar** — Seçili hafta günleri, ayın son iş günü veya ikinci pazartesi için gelecek beş oluşumu görebilirim. Bitiş tarihi ya da tekrar sayısından sonra yeni iş üretilmez.
- [ ] **U9 · Seri düzenleme** — “Yalnız bu”, “Bu ve sonrası” veya “Tüm seri” kapsamını işlemden önce seçebilirim. Tamamlanmış ve atlanmış geçmiş korunur, aynı güne çift alarm kurulmaz.
- [ ] **U10 · Tamamlamaya bağlı tekrar** — “Bakımı yaptıktan 30 gün sonra” seçeneğinde yeni tarih gerçek tamamlanma gününden hesaplanır. Tamamlamayı geri almak fazladan kopya bırakmaz.
- [ ] **U11 · Saat dilimi ve seyahat** — Yerel saatte sabit rutin ile başka şehirdeki toplantının saat dilimini ayrı seçebilirim. Yaz saati geçişinde geçersiz saat için düzeltmeyi onaylayabilirim.
- [ ] **U12 · Takvim kaynaklarını seç** — Hangi cihaz takvimlerinin okunacağını ve hangisine yazılacağını seçebilirim. İzin geri alınırsa yerel planlamaya devam edebilirim.
- [ ] **U13 · ICS içe aktarma kontrolü** — Dosyadaki yeni, değişmiş ve yinelenen etkinlikleri onaydan önce ayırabilirim. Aynı dosyayı tekrar açınca ikinci kopya oluşmaz.

<a id="v"></a>

### V — Hatırlatmalar ve bağlam

Hatırlatmayı kurarken ne zaman çalışacağını, kaçırdığımda ne olduğunu anlayabileyim.

- [ ] **V1 · Sonraki uyarı önizlemesi** — Kaydetmeden önce sıradaki gerçek bildirim zamanlarını görürüm. Geçmişte kalan veya izin yüzünden kurulamayan uyarı için saati değiştirebilir ya da ayarlara gidebilirim.
- [ ] **V2 · Bildirim geçmişi** — Son uyarı için planlandı, gösterim istendi, ertelendi veya atlandı bilgisi ve varsa nedeni görünür. Kaçan kaydı buradan tekrar planlayabilirim.
- [ ] **V3 · Özel erteleme** — Bildirimden veya listeden istediğim tarih ve saati seçebilirim. Yeni uyarı teslim tarihini ya da seri kuralını değiştirmez.
- [ ] **V4 · Toplu özet** — Seçili alanlardaki düşük öncelikli uyarıları belirlediğim özette alırım. Ayrı gelmesini istediğim saatli uyarı özette ikinci kez çalmaz.
- [ ] **V5 · Günlere göre sessiz saatler** — Hafta içi ve hafta sonu için farklı aralıklar seçebilirim. Gece yarısını aşan aralıkta bekleyen uyarıların ne zaman gösterileceği görünür.
- [ ] **V6 · Bağlamı sınırla** — “Hafta içi akşam eve gelince” koşulunda sabah uyarı gelmez. Kısa süre içinde tekrar bağlanınca belirlediğim bekleme süresi boyunca aynı uyarı tekrarlanmaz.
- [ ] **V7 · Konum yerine saat** — Konum izni yoksa seçtiğim yedek saati kullanabilirim. Konumla zaten tamamlanan iş için yedek uyarı gelmez.
- [ ] **V8 · Tatil dönüşü** — Tatil moduna dönüş tarihi verebilirim. Dönüşte susturulmuş bağlam uyarıları topluca çalmaz, normal saatli alarmlar korunur.

<a id="w"></a>

### W — Projeler, hedefler ve kararlar

“Bir sonraki adım ne, kimden ne bekliyorum?” sorusu için ayrı bir iş takip sistemi gerekmemeli.

- [ ] **W1 · Proje panosu** — Gelen, sıradaki, bekleyen ve biten işleri sütunlarda görürüm. Kartı taşıyınca aynı iş liste görünümünde de güncellenir.
- [ ] **W2 · Birden çok önkoşul** — İşi engelleyen tüm kayıtları ve kalanları görebilirim. Döngü oluşturacak bağlantı reddedildiğinde hangi bağı değiştireceğim gösterilir.
- [ ] **W3 · Beklenen yanıt** — Kişiye bağladığım bekleme kaydına takip tarihi verebilirim. Yanıt geldiğinde takip uyarısını kaldırıp sıradaki adımı seçebilirim.
- [ ] **W4 · Proje şablonu** — Başlangıç tarihine göre kayan görevleri ve bağımlılıkları topluca önizlerim. Yeni proje önceki projenin kişisel eklerini veya tamamlanmalarını devralmaz.
- [ ] **W5 · Kilometre taşları** — Projeyi ara teslimlere bölebilir, her teslimin kalan işlerini görebilirim. Tarih değişince etkilenen işler onaydan önce listelenir.
- [ ] **W6 · Hedef geçmişi** — Sayısal hedefe tarihli ilerleme ekleyebilirim. Yanlış girişi düzeltince grafik ve toplam birlikte değişir.
- [ ] **W7 · Hedef temposu** — Dönem sonunda hedefe ulaşmak için haftada kaç birim kaldığını görebilirim. Hedefi duraklatınca o dönem için uyarı gelmez.
- [ ] **W8 · Haftalık değerlendirmeden eyleme** — İstersem sıradaki adımı olmayan projeleri ve sürekli ertelenen işleri tek tek işleyebilirim. Yarıda bırakırsam kaldığım yerden devam ederim.
- [ ] **W9 · Karar kaydı** — Proje notunda seçenekleri, karar gerekçesini ve tekrar bakma tarihini tutabilirim. Tarih geldiğinde asıl nota dönebilirim.

<a id="x"></a>

### X — Odak, alışkanlık ve rutinler

Plan değiştiğinde kullanıcının tercihi puanlamanın önüne geçsin.

- [ ] **X2 · Odak geçmişi** — Tamamlanan süreyi göreve işleyip tahminle karşılaştırabilirim. Yarım kalan oturumu kaydedebilir veya atabilirim.
- [ ] **X3 · Çalışma ve mola döngüleri** — Çalışma, kısa mola ve tur sayısını seçebilirim. Molayı atlamak görevi tamamlamaz.
- [ ] **X4 · Bugünün üçünü seç** — Odak listesindeki öneriyi değiştirebilir ve kendi seçimimi sabitleyebilirim. Otomatik sıralama gün içinde bu seçimi bozmaz.
- [ ] **X5 · Vaktime ve enerjime göre öner** — “10 dakikam var, düşük enerji” seçince uygun ve engelsiz işler gerekçesiyle görünür. Eşleşme yoksa koşulu gevşetebilirim.
- [ ] **X6 · İşi küçük parçalara böl** — Uzun işi farklı günlere çalışma parçaları olarak dağıtabilirim. Bir parçayı bitirmek ana işi otomatik kapatmaz.
- [ ] **X7 · Alışkanlık takvimi** — Geçmiş ayda hangi günlerde kayıt olduğunu görebilir, unutulan günü düzeltebilirim. Seri ve haftalık hedef birlikte yeniden hesaplanır.
- [ ] **X8 · Ölçülebilir alışkanlık** — Sayfa, dakika veya adet hedefi için aynı gün parça parça giriş yapabilirim. Son girişi geri alınca toplam düzelir.
- [ ] **X9 · Ara verme** — Hastalık veya tatil için alışkanlığa ara verebilirim. Ara günleri kaçırılmış sayılmaz ve bitişte rutin geri döner.
- [ ] **X10 · Kendi rutinim** — Sıralı ve süreli adımlardan rutin oluşturabilirim. Bir adımı o gün atlamak şablonu değiştirmez.

<a id="y"></a>

### Y — Notlar, günlük ve dosyalar

Yazdığım bir şeyi aylar sonra bağlamıyla bulabileyim. Günlük kişisel kalsın.

- [ ] **Y1 · Günlük arşivi** — Takvimden geçmiş bir günü açıp yazabilir ve düzenleyebilirim. Günlük içinde arama yapınca sonuç doğru tarihe gider.
- [ ] **Y2 · Günlük şablonları** — Kendi sorularımı veya boş sayfayı seçebilirim. Şablon değişince eski yazılar korunur.
- [ ] **Y3 · Not defterleri** — Notları defterlere ayırabilir, sabitleyebilir ve arşivleyebilirim. Defteri kaldırırken notları başka yere taşıyabilirim.
- [ ] **Y4 · Not içinden iş çıkar** — Seçili satırları görev ya da alt göreve dönüştürebilirim. Kaynak metin korunur ve oluşturulan kayıttan nota dönebilirim.
- [ ] **Y5 · Çift yönlü bağlantılar** — Nota kişi, görev, varlık veya başka bir not bağlayabilirim. Hedefte geri bağlantı görünür, bağ kaldırılınca iki kayıt da kalır.
- [ ] **Y6 · Metin sürümleri** — Not veya günlükte eski metni güncel sürümle karşılaştırabilirim. Geri yükleme öncesindeki sürüme tekrar dönebilirim.
- [ ] **Y7 · Sesli not** — Ses kaydını dinleyip saklayabilir veya silebilirim. Mikrofon izni verilmezse yazıyla devam edebilirim.
- [ ] **Y8 · Belge tarama ve arama** — Seçtiğim belgeyi kırpıp ek olarak kaydedebilir, cihazda çıkarılan metni düzeltebilirim. Metin okunamazsa özgün görüntü korunur.
- [ ] **Y9 · Ek galerisi** — Görselleri ve PDF’leri bağlı kayıttan önizleyebilirim. Desteklenmeyen dosyayı seçtiğim uygulamayla açabilirim.
- [ ] **Y10 · Taşınabilir arşiv** — Seçtiğim notları ve tarih aralığındaki günlüğü okunabilir Markdown olarak dışa aktarabilirim. Özel içerik açıkça seçilmeden pakete girmez.

<a id="z"></a>

### Z — İnsanlar, aile ve ortak işler

Paylaşımda önce kimin neyi göreceği belirlensin. Tam cihaz yedeğini aileyle paylaşmak gerekmemeli.

- [ ] **Z1 · Özel günleri elle gir** — Rehberi aktarmadan doğum günü veya yıl dönümü ekleyebilirim. Yılı bilinmeyen tarih için yaş gösterilmez ve yaklaşan gün takvimde görünür.
- [ ] **Z2 · İletişim geçmişi** — Kişi kartında görüşme notlarını ve verilen sözleri tarihe göre görebilirim. Yanlış işaretlenen görüşmeyi geri alınca sonraki iletişim önerisi düzelir.
- [ ] **Z3 · Hediye ve fikir listesi** — Kişiye özel fikirleri, bütçeyi ve alınanları takip edebilirim. Kişisel fikirler aile panosunda görünmez.
- [ ] **Z4 · Yalnız seçilen listeyi paylaş** — SAF veya WebDAV üzerinden ayrı liste paketini göndermeden önce içeriğini görebilirim. Günlük, özel not, kişi kartı ve diğer listeler pakete girmez.
- [ ] **Z5 · Liste çakışmaları** — İki cihazın farklı satırlardaki değişikliklerini birlikte önizleyebilirim. Aynı satırda çelişki varsa karar verene kadar iki sürüm de korunur.
- [ ] **Z6 · Sorumlu ve devir** — Ortak işin sorumlusunu seçebilir, aile panosunu üyeye göre süzebilirim. Son değişikliğin hangi eşitlemede alındığı görünür.
- [ ] **Z7 · Dönüşümlü ev işleri** — Haftalık işi üyeler arasında sırayla paylaştırabilirim. Tek seferlik değişiklik sonraki sırayı bozmaz.
- [ ] **Z8 · Alışveriş modu** — Ürünleri miktar, birim ve reyonla gruplayabilirim. Aynı ürün tekrar eklenince uyumlu miktarları birleştirmeyi seçebilirim.
- [ ] **Z9 · Tekrar satın al** — Önceki alışverişten seçtiğim ürünleri yeni listeye alabilirim. İşaretler sıfırlanır ve eski liste değişmez.

<a id="aa"></a>

### AA — Ev, envanter ve bakım

Bir eşyanın nerede olduğunu, ne zaman bakım istediğini ve belgesini aynı karttan bulabileyim.

- [ ] **AA1 · Ev envanteri** — Varlıkta oda, kutu, seri numarası ve fotoğraf tutabilirim. Oda değiştirdiğimde bağlı bakım işleri kaybolmaz.
- [ ] **AA2 · Garanti ve iade süreleri** — Satın alma tarihinden iade ve garanti sonunu ayrı izleyebilirim. İlgili uyarıdan fişe veya belgeye ulaşabilirim.
- [ ] **AA3 · Bakım defteri** — Yapılan bakım, maliyet ve servis notunu varlıkta görebilirim. Geçmiş kaydı düzeltince sonraki bakım tarihi yeniden hesaplanır.
- [ ] **AA4 · Araç kilometresi** — Tarih ve kilometre eşiklerini birlikte tanımlayabilirim. İkisi de dolduğunda aynı bakım için tek iş açılır.
- [ ] **AA5 · Ödünç alınan ve verilenler** — Eşyayı kişiye ve dönüş tarihine bağlayabilirim. İade edince açık hatırlatma kapanır.
- [ ] **AA6 · Evcil hayvan ve bitki bakımı** — Varlığa uygun bakım şablonundan seçtiğim işleri üretirim. Ortak listede en son kimin hangi işi yaptığını görebilirim.
- [ ] **AA7 · Belge yenileme** — Pasaport, üyelik veya sözleşme için birden fazla yenileme uyarısı kurabilirim. Belge yenilenince eski tarihin uyarıları iptal edilir.
- [ ] **AA8 · Kutu etiketi** — Bir kutu için yazdırılabilir QR etiketi oluşturabilirim. Kod kişisel içerik taşımadan uygulamada ilgili envanteri açar, bulunamazsa elle arayabilirim.

<a id="ab"></a>

### AB — Mutfak ve tüketim

Alışveriş listesi, evdeki malzemeler ve haftalık yemek planı birlikte çalışsın.

- [ ] **AB1 · Kiler ve stok** — Miktarı eşik altına düşen ürünü alışverişe ekleyebilirim. Zaten listedeyse ikinci satır oluşturmadan miktarı güncelleyebilirim.
- [ ] **AB2 · Son kullanma tarihleri** — Aynı ürünü farklı tarihli partilere ayırabilir, önce bitecekleri görebilirim. Tüketilen parti için uyarı durur.
- [ ] **AB3 · Tarif defteri** — Tarife malzemeler, adımlar ve hazırlık süresi ekleyebilirim. Porsiyon değişince ölçülebilir miktarlar yeniden hesaplanır.
- [ ] **AB4 · Yemek planı** — Tarifleri haftanın öğünlerine yerleştirebilirim. Eksikleri listeye aktarırken stok düşülür ve farklı birimler yanlışlıkla toplanmaz.
- [ ] **AB5 · Alışverişten kilere** — İşaretlediğim ürünleri miktarlarını düzelterek stoğa aktarabilirim. Aynı alışverişin yeniden açılması stoğu iki kez artırmaz.

<a id="ac"></a>

### AC — Faturalar ve kişisel bütçe

Mevcut Finans görevlerini ve gider kayıtlarını kullanalım. Banka bağlantısı gerektirmeyen bir görünüm sunalım.

- [ ] **AC1 · Fatura takvimi** — Tutar, vade ve ödenme durumunu ay içinde görebilirim. Ödendi dediğimde bu dönem için en fazla bir gider oluşur.
- [ ] **AC2 · Abonelikler** — Aylık ve yıllık yenilemeleri para birimine göre ayrı toplamlarla görebilirim. Deneme süresi bitmeden hatırlatma kurup iptal edince gelecekteki yenilemeleri durdurabilirim.
- [ ] **AC3 · Gider düzeltme** — Giderin tarihini, tutarını ve alanını değiştirebilirim. Silmeyi geri aldığımda aylık toplam eski haline döner.
- [ ] **AC4 · Aylık sınırlar** — Alan bazlı bütçenin ne kadarının kaldığını görebilirim. İadeyi kaydedince ilgili dönemin toplamı düzelir.
- [ ] **AC5 · Fiş kalemleri** — Okunan fişi birkaç alana paylaştırabilirim. Kalemler toplamla uyuşmuyorsa farkı görüp elle düzeltebilirim.
- [ ] **AC6 · Mükerrer fiş kontrolü** — Aynı gün, mağaza ve tutarda ikinci kayıt için önceki fişi inceleyebilirim. Gerçekten ayrı bir alışverişse yine de kaydedebilirim.
- [ ] **AC7 · Ortak masraflar** — Seçili gideri eşit veya farklı paylarla bölebilirim. Kuruş farkı dağıtıldığında paylar toplam tutara eşit olur.
- [ ] **AC8 · Birikim hedefi** — Manuel ekleme ve geri çekmeleri tarihli olarak bir hedefe işleyebilirim. Gider toplamları bu hareketlerden etkilenmez.
- [ ] **AC9 · Tabloya aktarım** — Seçtiğim dönemi tarih, para birimi, alan ve tutarla CSV’ye aktarabilirim. İptal veya yazma hatasında giderler korunur.

<a id="ad"></a>

### AD — Kişisel takip ve iyi oluş

Bu araçları kullanıcı açar. Kullanıcının kendi kayıtlarını gösteririz, teşhis veya tedavi önerisi üretmeyiz.

- [ ] **AD1 · Günlük durum** — İstersem ruh hali, enerji ve kısa not kaydedebilirim. Bu bilgiler paylaşım özetlerinde ve kilit ekranında görünmez.
- [ ] **AD2 · Uyku ve hareket günlüğü** — Uyku aralığı ve etkinlik süresini elle girebilirim. Geceyi aşan uyku iki kez sayılmaz.
- [ ] **AD3 · İsteğe bağlı sağlık verileri** — Health Connect’ten seçtiğim veri türlerinin kaynağını ve son okuma zamanını görürüm. İzin iptalinde okuma durur ve manuel kayıt devam eder.
- [ ] **AD4 · Kişisel eğilimler** — Seçtiğim dönemde alışkanlık, uyku ve ruh hali kayıtlarını yan yana görebilirim. Eksik günler sıfır olarak çizilmez.
- [ ] **AD5 · Randevu hazırlığı** — Bir etkinliğe sorular, belgeler ve takip işleri bağlayabilirim. Yalnızca seçtiğim notları dışa aktarabilirim.
- [ ] **AD6 · İlaç kayıt geçmişi** — Kendi işaretlediğim zamanları ve düzelttiğim kayıtları görebilirim. Aynı zaman aralığını tekrar işaretlerken önceki kayıt gösterilir.
- [ ] **AD7 · Döngü günlüğü** — İstersem başlangıç, bitiş ve kişisel notları özel takvimde tutabilirim. Takibi kapatırken verileri saklama veya silme seçeneklerini görürüm.
- [ ] **AD8 · Ekran molaları** — Odak oturumları arasında hareket veya dinlenme molası seçebilirim. Oturum bitince mola bildirimleri de durur.

<a id="ae"></a>

### AE — Okul, öğrenme, iş ve seyahat

Bu senaryolar mevcut proje, liste, not ve takvimden başlatılabilen isteğe bağlı şablonlar olsun.

- [ ] **AE1 · Ders programı** — Dönem tarihleri ve dönüşümlü haftalarla dersleri üretebilirim. Tatil günlerini çıkarınca kalan haftaların düzeni korunur.
- [ ] **AE2 · Sınava hazırlık** — Konuları kalan çalışma günlerine dağıtabilirim. Kaçırılan konuyu yeniden planlayınca sınav tarihi sabit kalır.
- [ ] **AE3 · Aralıklı tekrar** — Notlardan soru ve yanıt kartları oluşturabilirim. Verdiğim değerlendirmeye göre sonraki tekrar tarihini görür ve değiştirebilirim.
- [ ] **AE4 · Okuma ve izleme listesi** — Kitap, dizi veya kurs için sayfa ya da bölüm ilerlemesini kaydedebilirim. Sonraki oturumda kaldığım yer açılır.
- [ ] **AE5 · Vardiya takvimi** — Çalışma ve izin günü döngüsünü başlangıç tarihinden çoğaltabilirim. Bir vardiyayı değiştirmek diğer haftaları etkilemez.
- [ ] **AE6 · Toplantı notları** — Etkinlikte gündem, karar ve sorumluları kaydedebilirim. Seçilen kararlar ilişkili görevlere dönüşür.
- [ ] **AE7 · Başvuru takibi** — Başvuru aşaması, görüşme ve geri dönüş tarihlerini proje içinde görebilirim. Sonuçlanan başvurunun takip uyarıları durur.
- [ ] **AE8 · Seyahat dosyası** — Rezervasyonları, yerel saatleri, belgeleri ve yapılacakları günlere göre çevrimdışı görebilirim. Bir günün planını özel ekler olmadan paylaşabilirim.
- [ ] **AE9 · Bavul ve hazırlık** — Seyahat süresine ve seçtiğim etkinliklere göre şablonları birleştirebilirim. Aynı malzeme iki listede geçiyorsa miktarı onaylayabilirim.
- [ ] **AE10 · Etkinlik veya taşınma planı** — Hedef güne göre geriye doğru görevler, alışveriş ve sorumlular oluşturabilirim. Tarih kayınca sabitlediğim işler yerinde kalır.

<a id="af"></a>

### AF — Kişiselleştirme ve erişilebilirlik

Herkes aynı yoğunlukta bilgi istemiyor. Tercihleri ilgili ekranda sunalım.

- [ ] **AF1 · Bugün’ü düzenle** — Bölümleri sıralayabilir, gizleyebilir ve varsayılana dönebilirim. Bölüm gizlemek içindeki kayıtları silmez.
- [ ] **AF2 · Okunabilir görünümler** — Büyük yazıda işlem düğmelerine kaydırarak ulaşabilirim. Yüksek kontrastta durumlar simge veya metinle de ayırt edilir.
- [ ] **AF3 · Ekran okuyucu** — TalkBack ile görevin durumunu, tarihini ve alt görev ilerlemesini tek sırada duyabilirim. Kaydırma veya sürükleme gerektiren her işlem menüden de yapılabilir.
- [ ] **AF4 · Klavye ve geniş ekran** — Klavyeyle arama, yeni iş ve kaydetme işlemlerine ulaşabilirim. Pencere daralınca seçili kayıt, taslak ve kaydırma konumu korunur.
- [ ] **AF5 · Dil ve bölge** — Türkçe ve İngilizce arayüz arasında geçiş yapabilirim. Hafta başlangıcını ve saat biçimini değiştirince kayıtların gerçek tarihleri kaymaz.
- [ ] **AF6 · Bildirim dışı hızlı erişim** — Ana ekran bileşenine istediğim listeyi veya kayıtlı görünümü sabitleyebilirim. İki bileşenin ayarı birbirini etkilemez.
- [ ] **AF7 · Hızlı ayar kutucuğu** — Android hızlı ayarlarından kısa kayıt açabilirim. Kilitliyken var olan içerik görünmez, vazgeçince boş kayıt kalmaz.
- [ ] **AF8 · Çevrimdışı yardım** — İlgili ekranda örnekle arama, tekrar veya yedekleme yardımına ulaşabilirim. Örneği denemeden çıkınca gerçek veri değişmez.

<a id="ag"></a>

### AG — Otomasyon ve veri taşınabilirliği

Tekrarlanan işleri kurallarla azaltalım. Her öneri açıklanabilir ve geri alınabilir olsun.

- [ ] **AG1 · Kendi kurallarım** — “Bu proje bitince değerlendirme görevi aç” kuralını örnek kayıtla deneyebilirim. Birbirini tetikleyen kurallar kaydedilmeden önce uyarı verilir.
- [ ] **AG2 · İşlem günlüğü** — Bir otomasyonun hangi kaydı neden değiştirdiğini görebilir, kuralı durdurabilirim. Geri alma sırasında sonradan elle yapılan değişiklikler korunur.
- [ ] **AG3 · Çevrimdışı öneriler** — Sık ertelediğim işe bölme veya başka saat önerisi alabilirim. Öneriyi reddedince tarih değişmez ve aynı öneriyi susturabilirim.
- [ ] **AG4 · Haftalık kişisel rapor** — Seçtiğim alanlarda planlanan ve gerçekleşen süreyi, tamamlananları ve bekleyenleri karşılaştırabilirim. Paylaşmadan önce dahil edilecek bölümleri seçerim.
- [ ] **AG5 · Başka uygulamadan geçiş** — CSV sütunlarını başlık, tarih ve alanla eşleyip örnek satırları görebilirim. Hatalı satırları düzeltip yalnız onları tekrar aktarabilirim.
- [ ] **AG6 · Seçerek kurtarma** — Doğrulanan yedekten tek proje veya kaydı ilişkili ekleriyle seçebilirim. Kimlik çakışmasında ayrı kopya oluşturabilir veya mevcut kaydı koruyabilirim.
- [ ] **AG7 · Cihaz değişimi** — Yeni cihazda geri yükleme sonrası eksik izinleri, yeniden bağlanacak klasörleri ve kurulabilen alarmları görebilirim. Eksik erişim yerel kullanımı engellemez.
- [ ] **AG8 · Alan bazlı dışa aktarım** — Seçtiğim alanı görevler, notlar ve isteğe bağlı eklerle dışa aktarabilirim. Bağlantılı başka alanlardaki özel kayıtlar açık onay olmadan eklenmez.

### Kapsam sınırları

- Yeni `LifeItemKind`, sosyal feed, push sunucusu, banka, rozet marketi
- Ayarlar’a onlarca yeni toggle yığmak (Q1 birleştirmeyi bozar)
- Haftalık life review’ı zorunlu akış yapmak
- Dialog duvarı onboarding (Q5: yaparak öğren)

## FAB

İhtiyaç oldukça menüye ekle. Ek ayrı FAB maddesi değil; ilgili formdan eklenir.
