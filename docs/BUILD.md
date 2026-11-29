# Сборка

Установите JDK 17, Android SDK Platform 35 и Build Tools 35.0.0. Укажите путь к SDK в `ANDROID_HOME` или локальном `local.properties`.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

Для редактирования сцены откройте `godot/world/project.godot` в Godot 4.5.1. Gradle упаковывает ресурсы сцены напрямую.

Для тестов на устройстве или эмуляторе Android 11 и новее:

```bash
./gradlew :app:connectedDebugAndroidTest :app:lintDebug
```

Сборка `./gradlew :app:assembleRelease` создаёт unsigned APK для ARM64. Подпишите его своим постоянным ключом с помощью `apksigner` из Android SDK Build Tools. Официальный подписанный APK опубликован в GitHub Releases. Ключ для официальных обновлений хранится в локальном хранилище пользователя за пределами проекта.

Для озвучки общего словаря установите голос Android English (United Kingdom), поддерживающий офлайн-синтез. Звук уроков, диктантов и аудирования берётся из встроенных файлов. Их можно пересобрать командой `python3 tools/build_academy_audio.py` с eSpeak NG и FFmpeg в `PATH`.

## Будущие нативные движки

При интеграции Stockfish в эту инструкцию добавляются зафиксированные версия NDK, ревизия исходников, параметры сборки ABI и проверки загрузки на целевых устройствах. Исходники и сведения о распространении указываются для соответствующего релиза. Для го параметры появятся после выбора движка. [План интеграции](../ARCHITECTURE.md#нативные-движки-и-ресурсы)
