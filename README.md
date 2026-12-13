# Лабораторна робота 5: Spring MVC

Курс «Сучасні фреймворки програмування». Каталог книг з відгуками з лабораторної 4 (Spring Boot),
у якому сервлети замінено на контролери Spring MVC. Застосунок повертає JSON (MVC без шару View).

## Що змінилося порівняно з лаб. 4

| Було (лаб. 4) | Стало (лаб. 5) |
|---|---|
| `BooksServlet`, `BooksApiServlet` (`extends HttpServlet`) | `BooksController`, `CommentsController`, `BooksApiController` (`@RestController`), `HomeController` (`@Controller`) |
| `ServletRegistrationBean` у `ServletConfig` | маршрути `@RequestMapping`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping` |
| `req.getParameter()`, ручний розбір `getPathInfo()` | `@RequestParam`, `@PathVariable`, `@RequestBody` |
| `om.writeValue(resp.getWriter(), ...)` | об'єкт або `ResponseEntity`, JSON робить Jackson |
| `ErrorFilter` | `@RestControllerAdvice` + `@ExceptionHandler` |
| JSP-сторінки | JSON-відповіді |
| вимкнені `WebMvcAutoConfiguration`, `DispatcherServletAutoConfiguration` | `WebConfig` з `@EnableWebMvc`, `DispatcherServlet` реєструється автоматично на `/` |
| пакування `war` | пакування `jar` |

У `core` додано перевірку ідентифікаторів (id > 0) і оновлення книги, у `persistence` – `JdbcBookRepository.update`.

## Конфігурація MVC

`sumdu.edu.ua.config.WebConfig` (`@Configuration`, `@EnableWebMvc`, `implements WebMvcConfigurer`):
- реєструє `RequestLoggingInterceptor`, який логує кожен запит і метод контролера;
- підключає `ObjectMapper` від Spring Boot до JSON-конвертера (з `@EnableWebMvc` Boot не налаштовує MVC сам).

Після старту `StartupReport` пише в лог, де зареєстровано `DispatcherServlet`, хто вмикає `@EnableWebMvc`,
усі маршрути і біни проєкту.

## HTTP

| Метод | Адреса | Опис | Успіх |
|---|---|---|---|
| GET | `/` | перенаправлення на `/books` | 302 |
| GET | `/books?q=&page=&size=&sort=` | список книг у JSON | 200 |
| GET | `/books/{id}` | книга разом з відгуками | 200 |
| POST | `/comments` `{"bookId","author","text"}` | додати відгук | 201 |
| GET | `/books/{bookId}/comments` | відгуки до книги | 200 |
| DELETE | `/books/{bookId}/comments/{commentId}` | видалити відгук (лише протягом 24 год) | 204 |
| GET | `/api/books`, `/api/books/{id}` | REST API каталогу | 200 |
| POST | `/api/books` `{"title","author","pubYear"}` | створити книгу | 201 + `Location` |
| PUT | `/api/books/{id}` | оновити книгу | 200 |

Помилки – JSON `{"timestamp","status","error","message","path"}`:
400 (валідація, нечислові параметри, некоректний JSON), 404, 405, 409 (відгук старший за 24 год), 415, 500.

Готові запити: `requests.http`.

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21, `-parameters`) |
| Maven | 3.9.16 (вбудований в IntelliJ IDEA) |
| Spring Boot | 3.3.4 (BOM у кореневому `pom.xml`) |
| H2 | 2.2.224 |
| JUnit / ArchUnit | 5.10.3 / 1.3.0 |

## Збірка і запуск

```bash
mvn clean install            # збірка і 32 тести
mvn -pl web spring-boot:run  # http://localhost:8080/books
```

В IntelliJ: `web/src/main/java/sumdu/edu/ua/web/AppInit.java` → зелена стрілка біля `main`.

База: `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`, файл `./data/guest.mv.db` відносно робочої папки запуску.

## Тести

| Модуль | Тест | Що перевіряє |
|---|---|---|
| core | `BookServiceTest`, `CommentServiceTest`, `CoreArchitectureTest` | валідація id, оновлення книги, правило 24 год, архітектура |
| persistence | `PersistenceArchitectureTest` | репозиторії лише у persistence і реалізують порти |
| web | `SpringMvcTest` (`@SpringBootTest`) | `DispatcherServlet` на `/`, `@EnableWebMvc`, контролери, JSON, CRUD, помилки |
| web | `WebArchitectureTest` | сервлетів немає, контролери у `web.controller`, web не залежить від persistence, core без Spring |
