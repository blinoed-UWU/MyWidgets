# Архитектура MyWidgets (v2.4.0)

MyWidgets спроектирован по принципам облегчённой **Clean Architecture** без тяжёлых DI-фреймворков и сторонних runtime-библиотек, чтобы финальный Release APK (R8 + `isShrinkResources = true`) оставался компактным (~1.5 МБ) и работал на стабильных **120 FPS** от Android 8.0 (API 26) до Android 16 (API 35).

---

## Слои приложения

```mermaid
flowchart TB
    subgraph Presentation["Presentation Layer · Jetpack Compose (Material 3)"]
        MA[MainActivity & Navigation]
        HS[WidgetsHomeScreen]
        PS[PresetStudioDialogs · SettingsDialogs · WidgetPreviewCard]
        SS[ScheduleScreen]
        PY[PythonStudioScreen]
        WC[WidgetConfigureActivity]
        DS[DashboardSnapshot @Immutable]
    end

    subgraph Domain["Domain Layer · Pure Kotlin (JVM Testable)"]
        MD["Models.kt<br/>WidgetKind (27) · WidgetTheme (10) · AppThemeMode (4)<br/>WidgetCornerStyle · EngineRefreshMode · WidgetSizeMode"]
        WSC[WidgetSizeClassifier<br/>2D W×H Engine]
        GNL[GetNextLessonUseCase]
        RPY[RunCustomWidgetScriptUseCase]
        ASC[AsciiShapeRenderer]
        MMF[MonthMatrixFormatter]
        DP[DateParser]
    end

    subgraph Data["Data & Services Layer"]
        WS["WidgetStore<br/>SharedPreferences + JSON v3 Backup/Restore"]
        WC_NET["WeatherClient (Open-Meteo)"]
        SC_NET["ScheduleSyncClient (.ics / Text)"]
        GH["GitHubUpdater (Atomic OTA)"]
        ENG["WidgetEngineService<br/>FGS specialUse"]
        NLS["MoyaShkolaNotificationListener"]
        BOOT["BootReceiver<br/>BOOT / PACKAGE_REPLACED / TIME"]
    end

    subgraph Widgets["AppWidgets Layer · RemoteViews (27 Providers)"]
        BWP[BaseWidgetProvider]
        WTH["WidgetThemeHelper<br/>2D Size + 10 Themes + Corner Radius + LRU Bitmaps"]
        WP["27 AppWidgetProviders<br/>SmartBrief · Water · WorldClock · Breathe · Mood · Goal · Owner ..."]
    end

    Presentation --> Domain
    Presentation --> Data
    Presentation -.->|updateAll| Widgets
    Widgets --> Domain
    Widgets --> Data
    Data --> Domain
    ENG -.->|Live Tick| Widgets
    NLS -.->|Schedule Update| Widgets
    BOOT -.->|Restore & Refresh| Widgets
```

---

## 2D Responsive Widget Engine (`WidgetSizeClassifier` + `WidgetThemeHelper`)

Вместо одномерного порога сжатия (`minW < X || minH < Y`), который ломал широкие однострочные полосы (`4×1`) и узкие колонки (`1×2`, `1×4`), начиная с **v2.1.0** используется независимая 2D-классификация по осям `(widthDp, heightDp)`:

1. **Определение реальных размеров (`WidgetThemeHelper.sizeModeFor`)**:
   - На **Android 12+ (API 31+)** читается `OPTION_APPWIDGET_SIZES` с учётом текущей ориентации экрана.
   - На **Android 8–11 (API 26–30)** и лаунчерах без `SIZES` размеры разрешаются с учётом `Configuration.orientation`:
     - Портрет → `(OPTION_APPWIDGET_MIN_WIDTH, OPTION_APPWIDGET_MAX_HEIGHT)`
     - Ландшафт → `(OPTION_APPWIDGET_MAX_WIDTH, OPTION_APPWIDGET_MIN_HEIGHT)`
2. **Чистая 2D-классификация (`WidgetSizeClassifier.classify`)**:

| Режим (`WidgetLayoutTier`) | Условие `(w, h)` | Типичные сетки | Принцип компоновки |
| :--- | :--- | :--- | :--- |
| `TINY_SQUARE` | `w < 105dp` **и** `h < 95dp` | `1×1` | Компактная плитка: 2–3 главные строки + тап по всей области |
| `WIDE_STRIP` | `w ≥ 105dp` **и** `h < 95dp` | `2×1`, `3×1`, `4×1`, `5×1` | Горизонтальная 2-строчная полоса: сохраняет предмет, кабинет, время, статус, бейдж и прогресс |
| `TALL_COLUMN` | `w < 105dp` **и** `h ≥ 95dp` | `1×2`, `1×3`, `1×4` | Вертикальный стек: заголовок/бейдж → основной контент → детали / список задач |
| `COMPACT_CARD` | `105 ≤ w < 200dp` **и** `95 ≤ h < 175dp` | `2×2` | Сбалансированная карточка с полным набором метаданных и прогрессом |
| `STANDARD_CARD` | `w ≥ 200dp` **и** `95 ≤ h < 175dp` | `3×2`, `4×2` | Полноценная карточка с заголовком, деталями и нижним блоком «Далее» |
| `LARGE_CARD` | `w ≥ 105dp` **и** `h ≥ 175dp` | `2×3`, `4×3`, `4×4` | Расширенный режим: дополнительные строки расписания и чеклиста |

3. **Асимметричные отступы и безопасные фото-фоны**:
   - Отступы подстраиваются раздельно по горизонтали и вертикали (`applyResponsivePadding`).
   - Кастомные фото-фоны и скруглённые подложки кешируются через `LruCache` и масштабируются под реальное соотношение сторон виджета с защитой от `TransactionTooLargeException`.

---

## Совместимость с Android 8.0 – 16 (API 26–35)

- **Foreground Service (`WidgetEngineService`)**: объявлен с `android:foregroundServiceType="specialUse"` и подтипом `live_home_screen_widget_animation_and_schedule_sync`, корректно обрабатывает системный `onTimeout` на Android 15+.
- **Надёжные перерисовки (`BootReceiver`)**: перехватывает `BOOT_COMPLETED`, `QUICKBOOT_POWERON`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` и `LOCALE_CHANGED`.
- **Настройка с рабочего стола (`WidgetConfigureActivity`)**: поддерживает `widgetFeatures="reconfigurable|configuration_optional"` для переключения тем и пресетов без удаления виджета.
- **Энергоэффективность**: часы (`TextClock`) и таймер (`Chronometer`) работают на нативных системных компонентах без ежесекундных WakeLock'ов; фоновый движок запускается только при необходимости.
- **Интерактивный сайт (`site/`)**: автономный статический сайт с WebGL 2.0-шейдером Liquid Glass, песочницей всех 27 виджетов × 10 тем × 5 размеров, живым поиском, симулятором приложения (включая OLED-тему, редактор «Обо мне» и JSON v3) и галереей с Lightbox, публикуемый через `.github/workflows/pages.yml`.
- **Атомарное OTA-обновление (`GitHubUpdater`)**: загружает APK в `.tmp` (с плавным прогрессом даже без `Content-Length`), проверяет минимальный размер, ZIP-сигнатуру `PK` и совпадение `packageName` через `PackageManager` перед передачей в установщик через `FileProvider`.
