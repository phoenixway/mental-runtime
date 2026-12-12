# Mental Runtime — Execution UI v2

Патч до вихідного проєкту v0.1.0 та попереднього execution-ui-patch. Не є повним проєктом або APK.

## Встановлення

1. Збережіть поточні локальні зміни в Git. Розпакуйте ZIP поверх кореня репозиторію.
2. Переконайтеся, що в `dependencies` файла `app/build.gradle.kts` є рядок:
   `implementation("androidx.compose.material:material-icons-extended")`
   Якщо застосовано попередній UI-патч, ця залежність вже є. Не замінюйте Gradle-файл цілком.
3. `git add app/src/main/java/ua/mentalruntime app/build.gradle.kts tests/ui README-ui-update.md`
4. `git commit -m "Refactor execution UI and session navigation"` і `git push`.

Не змінюються applicationId, конфігурація підпису, версії, workflow, Runtime.kt, Store.kt або формат даних.

## Структура

- `MainActivity.kt`: точка входу, edge-to-edge, запуск теми.
- `ui/AppNavigation.kt`: маршрути бібліотек, запуск сесії, експорт.
- `ui/Theme.kt`, `CommonUi.kt`, `GradientAction.kt`, `RuntimeBottomBar.kt`: загальна тема та компоненти.
- `ui/library/`: окремі екрани сесій, протоколів, операцій і їх редактори.
- `ui/session/SessionScreen.kt`: керування вкладками, діями та станом екрана сесії.
- `ui/session/ProtocolHeader.kt`: заголовок протоколу, прогрес і stepper.
- `ui/session/SessionComponents.kt`: картки завдання, промпта й артефакту.
- `ui/session/SessionTabs.kt`: артефакти, шаблон, налаштування та вибір контексту.
- `ui/editor/MarkdownEditorScreen.kt`: повноекранне редагування, меню, панель форматування, підтвердження скасування.
- `ui/editor/MarkdownEditing.kt`: чисті функції форматування.
- `ui/editor/MarkdownPreview.kt`: локальний спрощений Markdown-перегляд.

Це структурні Kotlin-пакети в одному Gradle-модулі `:app`, а не окремі Gradle-модулі. Бібліотечні екрани зберігають функціональність вихідної версії; стилізовано спільну тему та навігацію. Темна тема наближена до макета, світла адаптується до системи.

## Перевірка

Локально виконано оригінальні тести Runtime.kt та 8 сценаріїв MarkdownEditing.kt з перевіркою позиції курсора. Android SDK / Gradle в середовищі підготовки відсутні, тому компіляцію Compose і UI на пристрої не перевірено.

Для локального запуску тесту форматування, якщо доступний kotlinc:

```sh
kotlinc app/src/main/java/ua/mentalruntime/ui/editor/MarkdownEditing.kt tests/ui/MarkdownEditingTest.kt -include-runtime -d /tmp/mr-markdown-tests.jar
java -jar /tmp/mr-markdown-tests.jar
```

## Обмеження

- Завдання сесії, як і раніше, незмінне. Картка розгортає його для читання.
- Шаблон у сесії — знімок на момент створення; бібліотечний шаблон редагується у бібліотеці.
- Перегляд Markdown підтримує базові заголовки, жирний/курсив, списки, цитати й код. Не є повним CommonMark-рендерером (таблиці, посилання та зображення не рендеряться окремо).
- Під час редагування текст зберігається при натисканні «Зберегти», а при скасуванні зі змінами потрібне підтвердження. Артефакт затверджується окремою дією.
- Реальний UI може відрізнятися від скріншота за шрифтами, висотами та системними відступами.
