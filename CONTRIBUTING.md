# Участие в разработке MyWidgets (Contributing Guide)

Спасибо за интерес к **MyWidgets**! Мы рады баг-репортам, идеям новых минималистичных виджетов и Pull Request'ам.

---

## Быстрый старт и локальная сборка

### Требования
- **JDK 17 или JDK 21** (рекомендуется Temurin 21, как в GitHub Actions CI)
- **Android SDK 35** (`compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`)
- **Gradle Wrapper** (в репозитории уже настроен Gradle `8.11.1`, AGP `8.7.3`, Kotlin `2.0.21`)

### Сборка и запуск тестов
```bash
git clone https://github.com/blinoed-UWU/MyWidgets.git
cd MyWidgets

# Все unit-тесты (Debug + Release) и сборка APK
./gradlew testDebugUnitTest testReleaseUnitTest assembleDebug assembleRelease
```

Убедитесь, что переменные `JAVA_HOME` и `ANDROID_HOME` (или `local.properties` с `sdk.dir=...`) указывают на ваши установленные JDK и Android SDK.

---

## Архитектурные правила проекта

MyWidgets придерживается лёгкой **Clean Architecture** без тяжёлых DI-фреймворков (Release APK ~1.5 МБ с R8, JSON v3 бэкап):

```text
app/src/main/java/com/mywidgets/app/
├── domain/          # Чистый Kotlin: модели (Models.kt) и use cases (без Android-зависимостей!)
├── data/            # WidgetStore, Open-Meteo WeatherClient, ScheduleSyncClient, GitHubUpdater, Services
├── widgets/         # BaseWidgetProvider, WidgetThemeHelper (2D sizing) и AppWidgetProvider'ы
└── presentation/    # Jetpack Compose Material 3 UI, Preset Studio, Python Studio, WidgetConfigureActivity
```

### Обязательные инварианты перед PR

1. **Чистый Kotlin в `domain/` (и unit-тестах):**
   - Не используйте `org.json` или Android SDK классы в чистых функциях, которые проверяются JVM JUnit тестами (`app/src/test`).
2. **Совместимость с Android 8.0–16 (API 26–35):**
   - Все вызовы API 31+ (`OPTION_APPWIDGET_SIZES`, `setColorStateList` и др.), API 33+ и API 34+ (`FOREGROUND_SERVICE_SPECIAL_USE`) должны быть защищены проверкой `Build.VERSION.SDK_INT`.
   - Не используйте `AlarmManager.setExact` (запрещено без спецразрешения на Android 14+).
3. **2D-адаптация всех виджетов (`WidgetThemeHelper`):**
   - Каждый новый или изменённый виджет должен корректно отображаться во всех формах сетки: `1×1` (`TINY_SQUARE`), `2×1`/`3×1`/`4×1` (`WIDE_STRIP`), `1×2`/`1×3`/`1×4` (`TALL_COLUMN`), `2×2` (`COMPACT_CARD`), `4×2` (`STANDARD_CARD`) и `4×3+` (`LARGE_CARD`).
   - Никогда не скрывайте ключевые данные на широких `×1` полосах или высоких `1×` колонках.
   - Привязывайте клик открытия приложения (`openPi`) к корневому контейнеру `R.id.widget_root`, чтобы не оставалось «мёртвых» областей.
4. **10 тем виджетов, 4 темы приложения (вкл. OLED) + 120 FPS:**
   - Никаких захардкоженных тёмных цветов в Compose UI — используйте `MaterialTheme.colorScheme` и следите за контрастом WCAG AA.
   - Никакого синхронного дискового I/O, декодирования `Bitmap` или IPC на главном потоке во время скролла `LazyGrid` / `LazyColumn`.
   - Все интерактивные элементы в приложении — не менее `48dp` по площади касания.
5. **Подпись Release APK (OTA-совместимость):**
   - **Не изменяйте** `signingConfig = signingConfigs.getByName("debug")` в `app/build.gradle.kts` — пользователи обновляются поверх версий `v1.3.1+` через встроенный GitHub OTA-апдейтер.

---

## Соглашение по коммитам и PR

Мы используем [Conventional Commits](https://www.conventionalcommits.org/):

- `feat:` — новый виджет или функция
- `fix:` — исправление бага
- `perf:` — оптимизация рендера, памяти или размера APK
- `refactor:` — улучшение структуры кода без изменения поведения
- `docs:` — обновление `README.md`, `CHANGELOG.md`, `docs/**`
- `ci:` — изменения в `.github/workflows/**`

### Процесс подачи Pull Request
1. Создайте форк и ветку от `main` (`git checkout -b feat/my-widget`).
2. Добавьте или обновите unit-тесты в `app/src/test/`.
3. Прогоните локально:
   ```bash
   ./gradlew testDebugUnitTest testReleaseUnitTest assembleDebug assembleRelease
   ```
4. Заполните шаблон PR и приложите скриншоты Светлой и Тёмной темы, если менялся интерфейс или виджеты.
