# Лабораторна робота 10: винятки, AOP і тестування

Курс «Сучасні фреймворки програмування». Каталог книг з лабораторної 9.
На прикладі видалення відгуку: валідація і власні винятки в core, глобальний обробник у web,
аспекти AOP для логування, юніт-тести з Mockito та інтеграційні тести з MockMvc.

## Видалення відгуку

```
POST /comments/delete   bookId, commentId, createdAt (ISO, напр. 2026-12-14T10:00:00Z)
  CommentsController  ->  [ServiceTimingAspect -> CommentServiceLoggingAspect]  ->  CommentService.delete  ->  repo.delete
                                                  виняток  ->  GlobalApiExceptionHandler  ->  JSON {"error": "..."}
```

`CommentService.delete(long bookId, long commentId, Instant createdAt)` (core):

| Перевірка | Виняток | HTTP |
|---|---|---|
| `bookId <= 0` або `commentId <= 0` | `InvalidCommentDeleteException` | 400 |
| `createdAt == null` | `InvalidCommentDeleteException` | 400 |
| `createdAt` старший за 24 год | `CommentTooOldException` | 400 |
| книги немає | `BookNotFoundException` | 404 |
| відгуку немає | `NotFoundException` | 404 |
| дата з БД старша за 24 год (клієнт підробив `createdAt`) | `CommentTooOldException` | 400 |
| видаляє не автор і не ADMIN | `ForbiddenException` | 403 |
| усе гаразд | `repo.delete(bookId, commentId)` | 302 на `/books/{bookId}` |

Репозиторій викликається лише після всіх перевірок. Перші три перевірки взагалі не звертаються до БД.
Хто видаляє, сервіс дізнається через порт `CurrentUserPort` (реалізація у web бере користувача зі Spring Security).

## Власні винятки (core, пакет `exception`)

- `InvalidCommentDeleteException extends ValidationException`;
- `CommentTooOldException extends RuntimeException`;
- `BookNotFoundException extends NotFoundException` (використовується і в `BookService`);
- `InvalidCommentException extends ValidationException` – текст відгуку (+20%).

## GlobalApiExceptionHandler (web)

`@RestControllerAdvice(annotations = RestController.class, assignableTypes = CommentsController.class)`
– діє на REST API і на `CommentsController`. Кожен обробник пише в лог і повертає:

```json
{"error": "Коментар створено більше ніж 24 години тому і не може бути видалений",
 "status": 400, "path": "/comments/delete", "timestamp": "2026-12-14T20:43:02Z"}
```

HTML-сторінки обробляє `ViewExceptionHandler` (+20%): порушення бізнес-правил – redirect на `/error-page`
з повідомленням у flash-атрибутах; 404/403/500 – сторінка помилки з відповідним статусом.

## AOP (web, пакет `aop`)

| Аспект | Поінткат | Що пише в лог |
|---|---|---|
| `CommentServiceLoggingAspect` | `execution(* sumdu.edu.ua.core.service.CommentService.delete(..))` | параметри, час, помилку (виняток не ковтає) |
| `ServiceTimingAspect` (+20%) | `execution(* sumdu.edu.ua.core.service..*(..))` | час кожного методу сервісів (DEBUG), повільні > 200 мс – WARN |

```
INFO  CommentServiceLoggingAspect - Calling CommentService.delete(bookId=2, commentId=7)
INFO  CommentServiceLoggingAspect - CommentService.delete(bookId=2, commentId=7) finished in 28 ms
DEBUG ServiceTimingAspect - CommentService.delete took 35 ms
WARN  CommentServiceLoggingAspect - CommentService.delete(bookId=0, commentId=-5) failed in 0 ms: Некоректний ідентифікатор книги або коментаря
INFO  GlobalApiExceptionHandler - Invalid comment delete request: Некоректний ідентифікатор книги або коментаря
```

## Додатковий метод з валідацією (+20%)

`CommentService.validateText` (викликається з `add`): від 2 до 1000 символів, без заборонених слів
(`казино`, `casino`, `кредит онлайн`, `viagra`) – інакше `InvalidCommentException`, повідомлення біля поля форми.

## Тести

| Тест | Тип | Що перевіряє |
|---|---|---|
| `CommentServiceTest` (core) | JUnit 5 + Mockito | некоректні id і `createdAt == null` → `InvalidCommentDeleteException` + `verifyNoInteractions(repo)`; старий відгук → `CommentTooOldException`; валідні дані → `verify(repo).delete(10, 20)`; підроблена дата, чужий відгук, ADMIN, гість; перевірка тексту (+20%) |
| `CommentDeleteExceptionIT` (web) | `@SpringBootTest` + MockMvc + `@MockBean CommentService` | винятки сервісу → 400/404 + `$.error`; успіх → redirect |
| `CommentDeleteFlowTest` (web) | MockMvc зі справжнім сервісом і БД | увесь ланцюжок, записи аспектів у лозі (OutputCaptureExtension), redirect на `/error-page` |
| інші | | функціонал лаб. 1–9 |

```bash
mvn clean install     # 110 тестів (Surefire, *Test) + 5 інтеграційних (Failsafe, *IT)
```

Mockito на JDK 24+: у `pom.xml` для Surefire і Failsafe додано `-Dnet.bytebuddy.experimental=true -XX:+EnableDynamicAgentLoading`.

## Перевірка вручну (Postman або requests.http)

Authorization → Basic Auth `dmytro` / `user123`, метод POST:

| Запит | Відповідь |
|---|---|
| `/comments/delete?bookId=0&commentId=-5&createdAt=2026-12-14T10:00:00Z` | 400 `Некоректний ідентифікатор книги або коментаря` |
| `/comments/delete?bookId=1&commentId=1&createdAt=2026-11-02T16:20:00Z` | 400 `Коментар створено більше ніж 24 години тому …` |
| `/comments/delete?bookId=1&commentId=1` | 400 `Не вказано дату створення коментаря` |
| `/comments/delete?bookId=999&commentId=1&createdAt=…` | 404 `Книгу з id=999 не знайдено` |

Успішне видалення: увійти як `dmytro`, додати відгук на сторінці книги і натиснути «Видалити».

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21) |
| Spring Boot | 3.3.4 (Spring AOP + AspectJ weaver) |
| JUnit | 5.10 |
| Mockito | 5.11 |
