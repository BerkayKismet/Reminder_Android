# Compose ve navigasyon

- Navigation 3, `Navigator` ve SaveableState + ViewModelStore entry decorator’larıyla Bugün, Plan, Alanlar ve Daha fazla sekmelerinin geri yığınlarını ayrı tutar.

## UDF + MVVM (`ui/`)

- Route, ilgili ViewModel’i veya üst navigasyon akışının sağladığı state ve aksiyonları kullanır. Yeniden kullanılabilir composable’lara state ve callback geçir.
- ViewModel ekran durumunu `StateFlow` ile sunar. Görev akışında `TaskUiState` ve `stateIn` + `WhileSubscribed(5_000)` düzenini koru. Flow’ları `collectAsStateWithLifecycle()` ile topla.
- Görev aksiyonlarını sealed `TaskUserAction` ile `viewModel.onAction(...)` üzerinden işle. Repository erişimini ViewModel veya UseCase üzerinden yap.
- Görev yazmalarını `launchWrite` ile çalıştır. Yakalanmayan hatayı `guardTaskWrite` kullanıcı mesajına çevirir. Yazma katmanında `runCatching` yerine iptali yeniden fırlatan `runCatchingCancellable` kullan. Geri alma kaydını yalnız yazma başarılı olunca sil.
- Snackbar mesajını state içinde sealed `TaskUserMessage` olarak tut. UI, `uiState.userMessage` değerini `LaunchedEffect` ile işler ve `stringResource` ile yerelleştirir. Gösterimden sonra `TaskUserAction.UserMessageShown` ile `userMessage` değerini temizle.
- Uzun işleri `viewModelScope.launch` ile başlat. ViewModel’e `Context` veya `Resources` koyma. Filtre ve dropdown gibi geçici UI durumları Compose `remember` ile kalabilir.

## Compose + Material 3 (`ui/`)

- Renk, tipografi, şekil: `ui/theme` — hardcoded renk / font ekleme. Palet mavi-beyaz ağırlıklıdır (koyu temada lacivert).
- Material 3: `MaterialTheme`, `Scaffold`, `TopAppBar`, `FloatingActionButton`, dialogs.
- Edge-to-edge: `enableEdgeToEdge()` + Manifest `windowSoftInputMode=adjustResize`.
- Listelerde Scaffold `innerPadding` değerini `contentPadding` ve `consumeWindowInsets` ile uygula. Klavye gerektiğinde IME insets’ini ele al ve iç içe bileşenlerde aynı inset’i iki kez uygulamaktan kaçın.
- Üst düzey sekmeler: `NavigationSuiteScaffold` (telefon bar / tablet rail). Özel `HomeTabSelector` geri getirme.
- Her ekranın tek bir ana amacı olsun. Satırda en fazla bir ikincil düğme göster, diğer işlemleri ⋮ menüsüne koy. Bugün’de ikincil bölümler için `TodayCollapsibleCard` kullan. Yeni araçları ilgili alan veya mevcut akış içinden aç. Dosya ekleme işlemini ilgili formda sun.
- Geniş pencere: takvim + görev listesi yan yana (`currentWindowAdaptiveInfo`).
- Config change: `rememberSaveable`; scroll: `rememberLazyListState`.
- Startup: ana içerikte `ReportDrawn` / `ReportDrawnWhen`.
- Tema: `ThemeMode` + DataStore; yeni tema baypas’ı yazma.
- Ekranları `ui/screens`, yeniden kullanılabilir parçaları `ui/components` altında tut.

## Erişilebilirlik (`ui/`)

- Etkileşimli ikon: `contentDescription = stringResource(...)`. Dekoratif: `null`.
- Hardcoded TR/EN yerine `res/values/strings.xml`.
- Etkileşimli öğelerde en az `48.dp` dokunma hedefi sağla. Standart bileşenlerin erişilebilirlik semantiğini koru ve yalnızca gerektiğinde tamamla.

## Kod giriş noktaları

- Ana navigasyon `ui/navigation/ReminderNavHost`. Bugün ve Plan için `ui/screens/MainScreen` ile `ui/TaskViewModel` üzerinden başla.
- `ReminderNavHost` navigasyon durumunu, iskeleti ve ortak bağlantıları kurar. `entry` tanımları `PlanEntries`, `EditorEntries`, `CatalogEntries`, `FinanceEntries`, `SettingsEntries` ve `FocusEntries` içindedir. Kısayol ve editör rota etkileri `NavHostEffects` dosyasındadır.
- `TaskViewModel` eylemleri yönlendirir ve `uiState` değerini birleştirir. Akışların state’i ve işlemleri `ui/` altındaki sınıflardadır: `TaskPlanState`, `TaskReminderController`, `LifeReviewController`, `WeeklyDistributionController`, `DayRecoveryController`, `TaskEditorController`, `TaskSelectionController`. Yazma sonuçları `applyWriteOutcome` üzerinden geçer. Yazma işlemleri `TaskWrites` (tek görev), `HabitWrites`, `AttachmentWrites` ve `BulkTaskWrites` sınıflarındadır; silme geri alma kaydının tek sahibi `TaskUndoStore`'dur.
- Bugün, Plan ve Alanlar ekranı `ui/screens/HomeScreen`; diyaloglar `HomeDialogs`, üst çubuk ve FAB `HomeChrome`, sekme içerikleri `HomeTabContent` dosyasındadır.
- Projeler `ui/catalog/CatalogViewModel`, günlük `ui/journal/JournalViewModel`, ayarlar `ui/settings/SettingsViewModel`.

Genel çalışma kuralları için [AGENTS.md](../AGENTS.md) dosyasına bak.
