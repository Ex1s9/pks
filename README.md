# Access Control

Консольная система контроля доступа: пользователи с ролями запрашивают доступ в зоны,
заявки согласуются, выданные доступы имеют срок действия и попадают в историю.

Проект учебный, на чистой Java + JDBC — без Spring и без ORM. SQL пишется руками.

## Стек

| Что | Версия | Зачем |
| --- | --- | --- |
| JDK | 26 | язык и рантайм |
| Maven | 3.9+ | сборка и зависимости (аналог npm) |
| PostgreSQL | 14+ | база данных |
| PostgreSQL JDBC Driver | 42.7.13 | драйвер подключения к БД |

## Что поставить перед стартом

Если на macOS есть Homebrew, всё ставится тремя командами:

```bash
brew install openjdk maven
brew install postgresql@16
brew services start postgresql@16
```

Проверить, что всё на месте:

```bash
mvn -v          # должен показать Maven 3.9+ и Java 26
psql --version
```

Maven показывает свою версию Java отдельной строкой — смотреть нужно именно на неё.
Если `java -version` в терминале ругается, но `mvn -v` показывает Java 26, то для сборки этого достаточно.

## Быстрый старт

```bash
# 1. Клонируем
git clone <url-репозитория>
cd pks

# 2. Создаём базу
createdb accesscontrol

# 3. Накатываем схему
psql -d accesscontrol -f src/database/schema.sql

# 4. Готовим локальный конфиг подключения
cp src/main/resources/db.properties.example src/main/resources/db.properties
# откройте db.properties и впишите свои user/password, если они отличаются

# 5. Скачиваем зависимости и собираем (аналог npm install)
mvn clean compile

# 6. Запускаем (аналог npm start)
mvn exec:java
```

Если всё хорошо, в консоли появится `Database connected!`.

### Запуск из IntelliJ IDEA

Открыть проект через `File → Open` и выбрать `pom.xml` (именно pom, не папку) — IDEA сама
подтянет зависимости. Дальше `Main.java` запускается зелёной стрелкой. Шаги 2–4 из быстрого
старта всё равно нужны, IDEA их не делает.

## Договорённости

- Ветки от `main`, в `main` пушим только рабочий код.
- `db.properties`, содержимое `target/` и личные файлы IDE не коммитим.
- Изменили `schema.sql` — предупредите напарника: ему нужно пересоздать базу.
