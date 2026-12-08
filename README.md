# Текстовий редактор

Настільний текстовий редактор на Java (Swing) з автоматичним розпізнаванням кодування файлів, макросами, сніппетами, підказками, закладками, переходом на рядок і сторінку та підсвічуванням синтаксису Java. Курсовий проєкт з дисципліни «Технології розроблення програмного забезпечення».

## Можливості

* **Кодування:** автовизначення кодування під час відкриття (UTF-8, UTF-16 з BOM і без, Windows-1251, ISO-8859-1), примусове перечитування у вибраному кодуванні, безпечне збереження (якщо символ неможливо подати в кодуванні, файл не змінюється).
* **Редагування:** вставка, видалення, багаторівневе скасування й повторення (Undo / Redo).
* **Підсвічування синтаксису Java:** ключові слова, коментарі, рядки, числа.
* **Макроси:** запис послідовності дій, збереження в MySQL (JSON), відтворення як одна операція, яку скасовує один Undo.
* **Сніппети та підказки:** розгортання скорочення (`psvm`, `sout`, `fori`) у шаблон, список скорочень за префіксом.
* **Закладки:** додавання, видалення, перехід зі списку (існують на час роботи з документом).
* **Навігація:** перехід на рядок і на сторінку (20 рядків на сторінку).
* **Рядок стану:** ім'я файлу, кодування, кількість рядків і символів.

Гарячі клавіші: `Ctrl+Z` / `Ctrl+Y` – скасувати / повторити, `Ctrl+G` – перейти до рядка, `Ctrl+B` – закладка, `Ctrl+J` – розгорнути сніппет, `Ctrl+K` – підказки.

---

## Для користувача

### Що потрібно

* Windows, Linux або macOS.
* Java 25 або новіша (не потрібна, якщо використовуєте інсталятор із вбудованою Java).
* Сервер MySQL 8 – лише для сніппетів, підказок і макросів. Відкриття, редагування й збереження файлів працюють і без нього.

### Запуск

* **Інсталятор (`TextEditor-1.0.0.exe`):** запустіть, пройдіть майстер встановлення й відкрийте «Текстовий редактор» з меню «Пуск» або з ярлика.
* **JAR-файл:** `java -jar text-editor.jar` (на Windows – також подвійним кліком).

### База даних для сніппетів і макросів

Базу `text_editor` і таблиці створювати вручну не потрібно: вони створюються автоматично під час першого використання сніппетів чи макросів. Достатньо запущеного сервера MySQL. Найшвидший спосіб, якщо встановлено Docker:

```
docker run -d --name editor-db -e MYSQL_ROOT_PASSWORD=admin -p 3306:3306 mysql:8
```

За замовчуванням редактор підключається до `jdbc:mysql://localhost:3306/text_editor` від імені користувача `root`. Інші параметри задаються змінними середовища:

| Змінна | Призначення |
|---|---|
| `DB_URL` | JDBC-адреса бази |
| `DB_USER` | користувач |
| `DB_PASSWORD` | пароль |

### Якщо щось не працює

* Повідомлення про помилку підключення означає, що сервер MySQL недоступний або параметри підключення не збігаються. Роботу з файлами це не блокує.
* Файл не відкривається як текст, якщо він бінарний; поточний документ при цьому не змінюється.

---

## Для розробника

### Архітектура

Рівнева архітектура з сервісно-орієнтованим середнім шаром. Залежності спрямовані згори вниз, єдина точка входу до логіки для інтерфейсу – фасад `TextEditorApp`.

| Рівень | Класи |
|---|---|
| Подання | `Main`, `EditorWindow` |
| Застосунок (фасад) | `TextEditorApp` |
| Предметна логіка | `TextDocument`, `DocumentObserver`, `StatusBar`, `BookmarkManager`, `Command`, `InsertTextCommand`, `DeleteTextCommand`, `MacroCommand`, `CommandManager` |
| Сервіси | `EncodingService`, `EncodingStrategy`, `Utf8Strategy`, `Utf16Strategy`, `Win1251Strategy`, `Iso88591Strategy`, `SyntaxHighlightService`, `AbstractSyntaxParser`, `JavaSyntaxParser`, `TokenStyleFactory` |
| Доступ до даних | `MySQLConnection`, `SnippetRepository`, `MacroRepository` |

