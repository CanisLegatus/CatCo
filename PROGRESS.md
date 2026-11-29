# Прогресс CatCo

## v0.1.0 · Genesis

- Compose-приложение с общим, персональным и школьным словарями, поиском по английскому и русскому, категориями, ручным добавлением и импортом JSON.
- В поставке 13 110 записей по лемме и части речи, 11 067 уникальных лемм. Все записи имеют русский перевод, британскую IPA и хотя бы одну категорию. Тематика, совпадения источников и контрольные суммы приведены в [отчёте](data/dictionary-report.json).
- Карточки, объективная проверка перевода и написания, интервалы FSRS-6, история ответов и накопление кото-монет. [Правила обучения](LEARNING.md) и [экономики](ECONOMY.md).
- Пустая встроенная сцена Godot. Один экземпляр движка в пределах навигации приложения. Посещение сохраняется после подтверждения от GDScript. [Архитектура](ARCHITECTURE.md).
- Подписанный ARM64 APK для Android 11 и новее, 95 222 824 байт. Контрольная сумма и APK доступны в [релизе](https://github.com/CanisLegatus/CatCo/releases/tag/v0.1.0).

## Проверки

- Gradle собрал debug и release. Прошли два теста JUnit и `lintDebug`. Lint оставил предупреждения, в том числе о версиях зависимостей, портретной ориентации и составе ABI.
- На эмуляторе AOSP Android 11 x86_64 с 4 ГБ памяти прошли три инструментальных теста. Проверены двуязычный FTS-поиск, IPA, пустой школьный словарь, импорт и дубликаты, FSRS, стартовый баланс и награды, транзакционная защита от параллельных повторов и миграция Room 1→2.
- На том же эмуляторе пройдены 100 переключений, получено 100 подтверждений от одного экземпляра Godot и сохранено 50 посещений. От запроса Kotlin до подтверждения сцены медиана составила 8 мс, p95 — 26 мс, максимум — 54 мс. Замер охватывает обмен мостом. PSS процесса составил примерно 160 МиБ перед нагрузкой и 167 МиБ после неё.
- В режиме полёта через интерфейс проверены выбор офлайн-голоса eSpeak en-GB, запуск произношения, карточка слова, добавление в личный словарь и сохранение записи после перезапуска процесса.
- У финального ARM64 APK проверены подпись APK Signature Scheme v3, выравнивание и SHA-256 встроенного словаря. Установка и запуск проверены на x86_64 debug-варианте. Проверка на физическом ARM64-устройстве остаётся открытой.

## v0.1.1 · Genesis · Toy Blocks

- Концепт №2 перенесён на главную, словарь, категории, занятие, прогресс, настройки и экран кошачьего мира. В словаре и занятиях слова отображаются текстом. Шесть иллюстрированных плиток открывают существующие категории, остальные доступны через поиск и список.
- В прогрессе отображаются правильные ответы за семь календарных дней по местному времени. График использует записи Room за весь этот период.
- Встроенный ImageGen использован для маскота, заставок, категорий, монеты, adaptive icon и баннера. [Исходники и промпты](docs/art/toy-blocks/PROMPTS.md).

### Проверки Toy Blocks

Linux x86_64, OpenJDK 17.0.21.1, Gradle 8.10.2, Android SDK Platform 35 и Build Tools 35.0.0. Для визуальной проверки и инструментальных тестов использовался `catco-api30` (AOSP Android 11, x86_64, SwiftShader, 2 ГБ ОЗУ, 393 × 852 при 160 dpi).

```bash
ANDROID_HOME=/opt/android-sdk ./gradlew --no-daemon --max-workers=2 \
  -Dorg.gradle.jvmargs=-Xmx1400m -Pkotlin.compiler.execution.strategy=in-process \
  :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:assembleDebugAndroidTest
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.catco.app.test/androidx.test.runner.AndroidJUnitRunner
```

- Собраны APK debug с отладочной подписью и unsigned release для ARM64. Прошли два теста JUnit и `lintDebug`. Lint сообщил предупреждения об обновлениях зависимостей, ориентации, ABI, резервном копировании и конфигурации launcher icon.
- Прошли три инструментальных теста. Диапазон недельного графика исключает неправильные ответы и записи за границами диапазона. При 100 переключениях между главной и миром сохранился один экземпляр Godot. Визиты записаны в Room.
- Через `adb shell uiautomator dump` и `adb shell input` проверены семь экранов, шесть плиток категорий, доступ к школьному словарю и импорту, источники словаря, кнопки озвучки в списке и отправка выбранного ответа. Правильный ответ появился на недельном графике. Для кадров использован `adb exec-out screencap -p`.
- Установка и запуск обновления проверены на x86_64 debug. ARM64 release собран локально. Проверка обновления на физическом ARM64-устройстве остаётся открытой.

### Релизный APK v0.1.1

- Пакет `com.catco.app`, `versionCode=2`, `minSdk=30`, ARM64. APK подписан локальным ключом CatCo по схеме v3. SHA-256 сертификатов опубликованного v0.1.0 и нового APK совпадает. При проверке встроенный словарь совпал с SHA-256 в отчёте словаря.
- На AOSP Android 11 x86_64 установили debug v0.1.1 поверх debug v0.1.0 командой `adb install -r`. До и после запуска сравнили строки Room в таблицах словаря, карточек, ответов, настроек и транзакций. Инструментальные тесты повторно прошли на v0.1.1.
- Подписанный APK, скриншоты и контрольные суммы опубликованы в [GitHub Releases](https://github.com/CanisLegatus/CatCo/releases/tag/v0.1.1). SHA-256 загруженных файлов сверены с локальными. [GitHub Actions для релизного коммита](https://github.com/CanisLegatus/CatCo/actions/runs/46251387380) прошёл.

```bash
zipalign -f -P 16 4 app-release-unsigned.apk aligned.apk
apksigner sign --ks "$CATCO_RELEASE_KEY" --ks-pass "file:$CATCO_RELEASE_PASSWORD_FILE" \
  --v4-signing-enabled false --out CatCo-v0.1.1-arm64.apk aligned.apk
apksigner verify --print-certs CatCo-v0.1.0-arm64.apk
apksigner verify --verbose --print-certs CatCo-v0.1.1-arm64.apk
zipalign -c -P 16 4 CatCo-v0.1.1-arm64.apk
apkanalyzer manifest min-sdk CatCo-v0.1.1-arm64.apk
sha256sum -c SHA256SUMS.txt
```

## Genesis · Расширение словаря

- В рабочую сборку включены 63 675 записей по лемме и части речи, 59 420 уникальных лемм и выражений. В базе есть все 113 слов из списка базовой лексики, включая `sun` /sʌn/ «солнце». У 35 076 записей отсутствует IPA, при этом доступны перевод и поиск. [Отчёт словаря](data/dictionary-report.json)
- Снимок Room обновлён с версии 1 до 2. Проверка SQLite подтвердила целостность базы, контрольную сумму, наличие всех прежних идентификаторов и покрытие базовой лексики. В поиске обычное `sun` отображается перед вариантом `Sun`.
- На эмуляторе `catco-api30` (Android 11, x86_64) через `adb install -r` обновлена установленная debug-сборка v0.1.1. После запуска словарь заменился на новый, содержимое шести таблиц пользовательской базы совпало до и после обновления.
- Собраны debug и unsigned ARM64 release APK. Контрольная сумма словаря в обоих APK совпала с отчётом. Прошли два теста JUnit, `lintDebug` с 16 предупреждениями и четыре инструментальных теста, включая поиск `sun`, импорт с выбором точного регистра и замену словаря версии 1.

Среда проверок — Linux x86_64, Python 3.14.10, OpenJDK 17.0.21.1, Gradle 8.10.2, Android SDK Platform 35. Словарь собран из локальных снимков с контрольными суммами из [инструкции](DICTIONARY.md#воспроизводимая-сборка).

```bash
ANDROID_HOME=/opt/android-sdk ./gradlew --no-daemon --max-workers=2 \
  -Dorg.gradle.jvmargs=-Xmx1400m -Pkotlin.compiler.execution.strategy=in-process \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:testDebugUnitTest :app:lintDebug
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.catco.app.test/androidx.test.runner.AndroidJUnitRunner
```

## Документация глобального плана

Интегрировано дополнение №1. В дорожной карте появились отдельные релизы для математики, 23 игр клуба, семи модулей Personal Development и эндгейма с несколькими питомцами. Генеральный план и профильные документы описывают учебные модули, приоритеты, награды, приватность и границы Kotlin и Godot. Перспективные направления перечислены в [BACKLOG.md](BACKLOG.md).

Обновление касается документации. Текущая итерация — Genesis. Для запуска следующей итерации требуется решение владельца. [Дорожная карта](ROADMAP.md)

Проверены локальные ссылки и якоря изменённых документов, покрытие каталога игр и личных модулей в дорожной карте и совпадение требований Genesis с предыдущей редакцией. `git diff --check` прошёл.

## Визуальный атлас CatCo

В [атласе](docs/concepts/catco-atlas/README.md) зафиксированы дизайн-система из трёх утверждённых изображений, реестр экранов глобальной версии, состояния и промпты ImageGen. Реестр содержит фактические статусы изображений. Макеты «Практика», «Школьный словарь» и «Мой словарь» сохранены после визуальной проверки. Проверены уникальность идентификаторов, соответствие ожидающих экранов промптам и существование целей локальных ссылок в атласе. Для семи пар основных цветов рассчитан контраст на сплошных поверхностях. Минимальное значение составило 5,34:1. Концепты будущих итераций относятся к дизайнерской проработке. Статус Genesis определяется генеральным планом.

Среда проверки документации и изображений — Linux x86_64, Python 3.14.10 и встроенный ImageGen. Формат PNG проверен командой `file`, сохранность трёх эталонов — сравнением выводов `sha256sum docs/concepts/user-concept/*.png` до и после. `git diff --check` прошёл.

### Покрытие Genesis и Academia макетами

Сверены [реестр экранов](docs/concepts/catco-atlas/screens.md), PNG, §§ 29–30 генерального плана и приёмка v0.2 в дорожной карте. Genesis — 25 поверхностей, из них три эталона, три PNG на ревью и 19 ожидают макетов. Academia — 16 поверхностей, все ожидают макетов. Для Academia также нужны состояния выбора языка и примеры русского, английского и смешанного интерфейса на общих экранах. Для Genesis требуются адаптация главной под доступные функции и состояние школьного словаря после добавления или импорта слов.

Сверка выполнена на Linux x86_64. Скрипт на Python 3.14.10 посчитал статусы, проверил ссылки на шесть PNG и наличие промптов для всех 35 ожидающих поверхностей. Формат PNG проверен командой `file`, изображения просмотрены на контактном листе из `vips thumbnail` и `vips arrayjoin`. `git diff --check` прошёл.

## v0.2.0 · Academia

- Экраны Compose используют палитру и композицию CatCo Atlas. На главной реализованы повторение, дневная цель, быстрые маршруты и вход в кошелёк. Библиотека ведёт к трём словарям и поиску. [Иллюстрации и промпты](docs/art/atlas.md)
- Реализованы три офлайн-урока, аудирование, диктант, грамматика, синонимы и антонимы, сборка предложений и смешанный экзамен. APK содержит 24 британских аудиофрагмента. Общий словарь содержит 63 675 записей.
- Учебные попытки сохраняются по навыкам. Ошибки доступны в истории, повторной практике и тематических рекомендациях. Школьный словарь и учебные настройки защищены PIN. Доступны русский, английский и смешанный интерфейс.
- При обновлении на Android 11 сравнили строки прежних таблиц `SavedWord`, `CardState`, `Attempt`, `CoinTransaction`, `PlayerSettings` и `WorldVisit`. Миграция Room с версии 2 на 3 сохранила данные.
- Прошли два теста JUnit и три инструментальных теста `DataIntegrationTest`. Они проверили словарь, импорт, замену снимка базы, защиту от повторного начисления и миграцию с первой схемы.
- На эмуляторе `catco-api30` с включённым авиарежимом создан PIN, открыт школьный словарь и пройдены первые шаги урока со встроенным звуком.
- В авиарежиме запущено воспроизведение диктанта. Ошибочный ответ сохранился в истории навыка, переключение языка обновило настройки, неверный PIN отклонён.
- Системный возврат проверен из занятия и экрана мира. Лог `CatCoWorld` подтвердил один экземпляр сцены при входе и выходе.
- APK `com.catco.app` имеет `versionCode=3`, `minSdk=30`, ABI ARM64 и размер 104 957 865 байт. `apksigner verify --verbose --print-certs` и `zipalign -c -P 16 4` прошли. Сертификат совпал с сертификатом опубликованного APK v0.1.1 в блоке подписи. Проверены SHA-256 APK и встроенного словаря, наличие 24 MP3 и библиотеки Godot для ARM64.

Среда — Linux x86_64, OpenJDK 17.0.21.1, Gradle 8.10.2, Android SDK Platform и Build Tools 35, эмулятор Android 11 x86_64.

```bash
ANDROID_HOME=/opt/android-sdk ./gradlew --no-daemon --max-workers=2 \
  -Dorg.gradle.jvmargs=-Xmx1400m -Pkotlin.compiler.execution.strategy=in-process \
  :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:testDebugUnitTest
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r -e class com.catco.app.DataIntegrationTest \
  com.catco.app.test/androidx.test.runner.AndroidJUnitRunner
```

### Публикация APK

Подписанный APK и `SHA256SUMS.txt` опубликованы в [GitHub Releases](https://github.com/CanisLegatus/CatCo/releases/tag/v0.2.0). Сверили размер файла и SHA-256 загруженного APK по полю `digest` GitHub. Релиз привязан к тегу `v0.2.0`.

```bash
gh release upload v0.2.0 -R CanisLegatus/CatCo CatCo-v0.2.0-arm64.apk
gh api repos/CanisLegatus/CatCo/releases/462406951 --jq '.assets[] | {name, size, digest}'
gh release view v0.2.0 -R CanisLegatus/CatCo --json isDraft,tagName,assets
```

## v0.2 Academia · Графика CatCo Atlas

- Переработаны главная, библиотека, общий, школьный и личный словари, а также меню практики. В Compose используются 38 отдельных WebP из шести референсов Genesis. Иллюстрации, обложки, плашки и орнамент взяты из исходных PNG. Названия, данные, состояния и кнопки отрисовываются приложением. [Происхождение ассетов и воспроизведение](docs/art/atlas.md)
- Главная показывает фактические баланс, задания и прогресс. В плитке из концепта с костюмами доступен кошелёк Academia. Словари и практика используют существующие данные и сценарии v0.2. Изображения слов применяются только к соответствующим словам. Поиск, действия в списках, запуск карточек и PIN подключены к прежним обработчикам. Godot сохраняет сцену при навигации.
- На Android 11 x86_64 проверены переходы на главной, баланс, обложки словарей, поиск `autumn`, открытие записи и фильтры личного словаря, запуск карточек и раскрытие перевода. В отдельном профиле создан родительский PIN, проверено отклонение неверного PIN и открытие школьного словаря. Из пустого состояния открываются форма добавления слова и системный выбор файла JSON.
- Скриншоты шести экранов сверены с референсами при 320×640 dp. При 412×824 dp и масштабе шрифта 130% отдельно проверены главная, заголовки и навигация по словарям на английском, а также возврат на русский интерфейс. Сохранён лист сравнения в `android/app/build/outputs/atlas-review/reference-comparison.jpg`.
- Собраны APK debug и unsigned ARM64 release. Прошли два JVM-теста, четыре инструментальных теста и `lintDebug` с 25 предупреждениями. Тест со 100 переключениями подтвердил сохранение экземпляров сцены и движка Godot. Физическое ARM64-устройство в этой проверке не участвовало.

Среда — Arch Linux x86_64, OpenJDK 17.0.21.1, Gradle 8.10.2, Android SDK Platform 35 и Build Tools 35, Pillow 13.0.0, эмулятор 37.3.10.0 с AOSP API 30 x86_64, плотность 160 dpi.

```bash
python tools/build_atlas_art.py
ANDROID_HOME=/opt/android-sdk ./gradlew --offline --max-workers=2 \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
/opt/android-sdk/emulator/emulator @catco-api30 -read-only -no-window -no-audio \
  -no-snapshot-save -gpu swiftshader_indirect
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.catco.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am start -W -n com.catco.app/.MainActivity
adb shell uiautomator dump /data/local/tmp/catco-check.xml
adb exec-out screencap -p > screen-320.png
adb shell wm size 412x824
adb shell settings --user 0 put system font_scale 1.3
adb exec-out screencap -p > screen-412.png
adb shell wm size reset
adb shell settings --user 0 delete system font_scale
git diff --check
```

### Релиз v0.2.1

- Собран APK `com.catco.app`, `versionCode=4`, `minSdk=30`, ARM64. Выполнены два JVM-теста FSRS. Подпись проверена, SHA-256 сертификата совпадает с APK v0.2.0. Также проверены выравнивание APK и контрольная сумма.
- Среда быстрой сборки — Arch Linux x86_64, OpenJDK 17.0.21.1, Gradle 8.10.2, Android SDK Platform 35 и Build Tools 35. Проверки интерфейса описаны выше. В этой сборке повторно запущен только набор JVM-тестов.

```bash
ANDROID_HOME=/opt/android-sdk ./gradlew --offline --max-workers=2 :app:assembleRelease :app:testDebugUnitTest
zipalign -f -P 16 4 app-release-unsigned.apk aligned.apk
apksigner sign --ks "$CATCO_RELEASE_KEY" --ks-pass "file:$CATCO_RELEASE_PASSWORD_FILE" \
  --v4-signing-enabled false --out CatCo-v0.2.1-arm64.apk aligned.apk
apksigner verify --verbose --print-certs CatCo-v0.2.1-arm64.apk
apksigner verify --print-certs CatCo-v0.2.0-arm64.apk
zipalign -c -P 16 4 CatCo-v0.2.1-arm64.apk
aapt dump badging CatCo-v0.2.1-arm64.apk
sha256sum -c SHA256SUMS.txt
```
