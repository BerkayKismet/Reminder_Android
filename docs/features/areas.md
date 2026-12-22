# İnsanlar, varlıklar, finans ve sağlık

[Özellik dizinine dön](../../README.md#özellikler)

## İnsanlar, varlıklar ve paylaşılan listeler

- İnsanlar ve Varlıklar (bağ + bakım / fatura hatırlatması; **Contacts import** + birleştirme / geri alma)
- Paylaşılan liste **alışveriş / checklist** şablonları
- Paylaşılan listeler (sahip/üye, davet süresi/yenileme; ince **aile panosu**; sosyal feed yok)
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
