# Access Control

Проект состоит из двух независимых частей:

- `backend/` — КР №3: Spring Boot REST API, React, PostgreSQL, Flyway и Docker;
- корневой Maven-проект — сохранённое настольное JavaFX-приложение КР №2.

## КР №3: быстрый запуск

Нужны Docker Desktop и Docker Compose.

```bash
cp .env.example .env
```

Откройте `.env` и замените значения `replace-with-...`. Для
`JWT_SECRET_BASE64` можно создать секрет командой:

```bash
openssl rand -base64 32
```

Запуск из корня проекта:

```bash
docker compose --env-file .env -f backend/docker-compose.yml up -d --wait
```

После запуска доступны:

- интерфейс: http://localhost:8080/
- Swagger: http://localhost:8080/swagger-ui.html
- healthcheck: http://localhost:8080/actuator/health
- PostgreSQL: `jdbc:postgresql://localhost:55432/accesscontrol`

Первый администратор берётся из `BOOTSTRAP_ADMIN_EMAIL` и
`BOOTSTRAP_ADMIN_PASSWORD` в `.env` и после входа должен сменить пароль.
Учебные пользователи создаются автоматически:

- `viewer@example.org` / `Viewer123!`
- `operator@example.org` / `Operator123!`

Они также обязаны сменить временный пароль. Для остановки без удаления данных:

```bash
docker compose --env-file .env -f backend/docker-compose.yml down
```

### Запуск тестов без Docker

Backend требует JDK 21 или новее:

```bash
cd backend
mvn test
```

React-интерфейс:

```bash
cd backend/frontend
npm install
npm run dev
```

Vite перенаправляет `/api` на backend, запущенный на порту 8080. Полная
структура API описана Swagger; дополнительные пояснения находятся в
`backend/README.md`.

## КР №2: JavaFX

Настольное окно на JavaFX: пользователи с ролями запрашивают доступ в зоны,
администратор рассматривает заявки, выданный доступ имеет срок и попадает в историю.
Данные лежат в PostgreSQL. Проект учебный, на чистой Java + JDBC — без Spring и без ORM.

Точка входа окна — `ru.mirea.accesscontrol.fx.AccessControlApp`.

## Что поставить

На macOS с Homebrew:

```bash
brew install openjdk maven
brew install postgresql@16
brew services start postgresql@16
```

Проверка:

```bash
mvn -v          # Maven 3.9+ и Java 26
psql --version  # PostgreSQL 14+
```

Смотреть нужно на строку Java в выводе `mvn -v`. Если `java -version` в терминале ругается,
а Maven показывает Java 26, для сборки этого достаточно.

## База и настройки

Параметры подключения лежат отдельно от Java-классов, в `src/main/resources/database.properties`.
Файла в репозитории нет — его создают локально из шаблона:

```bash
createdb accesscontrol

psql -d accesscontrol -f src/database/schema.sql
psql -d accesscontrol -f src/database/seed.sql

cp src/main/resources/database.properties.example src/main/resources/database.properties
```

`seed.sql` можно запускать повторно: он очищает таблицы и заполняет их заново.
В `database.properties` должны быть три строки — имя базы из КР1, пользователь и пароль:

```properties
db.url=jdbc:postgresql://localhost:5432/accesscontrol
db.user=postgres
db.password=
```

## Запуск окна

Из корня проекта:

```bash
mvn javafx:run
```

Откроется окно «Вход — Система контроля доступа». Пароля нет: в списке выбираете,
от чьего имени работаете, и нажимаете «Войти».

В тестовых данных администраторы — **Смирнов Алексей Николаевич** и **Орлова Елена Викторовна**.
Под ними видны все заявки, кнопки «Взять в работу», «Согласовать», «Отклонить» и вкладка смены ролей.
Под любым другим пользователем видны только его заявки и кнопка «Новая заявка».

Окно закрывается крестиком. «Сменить пользователя» возвращает на экран входа.

### Из IntelliJ IDEA

Открыть проект через `File → Open` и выбрать `pom.xml`. Базу и `database.properties`
IDEA не создаёт — шаги из раздела «База и настройки» нужны всё равно.

Окно запускается целью Maven `javafx:run`: панель Maven → `accesscontrol` → `Plugins` → `javafx` → `javafx:run`.
Зелёная стрелка на `Main.java` запускает другое приложение — консольное меню, не окно.

## Кто что может

| Действие | Обычный пользователь | Администратор |
| --- | --- | --- |
| Подать заявку | только от своего имени | от имени любого пользователя |
| Видеть заявки | только свои | все |
| Взять в работу, согласовать, отклонить | нельзя | только заявки, где он согласующий |
| Отменить заявку | свою, пока она не завершена | свою, пока она не завершена |
| Удалить заявку («Новая», «Отклонена», «Отменена») | свою | любую |
| Менять роли пользователей | нельзя | всем, кроме себя |

Согласующим можно выбрать только администратора, и он не совпадает с заявителем.
Статусы: «Новая» → «В работе» → «Согласована» или «Отклонена». «Отменена» — решение автора.
При согласовании доступ во все зоны заявки выдаётся сразу, срок выбирает администратор.

## Договорённости

- Ветки от `main`, в `main` пушим только рабочий код.
- `database.properties`, содержимое `target/` и личные файлы IDE не коммитим.
- Изменили `schema.sql` — предупредите напарника: ему нужно пересоздать базу.
