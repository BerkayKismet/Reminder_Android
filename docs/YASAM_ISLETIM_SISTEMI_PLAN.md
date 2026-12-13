# LifeOS — Sıradaki işler

Yalnızca **bundan sonra eklenecekler**. Mevcut ürün ve tamamlananlar: [README.md](../README.md). Mimari: [AGENTS.md](../AGENTS.md).

Kişisel uygulama. Ağır entegrasyonlar **opt-in flag + Room version bump (destructive) + yedek bump** ile gelir.
Sıra: **Faz Q** (Q1–Q5 tamam). Baz: Room **6**, yedek **v17**. Güncelleme: 2026-12-13.

### STI
Zamanlı taahhüt → `tasks` / `LifeItemKind` veya alan. Kalıcı ilişki · envanter · medya → ayrı tablo (`LifeItemKind` şişirme).

### DoD (her faz)
Domain + UseCase → (şema değiştiyse) Room `version` bump · (yedek modeli değiştiyse) `BackupFormats.VERSION` bump → yeni tablolar **G1 sync kapsamına** → string resource → unit test → hub/widget/bildirim yan etkisi → bu dosyada checkbox. Bitince: README + `AGENTS.md` güncelle, maddeyi plandan çıkar. Mühendislik adımları: `AGENTS.md` kontrol listesi.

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

### Faz Q — Memnuniyet

Q1–Q5 tamam. Yeni yüzey yalnızca tek iş için.

#### Bilerek sonra / yapma

- Yeni `LifeItemKind`, sosyal feed, push sunucusu, banka, rozet marketi
- Ayarlar’a onlarca yeni toggle yığmak (Q1 birleştirmeyi bozar)
- Haftalık life review’ı zorunlu akış yapmak
- Dialog duvarı onboarding (Q5: yaparak öğren)

## FAB

İhtiyaç oldukça menüye ekle. Ek ayrı FAB maddesi değil; ilgili formdan eklenir.
