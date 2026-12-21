# Линия — учебная служба поддержки

Java 21, Spring Boot, PostgreSQL 16, Flyway, JWT, Mailpit. Интерфейс входит в приложение. Работай с вымышленными данными на своей машине. Учебные аккаунты доступны каждому, кто открыл страницу.

## Первый запуск

1. Установи Git и Docker Desktop, запусти Docker. Для работы с Pull Request сделай Fork проекта на GitHub и клонируй свой форк через Code → HTTPS.
2. Открой терминал в папке с compose.yaml и выполни `docker compose up --build`. Первый запуск скачивает образы и зависимости. Дождись сообщения Started Helpdesk.
3. Открой [обращения](http://localhost:8080), [почту](http://localhost:8025) и [Swagger UI](http://localhost:8080/swagger-ui/index.html).

Если интерфейс не открылся, проверь `docker compose ps` и `docker compose logs app db`. Нужны свободные порты 8080, 8025, 1025 и 55432. Останови сервисы командой `docker compose down`. Данные остаются в томе PostgreSQL.

## Первые десять минут

1. Под Анной создай ошибку «В отчёте пропала строка». Посмотри на имя исполнителя. Второй баг при равной начальной загрузке получит другой разработчик.
2. Выбери назначенного разработчика в правом верхнем углу. Возьми тикет в работу, оставь комментарий, передай на проверку.
3. Вернись к Анне, напиши причину и нажми «Вернуть на доработку». Проверь получателя в Mailpit. Повторно возьми тикет разработчиком и передай на проверку. Закрой от имени Анны.
4. У Олега чужой баг скрыт. Мария видит все обращения и может менять исполнителя в пределах роли.

Вход через POST /api/login принимает JSON `{"email":"qa@lab.test","password":"demo1234"}`. Остальные логины — dev, dev2, support, lead с тем же доменом и паролем. В Swagger нажми Authorize и вставь значение token. Токен действует час или до перезапуска приложения. В интерфейсе достаточно обновить страницу.

## Работа в IDE

Установи JDK 21. Если запускал полный стенд, сначала выполни `docker compose down`. Затем запусти `docker compose up -d --wait db mail`. Открой pom.xml как Maven-проект и запусти класс lab.Helpdesk. База helpdesk доступна на localhost:55432, пользователь lab, учебный пароль local-lab.

В Windows используй `.\mvnw.cmd verify` для тестов и `.\mvnw.cmd spring-boot:run` для старта без IDE. В Linux и macOS — `sh ./mvnw verify` и `sh ./mvnw spring-boot:run`. Тесты API требуют работающей PostgreSQL. После изменения кода в режиме полного Compose повтори `docker compose up --build`.

## Первый Pull Request

Начни с [задания HD-01](TASKS.md). Смотри правила переходов в Workflow.java, маршруты в TicketApi.java, интерфейс в src/main/resources/static. Миграции лежат в src/main/resources/db/migration.

В форке создай ветку `git switch -c feature/hd-01-status`. После проверки выполни `git add src`, `git diff --cached`, `git commit -m "HD-01 Добавить фильтр по статусу"` и `git push -u origin feature/hd-01-status`. На GitHub выбери Compare & pull request, базой укажи main репозитория наставника. Заполни шаблон и дождись ревью.

Замечания исправляй в этой же ветке. Добавь коммит и выполни `git push`. Ответь на замечания и запроси повторную проверку. После слияния обнови форк через Sync fork, выполни `git switch main` и `git pull --ff-only`. Следующую ветку создай от обновлённой main.
