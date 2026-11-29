# Иллюстрации CatCo Atlas

Рабочие ассеты для шести экранов взяты из [референсов Genesis](../concepts/catco-atlas/genesis).

| Исходник | Фрагменты |
| --- | --- |
| [Главная](../concepts/catco-atlas/genesis/main-screen.png) | Сцена профессора, карточка повторения, календарь, кубок, монета и иллюстрации быстрых действий |
| [Библиотека](../concepts/catco-atlas/genesis/library.png) | Сцена, титульная плашка, три обложки, значки добавления и импорта |
| [Общий словарь](../concepts/catco-atlas/genesis/words.png) | Сцена, титульная плашка и десять иллюстраций слов |
| [Школьный словарь](../concepts/catco-atlas/genesis/school-words.png) | Сцена, титульная плашка и иллюстрация пустого словаря |
| [Мой словарь](../concepts/catco-atlas/genesis/personal-words.png) | Сцена с раскрытой книгой, значки озвучки и сохранения |
| [Практика](../concepts/catco-atlas/genesis/practice.png) | Сцена, титульная плашка, стопка книг, иллюстрации четырёх режимов и верхний край панели вкладок |

[Скрипт подготовки](../../tools/build_atlas_art.py) фиксирует границы слоёв, области ретуши надписей и системных пиктограмм, маски и параметры WebP. Compose размещает поверх ассетов локализованные заголовки, данные и интерактивные элементы. Готовые файлы находятся в [drawable-nodpi](../../android/app/src/main/res/drawable-nodpi), сборке APK достаточно этих файлов. Для воспроизведения ассетов установите Pillow 13.0.0 и запустите `python tools/build_atlas_art.py`.

## Предыдущие версии иллюстраций

Три полноформатные иллюстрации ниже были созданы встроенным ImageGen по [референсам атласа](../concepts/catco-atlas/README.md) и конвертированы в WebP шириной 1080 пикселей с качеством 88 через `vips thumbnail`.

### Главная

[atlas_home.webp](../../android/app/src/main/res/drawable-nodpi/atlas_home.webp) использует утверждённую главную и образ профессора из «Практики».

> Use case illustration-story. Create a single wide landscape 3:2 reusable app header illustration for CatCo. Images 1 and 2 are character and visual-style references only. Closely match the approved first artwork: ginger striped professor cat in burgundy top hat with olive ribbon, olive bow tie and gold pince-nez, reading at a desk beside the arched London window, soft amber brass lamp on left, plum curtains and quiet sleeping grey kitten on right. Rich carved wood, fabric and sculpted illustration, elegant cozy storybook atmosphere. Fit professor, hat and sleeping kitten inside central 65 percent of image height for a wide mobile crop. Shadowed edges. Full bleed illustration with absolutely no UI, lettering, numbers, speech balloons, watermark, logos, buttons or cards.

### Библиотека

[atlas_library.webp](../../android/app/src/main/res/drawable-nodpi/atlas_library.webp) использует утверждённый макет библиотеки.

> Use case stylized-concept. A wide landscape 3:2 illustration for a CatCo mobile dictionary screen header, reference image is for character identity and style only. Ginger professor cat in burgundy top hat with olive ribbon, olive bow tie and gold pince-nez, peering over an old leather book and holding a brass magnifying glass to the side, warmly lit cherry wood library desk, fine paper, plummy curtains and soft window at right. Match the warm detailed tactile sculpted storybook illustration in the reference. Professor centred, keep hat and visible paws in the centre 75% of the frame to allow a wide header crop. Full bleed art with absolutely no letters, no UI, no buttons, no typography, no graphics overlay.

### Практика

[atlas_practice.webp](../../android/app/src/main/res/drawable-nodpi/atlas_practice.webp) использует макет «Практика».

> Use case illustration-story. A wide landscape 3:2 reusable header illustration for CatCo Practice, style and character reference attached. The familiar ginger striped bespectacled cat professor with burgundy top hat with olive band, gold pince-nez and olive bow tie writes in an open cream lesson notebook with a quill at a dark cherry writing desk, tiny brass inkwell, soft amber desk lamp and London window, warm tactile sculpted storybook rendering rich in wood and plum. Frame head, notebook and quill centrally for wide mobile crop. Full bleed image. No letters, no interface or graphics overlays, no logo, no writing that is readable.