Увесь код розміщено в одному пакеті `com.example`; рівні – логічне групування, яке підтримується правилом залежностей.

### Патерни проєктування та проблеми, які вони розв'язують

| Проблема | Патерн | Класи |
|---|---|---|
| Різні способи визначити кодування; нові додавати без зміни наявного коду | Strategy | `EncodingService`, `EncodingStrategy` та його реалізації |
| Усі зміни тексту мають скасовуватися, повторюватися й записуватися в макроси; сніппет скасовується одним кроком | Command (+ Composite) | `Command`, `InsertTextCommand`, `DeleteTextCommand`, `MacroCommand`, `CommandManager` |
| Рядок стану й закладки мають реагувати на зміни тексту без залежності документа від них | Observer | `TextDocument`, `DocumentObserver`, `StatusBar`, `BookmarkManager` |
| Однаковий порядок лексичного аналізу для будь-якої мови | Template Method | `AbstractSyntaxParser`, `JavaSyntaxParser` |
| Тисячі лексем одного типу не повинні мати власних об'єктів стилю | Flyweight | `TokenStyleFactory` (`TokenStyle`) |
| Інтерфейс не має залежати від сервісів і SQL | SOA, Facade, Repository | `TextEditorApp`, сервіси, `SnippetRepository`, `MacroRepository` |

### Як розширювати

* **Нове кодування:** клас, що реалізує `EncodingStrategy`, і додавання його до списку стратегій `EncodingService`.
* **Нова мова підсвічування:** нащадок `AbstractSyntaxParser`, який перевизначає `tokenize()`.
* **Нова дія користувача:** команда (нащадок `Command`) або метод сервісу, відкритий через метод фасаду `TextEditorApp` і пункт меню в `EditorWindow`.

### Структура проєкту

```
src/
├── main/
│   ├── java/com/example/   # весь вихідний код (один пакет)
│   └── resources/
│       └── schema.sql      # схема БД (таблиці snippets, macros)
└── test/
    └── java/editor/        # модульні й інтеграційні тести
```

### Вимоги для збірки

* JDK 25
* Apache Maven 3.8+

### Збірка і тести

```
git clone <URL-репозиторію>
cd <папка-репозиторію>
mvn clean test
```

Тести працюють без MySQL: інтеграційні тести репозиторіїв використовують вбудовану базу H2 у режимі сумісності з MySQL.

Тестові класи: `TextDocumentTest`, `CommandManagerTest`, `EncodingServiceTest`, `JavaSyntaxParserTest`, `BookmarkManagerTest`, `MacroJsonTest`, `RepositoryIntegrationTest`, `TextEditorAppTest`.

### Запуск з вихідного коду

```
mvn compile exec:java -Dexec.mainClass="com.example.Main"
```

### Створення дистрибутива

Виконуваний JAR (потребує налаштованого `maven-shade-plugin` з `Main-Class: com.example.Main`):

```
mvn clean package
java -jar target/text-editor-1.0.0.jar
```
### Збірка програми для Windows (з вбудованою Java)

**1. Повноцінний інсталятор `.exe` (потрібні JDK 25 та WiX Toolset):**
```
jpackage --type exe --input target --name TextEditor --main-jar text-editor-1.0.0.jar --main-class com.example.Main --app-version 1.0.0 --win-menu --win-shortcut --win-dir-chooser
```

**2. Портативна версія без встановлення (потрібен лише JDK 25, без WiX):**
```
jpackage --type app-image --input target --name TextEditor --main-jar text-editor-1.0.0.jar --main-class com.example.Main --app-version 1.0.0
```
У результаті буде створено папку `TextEditor` із готовим файлом `TextEditor.exe`.