# Книга відгуків (Maven + Jetty + JDBC/H2)

Лабораторна робота 1 з курсу «Сучасні фреймворки програмування».
Веб-застосунок на Jakarta Servlet 5.0: сторінка з формою та списком відгуків,
які зберігаються у файловій БД H2.

## Версії

| Інструмент                 | Версія                                 |
| -------------------------- | -------------------------------------- |
| JDK                        | 27 (код компілюється з `release` = 21) |
| Maven                      | 3.9.16 (вбудований в IntelliJ IDEA)    |
| Jetty (jetty-maven-plugin) | 11.0.24                                |
| Jakarta Servlet API        | 5.0.0 (provided)                       |
| H2                         | 2.2.224                                |
| Jackson Databind           | 2.17.2                                 |
| SLF4J / Logback            | 2.0.13 / 1.5.6                         |

## Запуск

```bash
mvn clean compile
mvn jetty:run
# зупинити: Ctrl+C
```

Після запуску відкрийте <http://localhost:8080/> (contextPath = `/`).

## База даних

- URL: `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`
- Файл: `./data/guest.mv.db` (відносно кореня проєкту, створюється при першому запуску)
- Таблицю `comments` створює `AppInit` при старті застосунку.

## Ендпоїнти

| Метод | Адреса      | Опис                                                     | Відповідь                                     |
| ----- | ----------- | -------------------------------------------------------- | --------------------------------------------- |
| GET   | `/`         | сторінка з формою та списком відгуків                    | 200, HTML                                     |
| GET   | `/comments` | JSON-список відгуків, найновіші зверху                   | 200, JSON; 500 `DB error`                     |
| POST  | `/comments` | додає відгук (`author` ≤ 64, `text` ≤ 1000, обов'язкові) | 204 без тіла; 400 (валідація); 500 `DB error` |

Параметри POST передаються як `application/x-www-form-urlencoded`.

Приклад:

```bash
curl -i -X POST --data-urlencode "author=Dmytro" --data-urlencode "text=Hello" http://localhost:8080/comments
curl -s http://localhost:8080/comments
```

## Логування

Після кожного успішного додавання в консоль пишеться один INFO-рядок:

```
New comment: id=1, author=Dmytro, length=5
```

## Структура

```
pom.xml
src/main/java/app/db/Db.java              підключення до H2
src/main/java/app/db/CommentDao.java      init(), add(), list()
src/main/java/app/web/AppInit.java        ServletContextListener, створює схему БД
src/main/java/app/web/CommentsServlet.java  GET/POST /comments
src/main/resources/logback.xml
src/main/webapp/WEB-INF/web.xml
src/main/webapp/index.html
```
