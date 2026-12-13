# LifeOS — AI agent guide

Cursor / IDE agent’larının Google önerilen mimariyi bozmadan çalışması için kısa indeks.
Detaylı kurallar: `.cursor/rules/*.mdc`.

## Doküman haritası

| Dosya | Ne zaman oku |
| --- | --- |
| [README.md](README.md) | Ürün özeti, stack, izinler |
| [docs/YASAM_ISLETIM_SISTEMI_PLAN.md](docs/YASAM_ISLETIM_SISTEMI_PLAN.md) | Yalnızca sıradaki işler (N) |
| Bu dosya | Katmanlar, rule haritası, özellik checklist |

**Durum:** Çekirdek + Faz H–N tamam. Sıradaki: plan boş (yeni faz bekleniyor). Paket `com.example.lifeos`. Room **5** (migration yok; destructive), yedek **v16**.

## Stack (özet)

- Kotlin, Jetpack Compose, Material 3
- MVVM + UDF (`TaskUiState` / `TaskUserAction` / `TaskUserMessage` in state)
- Navigation 3: multiple back stacks (Bugün/Plan/Alanlar/Daha fazla), `Navigator`, SaveableState + ViewModelStore entry decorators
- Domain UseCase + Room / DataStore (Hilt)
- Exact alarm bildirimleri, Glance widget, JSON SAF yedek (+ PBKDF2/AES-GCM şifreli zarf)
- Opt-in sync: `GatedSyncTransport` + SAF DocumentTree veya WebDAV (Faz N) + WorkManager otomatik sync
- App Functions + Glance widget
- Edge-to-edge (`enableEdgeToEdge` + `adjustResize` + Scaffold insets)
- Adaptive: `NavigationSuiteScaffold` (bar/rail) + geniş ekranda takvim iki panel
- Baseline/Startup Profiles: `:baseline-profile` → `:app:generateBaselineProfile`
- AGP 9.x built-in Kotlin, Compose BOM, KSP, release R8 `optimization` — sürümler `gradle/libs.versions.toml`

## Katmanlar

```
ui/ → domain/ → data/
notification/, widget/, di/
```

UI Room entity görmez. Domain Android framework’e bağlanmaz.

## Rule haritası

| Durum | Rule |
| --- | --- |
| Her sohbet | `google-android-architecture.mdc`, `docs-readme-plan.mdc` |
| `ui/**` | `compose-material3.mdc`, `compose-accessibility.mdc`, `coroutines-ui-events.mdc` |
| `domain/**`, `data/**` | `domain-data-room.mdc` |
| `data/backup/**`, `data/sync/**`, Backup UI | `backup-uri-safety.mdc` |
| `notification/**`, Manifest | `notifications-alarms.mdc` |
| `widget/**` | `glance-widget.mdc` |
| `di/**`, Application, MainActivity | `hilt-di.mdc` |
| İzin / Settings | `permissions-settings-ux.mdc` |
| Gradle / TOML | `gradle-android-versions.mdc` |
| `test/**`, `androidTest/**` | `kotlin-testing.mdc` |

## Yeni özellik kontrol listesi

1. Önce `docs/YASAM_ISLETIM_SISTEMI_PLAN.md`: yeni kind mi, alan mı, ayrı tablo mu? Plan “dışarıda” listesini ihlal etme.
2. Domain model + repository arayüzü (+ UseCase gerekirse)
3. Data impl + mapper; Room ise `version` bump (Migration yazma; destructive) + `BackupFormats.VERSION` bump
4. Entegrasyonlar (Contacts / Calendar / Health / OCR / bulut) = data adaptörü + preferences flag
5. Hilt binding
6. ViewModel state/event; Compose Material 3 + string resource
7. Bildirim / widget / sync yan etkisi varsa mevcut coordinator / transport’ları kullan
8. Domain mantığı için unit test
9. Tamamlanan işi `README.md`’ye yaz; plandan çıkar; `AGENTS.md` durum satırını güncelle (`.cursor/rules/docs-readme-plan.mdc`)

## Yapma

- Compose içinde repository / Dao çağırma
- Version’ı `build.gradle.kts` içine hardcode etme
- kapt ekleme (KSP kullan)
- Glance içinde Compose Material API kullanma
- Yedek / sync için ham `File` yolu yazma (SAF `Uri`)
- Parola / anahtar loglama veya düz metin DataStore’a yazma
- Genel sosyal feed / beğeni grafiği; tam e-posta istemcisi; tam banka agregasyonu
