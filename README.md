# Лабораторна робота 3: мікрофреймворк Javalin

Курс «Сучасні фреймворки програмування». Той самий каталог книг з відгуками, що й у лабораторній 2,
але HTTP-рівень (модуль `web`) реалізовано на Javalin замість сервлетів.
Модулі `core` і `persistence` не змінювались.

## Модулі

| Модуль | Призначення | Зміни в лаб. 3 |
|---|---|---|
| `core` | доменні моделі, порти, сервіси з бізнес-правилами | без змін |
| `persistence` | JDBC/H2-реалізація портів | без змін |
| `web` | REST API на Javalin, middleware, обробка помилок, HTML-клієнт | сервлети, JSP і `web.xml` замінено на Javalin; `war` → `jar` |

Структура `web`:

```
web/src/main/java/sumdu/edu/ua/
├─ config/Beans.java                  composition root (JDBC-репозиторії → сервіси)
└─ web/
   ├─ JavalinBookApp.java             main(): Javalin.create(), before/after, exception, маршрути, start(8080)
   ├─ controller/BooksController.java  /api/books, /api/books/{id}
   ├─ controller/CommentsController.java  /api/comments, /api/books/{bookId}/comments...
   ├─ dto/                             CommentRequest, BookRequest (тіла POST)
   └─ error/ErrorHandlers.java         app.exception() → JSON-помилки
web/src/main/resources/public/index.html   клієнт REST API (fetch)
```

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21) |
| Maven | 3.9.16 (вбудований в IntelliJ IDEA) |
| Javalin | 6.2.0 (вбудований Jetty 11) |
| Jackson Databind / JSR-310 | 2.17.2 |
| H2 | 2.2.224 |
| SLF4J / Logback | 2.0.13 / 1.5.6 |
| JUnit / ArchUnit | 5.10.2 / 1.3.0 |

## Збірка і запуск

```bash
mvn clean install        # збирає всі модулі й запускає тести
mvn -pl web exec:java    # запускає JavalinBookApp на http://localhost:8080/
# зупинити: Ctrl+C
```

В IntelliJ: після `install` відкрийте `web/src/main/java/sumdu/edu/ua/web/JavalinBookApp.java`
і натисніть зелену стрілку біля `main`.

## REST API

| Метод | Адреса | Опис | Успіх |
|---|---|---|---|
| GET | `/api/books?q=&page=&size=&sort=` | сторінка книг; `sort` = `id`, `title`, `author`, `pubYear`, префікс `-` для спадного порядку | 200 |
| GET | `/api/books/{id}` | одна книга | 200 |
| POST | `/api/books` `{"title","author","pubYear"}` | додати книгу | 201 |
| GET | `/api/books/{bookId}/comments?page=&size=` | відгуки до книги | 200 |
| POST | `/api/comments` `{"bookId","author","text"}` | додати відгук | 201 |
| DELETE | `/api/books/{bookId}/comments/{commentId}` | видалити відгук | 204 |
| GET | `/` | HTML-клієнт (`index.html`) | 200 |

Помилки (один JSON-формат `{"timestamp","status","error","message","path"}`):
400 – некоректні параметри або тіло запиту; 404 – немає книги, відгуку чи маршруту;
409 – відгук старший за 24 години; 500 – збій БД.

Готові запити для перевірки: `requests.http` (IntelliJ HTTP Client або REST Client у VS Code).

## Middleware і логування

- `app.before()` – `INFO GET /api/books` для кожного запиту;
- `app.after()` – `INFO GET /api/books -> 200`;
- `ErrorHandlers` – `WARN` для 4xx, `ERROR` зі стектрейсом для 5xx;
- контролери – `INFO Comment created: ...` / `Comment deleted: ...`.

## База даних

`jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`, файл `./data/guest.mv.db` відносно робочої папки запуску.
Схему створює `DbInit` при старті, порожній каталог заповнюється 12 книгами.

## Тести

| Модуль | Тест | Що перевіряє |
|---|---|---|
| core | `CoreArchitectureTest`, `CommentServiceTest` | core без Servlet API / JDBC; правило 24 годин |
| persistence | `PersistenceArchitectureTest` | репозиторії лише у persistence і реалізують порти |
| web | `WebArchitectureTest` | web не залежить від persistence, JDBC і Servlet API напряму; контролери лише у web |
