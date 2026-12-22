# LifeOS çalışma kuralları

## Çalışma biçimi

- Düzenlemeden önce çalışma ağacındaki farkları incele ve kullanıcı değişikliklerini koru. Aramaya ilgili sembol, çağıran kod ve testlerle başla. Karar için gerektiğinde daha geniş bağlamı aç.
- İstenen davranışı mevcut giriş noktalarından uygula. Bileşenleri, use case’leri ve adaptörleri uygun olduklarında yeniden kullan. Farkı görev kapsamıyla sınırlı tut.
- Kod değişikliğinde farkı incele ve `git diff --check` çalıştır. Yeni veya değişen davranış için doğrudan ilgili testleri ekle ya da güncelle ve yalnızca bu davranışı kapsayan testleri çalıştır. Tam JVM paketini, filtresiz cihaz testlerini veya lint’i yalnızca kullanıcı açıkça istediğinde çalıştır. Emülatörde filtreli veya filtresiz testleri yalnızca kullanıcı açıkça istediğinde çalıştır. Yalnızca doküman değiştiğinde farkı, `git diff --check` sonucunu ve değişen bağlantıları kontrol et.
- Sonuçta yapılan değişikliği, çalıştırılan kontrolleri, test sayılarını ve doğrulanamayan noktaları özetle. Ayrıntılı günlükleri hata teşhisi gerektiğinde aç.

## Mimari ve kapsam

- Yeni kaynak kodunu Kotlin ile yaz. Kotlin kaynak kökü `app/src/main/java/com/example/lifeos/`.
- Compose ve ViewModel içeren `ui/` katmanı ile Room ve DataStore içeren `data/` katmanı, saf Kotlin `domain/` katmanına bağlıdır. ViewModel domain modellerini ve UseCase/repository arayüzlerini kullanır. Android erişimini veri veya platform katmanında, Room türlerini `data/local` altında, Room–domain dönüşümlerini `data/mapper` altında tut. Hilt binding’lerini `di/` içinde yönet.
- Bildirim ve widget yan etkilerini ilgili platform paketlerinde, mevcut coordinator ve refresher üzerinden tetikle.
- Genel sosyal feed, beğeni grafiği, tam e-posta istemcisi veya tam banka agregasyonu ekleme.

## Yeni özellikler

- LifeOS kapsamlı deneyimi doğrudan sunar. Uygulama içi araçları ilgili ekranlarda görünür tut. Sistem izinlerini ve dış entegrasyon onaylarını mevcut akışlardan yönet.

- Zamanlı öğelerde mevcut `LifeItemKind` türlerini ve alanlarını kullan. Bağımsız veriler için ayrı tabloyu değerlendir.
- Kullanıcıya dönük akış için bir veya iki gözlemlenebilir kabul ölçütü belirle ve doğrula. Akış hatadan sonra sürdürülebiliyorsa bunu da doğrula.
- Kalıcı kullanıcı verisi için Room ve yedek sürümlerini ayrı değerlendir. Dışa aktarma, eski yedeği içe aktarma ve G1 eşitleme kapsamını kontrol et.
- İsteğe bağlı entegrasyonları veri adaptörü ve mevcut tercih/izin akışı üzerinden bağla. Kapalıyken dış veri erişimini veya arka plan işini başlatma.
- Kullanıcıya yansıyan özellik veya Room/yedek sürümü değiştiğinde [README.md](README.md) dosyasını güncelle. Mimari veya çalışma kuralı değiştiğinde bu dosyayı ya da ilgili rehberi güncelle.

## Göreve göre açılacak dosyalar

| Görev | Kaynak |
| --- | --- |
| Ekran, ViewModel, navigasyon, erişilebilirlik | [Compose ve navigasyon](docs/compose-navigation.md) |
| Domain modeli, Room, kalıcı veri, yedek, geri yükleme, G1 eşitleme | [Veri, yedek ve eşitleme](docs/data-backup-sync.md) |
| Bildirim, alarm, izin, sistem bileşeni, Glance widget | [Bildirimler, izinler ve widget](docs/notifications-permissions-widgets.md) |
| Hilt, Gradle, Baseline Profile, test yazma, tam test veya lint | [Derleme ve test](docs/build-and-testing.md) |
| Ürün durumu, tamamlanan fazlar, kurulum ve izinler | [README.md](README.md) |
| Paket, SDK ve bağımlılık sürümleri | [Uygulama Gradle dosyası](app/build.gradle.kts) ve [sürüm kataloğu](gradle/libs.versions.toml) |
