# Лабораторна робота 6: Шаблонізація з Thymeleaf

Курс «Сучасні фреймворки програмування». Каталог книг з лабораторної 5 (Spring MVC),
у якому контролери тепер повертають HTML-сторінки, згенеровані Thymeleaf, а інтерфейс
перекладено українською, англійською і французькою.

## Як це працює

```
браузер -> DispatcherServlet -> @Controller (кладе дані в Model, повертає "books")
        -> Thymeleaf знаходить templates/books.html, підставляє дані і тексти #{...}
        -> браузер отримує готовий HTML
```

## Сторінки

| Адреса | Шаблон | Що показує |
|---|---|---|
| `GET /` | – | перенаправлення на `/books` |
| `GET /books?q=&page=&size=&sort=` | `books.html` | список книг (`th:each`), пошук, сортування, сторінки; «Немає книг» (`th:if` / `th:unless`) |
| `GET /books/add` | `book-form.html` | форма, прив'язана до `BookForm` (`th:object`, `th:field`) |
| `POST /books/add` | `book-form.html` або `redirect:/books` | помилки біля полів (`th:errors`) або повідомлення «Книгу додано» |
| `GET /books/{id}` | `book-comments.html` | книга, відгуки, форма відгуку, кнопки видалення |
| `POST /books/{id}/comments` | redirect | додати відгук |
| `POST /books/{id}/comments/{commentId}/delete` | redirect | видалити відгук (лише протягом 24 год) |
| помилка | `error.html` | 400 / 404 / 405 / 409 / 500 з перекладеним текстом |

Спільні частини – у `templates/fragments/header.html`: фрагменти `head(title)`, `header`
(назва, навігація, перемикач мов) і `footer`. Підключення: `th:replace="~{fragments/header :: header}"`.

REST API з лабораторної 5 лишилось під `/api` (`BooksApiController`, `CommentsApiController`), помилки там у JSON.

## Локалізація

Файли `messages.properties` (українська, за замовчуванням), `messages_en.properties`, `messages_fr.properties`
(UTF-8). У шаблонах: `th:text="#{title.books}"`.

Мова визначається так (`LanguageConfig`):
1. параметр `?lang=en` (перемикач UA / EN / FR у шапці) – запам'ятовується в cookie `lang`;
2. cookie `lang`;
3. мова браузера (`Accept-Language`), якщо підтримується;
4. інакше українська.

## Що змінилося порівняно з лаб. 5

- `BooksController`, `CommentsController`: `@RestController` → `@Controller`, повертають імена шаблонів, дані через `Model`.
- Форми: `BookForm`, `CommentForm` + `@ModelAttribute` + `BindingResult` (перевірка полів).
- `ViewExceptionHandler` (`@ControllerAdvice`) – HTML-сторінка помилок; `ApiExceptionHandler` – JSON лише для REST.
- `@EnableWebMvc` прибрано з `WebConfig`: він сам оголошує бін `localeResolver`, через що власний
  `LocaleResolver` для локалізації зареєструвати неможливо. MVC тепер налаштовує Spring Boot.
- `core` і `persistence` без змін.

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21, `-parameters`) |
| Maven | 3.9.16 (вбудований в IntelliJ IDEA) |
| Spring Boot | 3.3.4 |
| Thymeleaf | 3.1 (`spring-boot-starter-thymeleaf`) |
| H2 | 2.2.224 |

## Запуск

```bash
mvn clean install            # збірка і 37 тестів
mvn -pl web spring-boot:run  # http://localhost:8080/books
```

В IntelliJ: `web/src/main/java/sumdu/edu/ua/web/AppInit.java` → зелена стрілка біля `main`.

## Тести

| Модуль | Тест | Що перевіряє |
|---|---|---|
| core | `BookServiceTest`, `CommentServiceTest`, `CoreArchitectureTest` | бізнес-правила і архітектура |
| persistence | `PersistenceArchitectureTest` | репозиторії реалізують порти |
| web | `ThymeleafTest` (MockMvc) | імена шаблонів і модель, `th:each`, «Немає книг», форма і помилки полів, додавання книги і відгуків, мови (`?lang`, cookie, `Accept-Language`), сторінка помилки, REST API |
| web | `WebArchitectureTest` | контролери у `web.controller`, web не залежить від persistence, core без Spring |
