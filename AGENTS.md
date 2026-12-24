# LifeOS çalışma kuralları

## Çalışma biçimi

- Düzenlemeden önce çalışma ağacı farklarını incele, kullanıcı değişikliklerini koru. İlgili sembol, çağıran kod ve testlerle başla. Belgelerde ilgili bölümü oku, değişmeyen içeriği tekrar okuma. Gerektikçe bağlamı genişlet.
- Büyük dosyaları bütün okuma; önce sembol ara, yalnız ilgili satır aralığını oku. Birden çok dosyanın tam içeriğini tek komutta dökme.
- `strings.xml` dosyasında anahtar veya metinle ara, yeni metni ilgili grubun yanına ekle. Plan dosyasında paket kodunu ara, yalnız o kutuyu ve gereken bölümleri oku.
- Gradle’ı `--console=plain -q` ile çalıştır. Hatada önce ilk hatayı ve ilgili satırları incele. Aynı dosyadaki düzenlemeleri tek çağrıda topla.
- Mevcut giriş noktalarını ve uygun bileşen, use case ve adaptörleri kullan. Farkı görevle sınırla.
- Farkı incele, `git diff --check` çalıştır. Yalnız belge değiştiyse ayrıca değişen bağlantıları kontrol et.
- Yeni veya değişen davranışın testlerini ekle ya da güncelle. Yalnız ilgili testleri çalıştır. Tam JVM paketi, filtresiz cihaz testleri, tüm emülatör testleri (filtreli dahil) ve lint için açık kullanıcı isteği gerekir.
- Değişikliği, kontrolleri, test sayılarını ve doğrulanamayanları özetle. Ayrıntılı günlükleri hata teşhisinde aç.

## Mimari ve kapsam

- Yeni kodu Kotlin ile `app/src/main/java/com/example/lifeos/` altında yaz.
- `ui/` (Compose, ViewModel) ve `data/` (Room, DataStore) saf Kotlin `domain/` katmanına bağlıdır. ViewModel domain modellerini ve UseCase/repository arayüzlerini kullanır.
- Android erişimini veri veya platform katmanında, Room türlerini `data/local`, Room–domain dönüşümlerini `data/mapper`, Hilt binding’lerini `di/` altında tut.
- Bildirim ve widget yan etkilerini platform paketlerindeki mevcut coordinator ve refresher üzerinden tetikle.
- Genel sosyal akış, beğeni grafiği, tam e-posta istemcisi ve tam banka agregasyonu kapsam dışıdır.

## Yeni özellikler

- Araçları ilgili ekranlarda görünür tut. İzin ve onaylar için mevcut akışları kullan. İsteğe bağlı entegrasyonları veri adaptörü ve tercih üzerinden bağla. Kapalıyken dış veriye erişme veya arka plan işi başlatma.
- Zamanlı öğelerde mevcut `LifeItemKind` tür ve alanlarını kullan. Bağımsız veri için ayrı tabloyu değerlendir.
- Kullanıcı akışında 1–2 gözlemlenebilir kabul ölçütü belirle ve doğrula. Akış hatadan sonra sürdürülebiliyorsa bunu da doğrula.
- Kalıcı veride Room sürümünü ve geçişini yedek sürümünden ayrı değerlendir. JSON dışa aktarımını, eski yedeği içe aktarmayı ve G1 eşitlemesini kontrol et.
- Kullanıcıya yansıyan değişiklikte README’yi ve ilgili özellik belgesini, Room/yedek sürümünde README’yi güncelle. Mimari veya kural değişirse bu dosyayı ya da ilgili rehberi güncelle.

## Göreve göre kaynaklar

- [Ürün, özellik dizini, kurulum ve izinler](README.md) · [Plan ve paket seçimi](docs/YASAM_ISLETIM_SISTEMI_PLAN.md)
- [Ekran, ViewModel, navigasyon, erişilebilirlik](docs/compose-navigation.md)
- [Domain, Room, kalıcı veri, yedek, geri yükleme, G1](docs/data-backup-sync.md) · [Şema geçmişi, yalnız eski sürüm veya alan ararken](docs/history/schema-changes.md)
- [Bildirim, alarm, izin, sistem bileşeni, Glance](docs/notifications-permissions-widgets.md)
- [Hilt, Gradle, Baseline Profile, test ve lint](docs/build-and-testing.md)
- Paket, SDK ve bağımlılıklar için [uygulama Gradle dosyası](app/build.gradle.kts) ve [sürüm kataloğu](gradle/libs.versions.toml)
