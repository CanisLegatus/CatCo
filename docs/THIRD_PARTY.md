# Сторонние компоненты

- [Godot Engine 4.5.1](https://github.com/godotengine/godot/tree/4.5.1-stable). Лицензия MIT и перечень встроенных компонентов лежат в [ресурсах APK](../android/app/src/main/assets/licenses/).
- [py-fsrs](https://github.com/open-spaced-repetition/py-fsrs), MIT. Данные о весах и уравнениях приведены в [описании обучения](../LEARNING.md).
- AndroidX, Kotlin и Gradle используют Apache License 2.0. Версии зависимостей зафиксированы в Gradle.
- Словарные данные Wiktionary распространяются под CC BY-SA 4.0. Источники и преобразования описаны в [DICTIONARY.md](../DICTIONARY.md).
- [Маскот, иконка, баннер и миниатюры](art/toy-blocks/PROMPTS.md) созданы встроенным ImageGen для CatCo.
- [Nunito](https://github.com/google/fonts/tree/main/ofl/nunito), SIL Open Font License 1.1. [Лицензия шрифта в APK](../android/app/src/main/assets/licenses/Nunito-OFL.txt).
- Для произношения в общем словаре CatCo использует установленный в Android синтезатор речи. Лицензия речевого движка и голоса определяется их поставщиком.
- Иллюстрации Academia созданы встроенным ImageGen по утверждённым концептам. [Промпты и файлы](art/atlas.md)
- Речь для учебных задач синтезирована из авторских материалов CatCo с помощью [eSpeak NG 1.52.0](https://github.com/espeak-ng/espeak-ng/tree/1.52.0), голос `en-gb`. В APK включены файлы MP3.

## Планируемые компоненты клуба

- Stockfish запланирован для шахмат. При интеграции в список поставки добавляются точная ревизия, лицензия GPLv3, соответствующие исходники вместе с изменениями и сведения для воспроизведения сборки.
- Движок го выбирается после оценки производительности, размера поставки и лицензии. Происхождение и условия распространения фиксируются перед включением в APK.
