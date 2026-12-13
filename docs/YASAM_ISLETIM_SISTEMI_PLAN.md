# LifeOS — Sıradaki işler

Yalnızca **bundan sonra eklenecekler**. Mevcut ürün ve tamamlananlar: [README.md](../README.md). Mimari: [AGENTS.md](../AGENTS.md).

Kişisel uygulama. Ağır entegrasyonlar **opt-in flag + Room version bump (destructive) + yedek bump** ile gelir.
Sıra: **—** (Faz N tamam). Baz: Room **5**, yedek **v16**. Güncelleme: 2026-12-11.

### STI
Zamanlı taahhüt → `tasks` / `LifeItemKind` veya alan. İlişki / envanter / proje / hedef / journal / medya → ayrı tablo.

### DoD (her faz)
Domain + UseCase → Room `version` bump (migration biriktirme; destructive recreate) + `BackupFormats.VERSION` bump → yeni tablolar **G1 sync kapsamına** eklenir → string resource → unit test → hub/widget/bildirim yan etkisi → bu dosyada checkbox.

### Dışarıda
Sosyal feed/beğeni, tam e-posta istemcisi, tam banka agregasyonu, rozet marketi, parolasız yedek arka kapısı.

---

## Kilitli kararlar

| Konu | Karar |
| --- | --- |
| Journal | Ayrı `journal_entries` (NOTE inbox’tan ayrı) |
| Ek depolama | İçerik `app files` altına **kopyalanır**; DB’de app-relative path + MIME. Yedek = meta + dosya içerikleri |
| Bulut | Tek taşıyıcı ailesi: **SAF + WebDAV** (opt-in). Firebase/Drive API yok |
| Abonelik/fatura | Yeni kind yok; mevcut tekrarlayan TASK + Finans + `CreateBillReminderUseCase` + pano/OCR |

```text
Alan → Proje → Görev/… ↔ Kişi ↔ Varlık ↔ Liste ↔ Hedef ↔ Ek ↔ Finans/sağlık
Hatırlatma tetik: saat | konum/places | Wi‑Fi | araç/BT
Rehber import + WebDAV / aile panosu (N tamam)
```

---

## Sıradaki

Şimdilik boş. Yeni faz maddeleri buraya eklenir.

## FAB

İhtiyaç oldukça menüye ekle. Ek ayrı FAB maddesi değil; ilgili formdan eklenir.
