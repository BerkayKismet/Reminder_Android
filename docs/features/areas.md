# İnsanlar, varlıklar, finans ve sağlık

[Özellik dizinine dön](../../README.md#özellikler)

## İnsanlar, varlıklar ve paylaşılan listeler

- İnsanlar ve Varlıklar (bağ + bakım / fatura hatırlatması; **Contacts import** + birleştirme / geri alma)
- **Görüşmeler, verilen sözler ve ödünç eşyalar (Z-B).** İnsanlar ekranında kişi kartını açıp tarihli görüşme notu kaydedin. Yanlış kaydı geri aldığınızda Bugün’deki iletişim önerisi kalan en son geçerli tarihe göre hesaplanır. Söz veya ödünç eşya eklerken tarih seçin. Ödünç kaydı için alış ya da veriş yönünü belirtin. İade edildi olarak işaretlediğinizde hatırlatma kapanır ve kayıt kişi kartında görünmeye devam eder.
- **Özel günler ve gizli hediye fikirleri (Z-A).** İnsanlar ekranında elle kişi ekleyin veya mevcut kişinin kartını açıp Düzenle’ye dokunun. Doğum günü, yıl dönümü veya adlandırılmış bir özel gün için gün/ay girin. Yılı boş bırakırsanız doğum gününde yaş gösterilmez. Özel günler Plan takviminde her yıl işaretlenir. 29 Şubat, artık olmayan yıllarda 28 Şubat’ta görünür.
- Hediye fikrine isteğe bağlı TL bütçesi girin ve hediyeyi aldığınızda **Alındı** durumunu seçin. Kart düzenleyicisindeki değişiklikleri **Kaydet** ile kaydedin. Hediye fikirleri aile panosunda görünmez. Tam JSON yedeği ve kişisel G1 eşitlemesi bu veriyi içerir.
- Paylaşılan liste **alışveriş / checklist** şablonları
- Paylaşılan listeler (sahip/üye, davet süresi/yenileme; ince **aile panosu**; sosyal feed yok)
  - **Listeyi paylaş** ile seçtiğiniz listenin satırlarını önizleyin ve **Dosyayı kaydet** ile Android dosya seçicisinden (SAF) bir konum seçin. Paket liste adını, paylaşılabilir görev başlıklarını, tamamlanma durumlarını ve satır sürümlerini içerir. Silinen satırların kimlikleri başlıkları olmadan aktarılır. Açıklamalar, özel görevler, notlar, günlükler, kişi kartları, ekler ve diğer listeler paylaşım dosyasının dışında kalır.
  - Alıcı **Paylaşılan listeler → Liste dosyası aç** ile dosyayı önizleyebilir ve **Listeyi ekle** ile ayrı bir yerel kopya oluşturabilir. İki cihaz sonraki değişiklikleri aynı listenin yeni dosyasını kaydedip göndererek aktarabilir.
  - **Satır uzlaştırma (Z-D).** Güncelleme dosyasını açınca gelen değişikliklerle bu cihazda korunacak satırları birlikte görün. Düzenleme ve silme aynı satıra denk gelirse **Bu cihaz** veya **Dosya** sürümünü seçip **Değişiklikleri uygula**'ya dokunun. Önizlemeden vazgeçerseniz aynı dosyayı yeniden açabilirsiniz. Eski dosyalar uygulanmış bir silmeyi geri almaz.
  - Önceden alınan v1 dosyaları kopya olarak açılabilir. Eski kopyalarda ortak satır kimliği bulunmadığından cihazlar arası uzlaştırmaya başlamak için bir cihazdan yeni biçimde dosya paylaşın ve diğer cihazlarda o dosyayla yeni kopya oluşturun.
  - **Paylaşım ve erişim (Z-G).** Liste sahibi olarak **Paylaşım ve erişim → Paylaşımı durdur** seçeneğini kullanın. Bu cihaz yeni dosya gönderimini durdurur, daveti kapatır ve eski paylaşım dosyalarını reddeder. Bir katılımcıyı çıkarmak için dosya sağlayıcısının paylaşılan klasör ayarlarından veya WebDAV sunucusundan kişinin iznini kaldırın. Ardından **Yeni paylaşım başlat** ile yeni davet oluşturun ve yeni dosyayı yalnızca kalan kişilere, erişimi güncellenmiş bir konumdan gönderin. Yeni liste almak için **Liste dosyası aç** seçeneğini kullanın. Kodla katılım için bu cihazda kayıtlı ve geçerli bir davet gerekir. Klasör izni sağlayıcıda kaldırılana kadar sürebilir. İndirilmiş dosyalar ve çevrimdışı kopyalar diğer cihazlarda kalabilir. Kişisel G1 hedefini paylaşıyorsanız onun klasör izinlerini de sağlayıcıdan yönetin.
  - **Sorumlu ve haftalık sıra (Z-E).** Aile panosunda açık bir işin altında **Sorumluyu düzenle** seçeneğini açın. Üye adını girin veya bu listede daha önce kullanılan bir adı seçin. **Haftalık sıra kur** seçeneğinde adları sıra ile birer satıra yazın. Pano bu haftanın ve gelecek haftanın sorumlusunu gösterir. **Bu haftayı devret** ile sıradaki üyelerden birini seçin. Pazartesi başlayan sonraki hafta özgün sırasıyla devam eder. **Üyeye göre süz** seçeneği açık ve son tamamlanan işleri seçilen üyeye göre gösterir. Dosya üzerinden değişiklik aldığınız satırda alım tarihi görünür. Paylaşım önizlemesi gönderilecek adları, sırayı ve haftalık devri gösterir.
  - Aile panosu: açık işler + **son tamamlananlar**; **son sync zamanı** + “push yok, klasör/WebDAV” netliği (yerel kopya)

## Finans (Faz L)

- Plan filtreleri durum ve proje seçimini içerir. Finans panosu faturaları, abonelikleri ve harcamaları gösterir. Fiş tarama ve gider ekleme doğrudan panodan açılır.
- **Finans panosu**: tekrarlayan Finans alanı TASK’ları + `CreateBillReminderUseCase`
- İnce **`expense_logs`** (tam muhasebe / banka agregasyonu değil)
- Fiş **OCR** (ML Kit on-device; kullanıcı onayından sonra kayıt)

## Sağlık (Faz L)

- İlaç / doz alanları + doz penceresi / kaçırma durumu (hatırlatma dili; tıbbi cihaz / teşhis iddiası yok)
- **Health Connect** opt-in → Bugün habit bağlamında adım; kapalıyken okuma yok
- İlaç programı cilası: `doseWindowMinutes` + yaklaşıyor / doz zamanı / pencere geçti / alındı
