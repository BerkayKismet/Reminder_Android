# 📅 Takvim Todo - Hatırlatma Uygulaması

Modern ve kullanıcı dostu bir Android hatırlatma uygulaması. Görevlerinizi organize edin, hatırlatmalar alın ve günlük planlarınızı takip edin.

## ✨ Özellikler

### 📋 Görev Yönetimi
- **Görev Ekleme/Düzenleme**: Başlık, açıklama ve öncelik seviyesi ile görevler oluşturun
- **Kategori Sistemi**: Görevlerinizi renkli kategorilerle organize edin
- **Öncelik Seviyeleri**: Görevlerinizi önem seviyesine göre sıralayın
- **Tekrarlanan Görevler**: Günlük, haftalık veya özel aralıklarla tekrarlanan görevler oluşturun

### 📱 Modern Arayüz
- **Jetpack Compose**: Modern ve akıcı kullanıcı arayüzü
- **Material Design 3**: Google'ın en güncel tasarım dilini kullanır
- **Takvim Görünümü**: Görevlerinizi tarih bazında görüntüleyin
- **Kategori Filtreleme**: Görevleri kategori bazında filtreleyin

### 🔔 Bildirim Sistemi
- **Akıllı Hatırlatmalar**: Görevleriniz için özelleştirilebilir bildirim zamanları
- **Tam Zamanlı Bildirimler**: Android 13+ için exact alarm desteği
- **Titreşim ve Ses**: Bildirimler için özelleştirilebilir uyarılar

### 💾 Veri Yönetimi
- **Room Database**: Güvenli ve hızlı yerel veri depolama
- **Offline Çalışma**: İnternet bağlantısı olmadan tam işlevsellik
- **Veri Senkronizasyonu**: Gerçek zamanlı görev güncellemeleri

## 🛠️ Teknik Detaylar

### Geliştirme Ortamı
- **Kotlin**: %100 Kotlin ile geliştirilmiştir
- **Android SDK**: Minimum API 33 (Android 13+)
- **Target SDK**: API 36
- **Java Version**: 17

### Kullanılan Teknolojiler
- **Jetpack Compose**: UI framework
- **Material Design 3**: Tasarım sistemi
- **Room Database**: Veritabanı ORM
- **ViewModel & LiveData**: MVVM mimarisi
- **Navigation Compose**: Sayfa geçişleri
- **BroadcastReceiver**: Bildirim sistemi

### Mimari
- **MVVM Pattern**: Model-View-ViewModel mimarisi
- **Repository Pattern**: Veri erişim katmanı
- **Dependency Injection**: Manuel dependency management
- **Clean Architecture**: Katmanlı mimari yaklaşımı

## 📦 Kurulum

### Gereksinimler
- Android Studio Hedgehog veya üzeri
- Android SDK 33+
- Java 17

### Adımlar
1. Projeyi klonlayın:
   ```bash
   git clone [repository-url]
   cd Reminder
   ```

2. Android Studio'da projeyi açın

3. Gradle sync işlemini tamamlayın

4. Uygulamayı çalıştırın (F5 veya Run butonu)

## 🎯 Kullanım

### Görev Oluşturma
1. Ana ekranda "+" butonuna tıklayın
2. Görev başlığı ve açıklamasını girin
3. Tarih ve saat seçin
4. Kategori ve öncelik seviyesini belirleyin
5. Tekrarlama ayarlarını yapın (isteğe bağlı)
6. "Ekle" butonuna tıklayın

### Kategori Yönetimi
- Görev eklerken yeni kategori oluşturabilirsiniz
- Kategoriler için renk ve ikon seçebilirsiniz
- Kategori bazında görev filtreleme yapabilirsiniz

### Bildirim Ayarları
- Görev oluştururken bildirim zamanını ayarlayın
- Sistem ayarlarından bildirim izinlerini verin
- Bildirimler için özel ses ve titreşim seçenekleri

## 🔐 İzinler

Uygulama aşağıdaki izinleri gerektirir:
- `POST_NOTIFICATIONS`: Bildirim gönderme
- `SCHEDULE_EXACT_ALARM`: Tam zamanlı alarm kurma
- `USE_EXACT_ALARM`: Alarm kullanma
- `WAKE_LOCK`: Cihazı uyandırma
- `VIBRATE`: Titreşim

## 📱 Desteklenen Sürümler

- **Minimum Android**: 13 (API 33)
- **Önerilen**: Android 14+ (API 34+)
- **Target**: Android 15 (API 36)

## 🤝 Katkıda Bulunma

1. Fork yapın
2. Feature branch oluşturun (`git checkout -b feature/amazing-feature`)
3. Değişikliklerinizi commit edin (`git commit -m 'Add amazing feature'`)
4. Branch'inizi push edin (`git push origin feature/amazing-feature`)
5. Pull Request oluşturun

## 📄 Lisans

Bu proje MIT lisansı altında lisanslanmıştır. Detaylar için [LICENSE](LICENSE) dosyasına bakın.

## 👨‍💻 Geliştirici

Bu uygulama modern Android geliştirme pratikleri kullanılarak geliştirilmiştir.

---

**Not**: Bu uygulama Android 13+ sürümleri için optimize edilmiştir ve en iyi performansı bu sürümlerde gösterecektir.