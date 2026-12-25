# Kayıt, arama ve düzenleme

[Özellik dizinine dön](../../README.md#özellikler)

## Yaşam öğeleri

- **Görev / etkinlik / hatırlatma / not / alışkanlık** (`LifeItemKind`); formda tür seçici
- Alt görevler, yıldız, **özel içerik** (`isPrivate`), arşiv, tahmini süre (`estimatedMinutes`), enerji etiketi (`contextTag`)
- Arayüzde iş durumu (GTD) ve enerji için seçici veya filtre yoktur; kayıtlı değerler düzenleme sırasında korunur
- **Tarihsiz gelen kutusu** (T1): yalnız başlıkla veya formda **Tarihsiz** chip ile kayıt; gecikenlere, zaman bloklarına ve saatli alarmlara girmez. Bugün hub’dan bugüne/yarına planlanınca aynı kayıt seçilen güne taşınır. Hızlı eklemede tarih/saat ipucu yoksa tarih uydurulmaz
- **Gelen kutusunu sırayla işle (AH-F)**. Bugün’de **Gelen kutusunu işle** ile GTD gelen kutusundaki tarihsiz görevleri en eskiden başlayarak aç. Başlığı ve açıklamayı düzenleyip bir gün seç, görevi projeye bağla veya isteğe bağlı bir kişiyle yanıt beklemeye al. Kaydettiğinde aynı kayıt güncellenir ve sıra ilerler. **Geç** görevi bu oturum için atlar. Kutuyu yeniden açtığında en eski işlenmemiş görev gelir. Kaydetme hatasında form açık kalır ve yazdıklarınla seçimlerini kullanarak yeniden deneyebilirsin.
- **Yarına bırak** (liste ⋮ / swipe / hub); seçimde bugüne/yarına taşı; formda Tarihsiz / Bugün / Yarın / Hafta sonu tarih chip’leri
- Tamamlama snackbar **Geri al** (sil undo ile aynı dil)
- **Çöp kutusu** (S1): silinen görevler 30 gün soft-delete; alt görevler ve ekler korunur. Çöpte bildirim yok; geri getirince yalnızca gelecek alarmlar kurulur. Yaşam → Çöp kutusu; süresi dolanlar açılışta temizlenir
- **Yerel taslak** (S2): görev formu ve günlük yazarken uygulama kapanırsa taslak DataStore’da kalır; tekrar açınca geri yüklenir. Vazgeçilen taslak Room kaydının üzerine yazılmaz
- **Yazma hatasından dönüş** (S3): kaydetme başarısız olursa form/taslak açık kalır; aynı girdiyi yeniden denemek çift kayıt oluşturmaz (pending fingerprint → update). Güncelleme iptal edilen alarmları geri yükler
- **Kayıt kopyalama** (T5): liste ⋮ → Kopyala… ile yeni tarih seçilir; alt görevler gelir, tamamlanma / eski seri / erteleme geçmişi taşınmaz
- **GTD**: `inbox` / `next` / `waiting` / `someday` (scheduled = NEXT veya WAITING)
- Görev bağımlılığı: `blockedByTaskId` (engellenen tamamlamada uyarı)

## Erişilebilir görev işlemleri

- Plan’daki görev satırı durumu, tarihi ve alt görev ilerlemesini metinle gösterir. Bu bilgiler yüksek kontrastta da metin olarak görünür. TalkBack, görev başlığına odaklandığında bu bilgileri aynı odakta okur. Her alt görev, başlığı ve tamamlanma durumuyla ayrı bir onay satırı olarak odaklanır. Satıra dokunarak alt görevi işaretleyebilir veya yeniden açabilirsin.
- TalkBack, tamamlama kutusunu ve işlem menüsünü görev adıyla duyurur. İşlem menüsünden görevi tamamlayabilir, yeniden açabilir veya bu akşama bırakabilirsin. Elle sıralama etkinse aynı menüde **Yukarı taşı** ve **Aşağı taşı** seçenekleri görünür. İlk veya son satırda yalnızca mümkün olan yön sunulur.
- Görev formunda **Ekle** ya da **Kaydet** ekranın altında sabit durur; vazgeçmek için geri okunu kullan. Yıldız başlık alanındadır, **Şablon olarak kaydet** üst çubuktaki ⋮ menüsündedir.

## Hızlı ekleme ve paylaşım

- Hızlı ekleme alanı Bugün’dedir; gün seçenekleri alana dokununca görünür (doğal dil + sesli: `yarın 15:00 doktor`, `alışkanlık su`, `eve gelince süt`, `@anne ara`)
- **Türkçe hızlı ekleme** (T4): `Her salı ve perşembe 18.30 yüzme 45 dk` için günler, saat ve süre kaydetmeden chip olarak görünür; istemediğin ipucuna dokununca ifade başlıkta kalır. Süre `estimatedMinutes`, “her …” haftalık tekrara yazılır. Birden çok gün algılandığında seri, bunlardan bugüne denk gelen veya sıradaki en yakın gün için haftalık tekrar olarak oluşturulur.
- **Çok satırlı ekleme** (T2): yapıştırılan satırlar ayrı işler veya tek kontrol listesi olarak önizlenir; boş satırlar atlanır, hatalı satır metni kaybetmeden düzeltilir
- **Android paylaşımından yakala** (T3): başka uygulamadan metin, bağlantı veya dosya gönderince düzenlenebilir görev taslağı açılır; dosya okunamazsa metin/başlıkla devam edilebilir
- Hızlı eklemede **Ayrıntılı düzenle**, girilen metin ve zaman bilgisiyle görev formunu açar. Görev formu tür, başlık, kategori, tarih, bildirim ve tekrarı doğrudan gösterir. Kayıtlı yer, son tarih, saat dilimi, etiket, tahmini süre, alt görev, bağlantı, proje, ön koşul, gizlilik ve ekler **Diğer seçenekler** altındadır; biri doluysa bölüm açık gelir.
- QuickAdd parse **ne anlaşıldı** chip/snackbar (T4: gün/saat/süre; chip ile geri alma; sessiz yanlış tarih yok); üst barda **arama**

## Arama, filtreler ve toplu düzenleme

- **Çoklu etiketler** (T6): forma “telefon” ve “okul” gibi etiketler eklenir; filtrede ikisini seçince yalnız ikisine de sahip kayıtlar kalır (AND). Etiketleri birleştirince aynı kayıttaki çakışmalar tekilleşir, yeni kayıt oluşmaz
- **Kayıtlı görünümler** (T7): yer, süre üst sınırı, açık/etiket/alan vb. filtreyi adlandırıp sabitleyebilirsin (ör. “Evde, ≤15 dk, açık”). Anlık kopya değil; yeni eşleşen işler seçili görünümde otomatik görünür. DataStore’da kalır (Room/yedek şeması değişmez)
- Üst çubuktan tek global arama. Görev, kişi, varlık, proje, hedef, alan, **yer**, **liste**, **alt görev** ve **ek** sonuçları tür etiketiyle görünür; seçilen kayıt (veya ekin bağlı olduğu kayıt) açılır (T8). İlk 12 sonucun ötesindeki eşleşmeler **Daha fazla** ile açılır. Geri dönünce arama sorgusu korunur. Ayarlar, Yedek ve Yerler komutları Plan filtresinden bağımsız çalışır.
- **Türkçe arama soruları** (AH-B). “Bu hafta kimden yanıt bekliyorum?” sorusu, Pazartesi–Pazar aralığında takip tarihi olan açık bekleme kayıtlarını kişi adıyla listeler. Tarih sınırlarını ve kişi filtresini değiştirebilir, sonucu seçerek kaydı açabilirsin. “Yarın 45 dakikalık boşluğum ne zaman?” sorusunda günü ve aranan süreyi düzenleyebilirsin. Bir aralığı seçince Plan’ın boşluk aracı o aralığı gösterir. Diğer metinler normal aramaya gider. Sorular çevrimdışı çalışır ve kayıt oluşturmaz.
- **Türkçe taşıma komutu** (AH-C). “Sunumu yarın 14.00’e taşı” komutuyla [plan taşıma önizlemesini](planning.md#plan-ve-takvim) açabilirsin.
- **Yazım toleransı** (T9): `cagri` sorgusu «Çağrı»yı bulur (Türkçe aksan / ı–i katlama); Plan ve global aramada tam eşleşmeler katlanmış eşleşmelerden önce gelir. Sonuç yokken açık daraltan filtreler **Filtreleri kaldır** ile tek hamlede temizlenir (arama metni kalır).
- **Toplu düzenleme** (T10): çoklu seçimde seçilen işleri istediğin tarihe, alana veya projeye taşıyabilirsin. Kısmi hatada yalnızca başarısız olanlar seçimde kalır; aynı işlemle yeniden deneyebilirsin.
- **Şablon kitaplığı** (T11): Yaşam → Şablon kitaplığı (veya formdaki Şablonları yönet / arama komutu). Ad, başlık ve açıklamayı düzenleyebilir, çoğaltabilir ve yukarı/aşağı sıralayabilirsin. Şablonu silmek ondan üretilmiş görevleri silmez (şablonlar DataStore’da; görevlere FK yok).
