# Лабораторна робота 2: 3-рівнева архітектура

Курс «Сучасні фреймворки програмування». Багатомодульний Maven-проєкт: каталог книг із відгуками,
пошуком, пагінацією, сортуванням і видаленням відгуку за бізнес-правилом (лише протягом 24 годин).

## Модулі та напрямок залежностей

```
web (war)  ──►  core (jar)  ◄──  persistence (jar)
   │                                   ▲
   └──── config (composition root) ────┘
```

| Модуль | Призначення | Пакети |
|---|---|---|
| `core` | доменні моделі, порти (інтерфейси), сервіси з бізнес-правилами; без Servlet API і JDBC | `sumdu.edu.ua.core.domain`, `.port`, `.service`, `.exception` |
| `persistence` | реалізація портів через JDBC/H2, схема БД | `sumdu.edu.ua.persistence.jdbc` |
| `web` | HTTP-контракти (сервлети, JSP), JSON-помилки, логування | `sumdu.edu.ua.web.http`, `.web.error` |
| `web` → `config` | composition root: створює JDBC-репозиторії та передає їх сервісам | `sumdu.edu.ua.config` |

Сервлети працюють лише з сервісами з `core`. Конкретні JDBC-класи знає тільки `config.Beans`,
тому правило «web не залежить від persistence» виконується і перевіряється ArchUnit.

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21) |
| Maven | 3.9.16 (вбудований в IntelliJ IDEA) |
| Jetty (jetty-maven-plugin) | 11.0.24 |
| Jakarta Servlet API | 5.0.0 (provided) |
| JSTL | 2.0.0 |
| H2 | 2.2.224 |
| Jackson Databind | 2.17.2 |
| SLF4J / Logback | 2.0.13 / 1.5.6 |
| JUnit / ArchUnit | 5.10.2 / 1.3.0 |

## Збірка, тести, запуск

```bash
mvn clean install          # збирає всі модулі й запускає тести
mvn -pl web jetty:run      # запускає web на http://localhost:8080/books
# зупинити: Ctrl+C
```

В IntelliJ: вкладка Maven → `mpf-labs-parent` → Lifecycle → `install`,
потім `web` → Plugins → jetty → `jetty:run`.

## База даних

- URL: `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`
- Файл: `./data/guest.mv.db` відносно робочої папки запуску
  (`mvn -pl web jetty:run` з кореня → `./data`; запуск з IntelliJ для модуля web → `web/data`)
- Схему (`persistence/src/main/resources/schema.sql`) створює `DbInit` при старті;
  якщо каталог порожній, додаються 12 книг для прикладу.

## HTTP-контракти

| Метод | Адреса | Опис | Успіх |
|---|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | список книг (HTML): пошук за назвою/автором, сторінки з 0, `size` 1–100, `sort` = `id`, `title`, `author`, `pubYear`, префікс `-` для спадного порядку | 200 |
| GET | `/books/{id}` | сторінка книги з відгуками | 200 |
| POST | `/books/{id}/comments` | додати відгук (`author` ≤ 64, `text` ≤ 1000) | 302 на сторінку книги |
| POST | `/books/{id}/comments` з `_method=delete&commentId=` | видалити відгук з HTML-форми | 302 |
| DELETE | `/books/{id}/comments/{commentId}` | видалити відгук | 204 |
| GET | `/api/books?q=&page=&size=&sort=` | те саме, що `/books`, у JSON | 200 |
| POST | `/api/books` `{"title","author","pubYear"}` | додати книгу | 201 |

### Коди помилок

| Код | Коли |
|---|---|
| 400 | некоректні параметри (`page`, `size`, `sort`, нечисловий id) або поля відгуку |
| 404 | книги / відгуку / адреси не існує |
| 405 | метод не підтримується |
| 409 | відгук старший за 24 години, видалити не можна |
| 500 | збій БД |

Усі помилки повертаються в одному JSON-форматі (`Content-Type: application/json; charset=UTF-8`):

```json
{"timestamp":"2026-12-11T13:49:05Z","status":409,"error":"Conflict",
 "message":"Comment is older than 24 hours and cannot be deleted","path":"/books/1/comments"}
```

## Логування

| Рівень | Коли | Приклад |
|---|---|---|
| INFO | створення / видалення відгуку | `Comment created: id=1, bookId=1, author='Дмитро', length=13` |
| WARN | відповідь 4xx (`ErrorFilter`) | `DELETE /books/1/comments/1 -> 404 Comment 1 for book 1 not found` |
| ERROR | відповідь 5xx, зі стектрейсом | `GET /books -> 500 Internal server error` |

## Тести

| Модуль | Тест | Що перевіряє |
|---|---|---|
| core | `CoreArchitectureTest` | core не залежить від Servlet API / JDBC і від persistence / web; сервлети лише у web; репозиторії лише у persistence |
| core | `CommentServiceTest` | правило 24 годин (23 год – видаляється, 25 год – 409), 404, валідація |
| persistence | `PersistenceArchitectureTest` | репозиторії лише у persistence і реалізують порти з core; persistence не залежить від web |
| web | `WebArchitectureTest` | web не залежить від persistence і JDBC; сервлети лише у web |
