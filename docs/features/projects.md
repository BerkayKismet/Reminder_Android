# Projeler, hedefler ve notlar

[Özellik dizinine dön](../../README.md#özellikler)

## Organizasyon (Faz H) ve hedefler (Faz J)

- **Projeler** (`projects` + `tasks.projectId`); form ve Bugün/Alanlar filtre
- **Proje panosu ve beklenen yanıtlar (W-A).** Projeyi açıp Gelen, Sıradaki, Bekleyen ve Biten sütunları arasında kart menüsünden taşı. **Liste** aynı kayıtların güncel durumunu gösterir. **Bekleme kaydı ekle** ile kişi, tarih ve bildirim saatini seç. **Yanıt geldi** ile kaydı Gelen veya Sıradaki sütununa alırken takip uyarısını kapatabilirsin. Kişi ve tarih kayıtta kalır. Durum ve takip bilgileri mevcut JSON yedeği ve G1 eşitlemesiyle taşınır.
- **Görev önkoşulları (W-B).** Görev formunda birden çok önkoşul seçebilir, açık ve tamamlanan bağlantıları görebilirsin. Proje panosu ile liste görünümü açık önkoşulları ve kalan sayıyı gösterir. Doğrudan veya dolaylı döngü oluşturan seçim kaydedilmez ve kaldırılacak bağlantı gösterilir. Eski tekli bağlantılar korunur.
- **Kilometre taşları ve proje şablonu (W-C).** Proje ayrıntısında kilometre taşlarını oluştur, tek seferlik görevleri bağla ve kalan işleri gör. Ara teslim tarihi kayınca bağlı açık görevlerin plan ve son tarihleri kayıttan önce listelenir. **Şablondan proje oluştur** ile kaynak projenin en erken tarihini seçtiğin başlangıca taşı ve yeni tarihleri, kilometre taşlarını ve iç önkoşulları topluca önizle. Yeni proje açık görevler ve işaretlenmemiş kontrol listeleriyle başlar. Özel görevler, kişisel ekler, notlar ve proje dışı bağlantılar aktarılmaz.
- **Hedefler** (`goals`: metrik, dönem, `categoryId`, isteğe bağlı `projectId` / `linkedHabitId`); ilerleme habit log veya proje görevlerinden
- **Hedef geçmişi ve haftalık tempo (W-D)**. Sayısal hedefte **İlerleme geçmişi** üzerinden tarih ve miktar gir. Bir kayda dokunarak tarihini veya miktarını düzelt. Birikimli grafik ve hedef toplamı birlikte güncellenir. Tarihli girişler, varsa alışkanlık veya proje ilerlemesine ya da tarihsiz başlangıç ilerlemesine eklenir. Hedef kartı bitiş tarihine göre gereken haftalık tempoyu gösterir. Bitiş tarihi belirtilmezse hazır dönemler başlangıçtan itibaren hesaplanır. Özel dönem için bitiş tarihini hedefi düzenlerken gir. Duraklatılan hedefin tempo ve dönem sonu uyarısı gizlenir.
- Alanlar dashboard: açık proje, hedef ilerleme, haftalık yük
- **Haftalık değerlendirme (W-E)**. Bugün’deki haftalık özetten açılır. Sıradaki adımı olmayan aktif projelere görev ekleyebilir, en az iki kez ertelenmiş açık işleri tek tek düzenleyebilirsin. Düzenleyici kapanınca değerlendirmeye dönersin. Sonraki kayda geçtiğinde ilerleme bu cihazda saklanır. Son yedi güne planlanan görev ve etkinlikleri alan bazında karşılaştırabilirsin. Planlanan süre tahminden, gerçekleşen süre kaydedilen odak dakikalarından gelir. Paylaşmadan önce süreleri ve kayıt sayılarını ayrı ayrı seçebilir ve metni önizleyebilirsin. Özel kayıtlar paylaşım toplamlarına girmez.

## Notlar, günlük ve ekler

- **Proje ve toplantı kararları (W-F)**. Proje ayrıntısında **Proje notları** üzerinden seçenekleri, gerekçeyi ve tekrar bakma tarihini kaydedebilirsin. Tekrar bakma görevi Plan’da görünür, varsayılan bildirim saatini kullanır ve **Kaynak notu aç** ile asıl nota götürür. Kayıtlı etkinlikte **Toplantı notu** üzerinden gündemi, kararları ve sorumluları yazabilirsin. Seçtiğin kararlar gelen kutusunda kaynak nota bağlı görevler olarak açılır. Sorumlu adı görev açıklamasına eklenir.
- **Günlük** (`journal_entries`); Bugün hub’da “bugünün günlüğü”; FAB’dan da
- **Ekler** (`attachments`): app files kopyası; görev/kişi/varlık/proje FK; yedekte dosya içeriği
