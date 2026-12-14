# Лабораторна робота 9: Spring Security

Курс «Сучасні фреймворки програмування». Каталог книг з лабораторної 8.
Додано вхід через форму, реєстрацію з підтвердженням email, ролі USER і ADMIN,
захист сторінок і REST API.

## Користувачі

| Логін | Пароль | Роль | Що може |
|---|---|---|---|
| admin | admin123 | ADMIN | усе: додавати, редагувати й видаляти книги, видаляти будь-які відгуки, H2 Console, REST API |
| dmytro | user123 | USER | переглядати книги і відгуки, писати відгуки, видаляти свої (24 год) |
| olena | user123 | USER | те саме |
| гість | – | – | лише /login, /register, /confirm |

Нові користувачі реєструються на `/register` і отримують роль USER.

## Правила доступу (SecurityConfig)

| Маршрут | Гість | USER | ADMIN |
|---|---|---|---|
| `/login`, `/register`, `/confirm`, `/403`, `/404`, статичні файли | ✓ | ✓ | ✓ |
| `GET /books/**`, `GET /users/**` | → /login | ✓ | ✓ |
| `POST /books/{id}/comments`, видалення свого відгуку | → /login | ✓ | ✓ |
| `/books/add`, `/books/{id}/edit`, `POST /books/{id}/delete` | → /login | 403 | ✓ |
| `/h2-console/**`, `/mail/preview/**` | → /login | 403 | ✓ |
| `GET /api/**` | 401 | ✓ | ✓ |
| `POST /api/comments` | 401 | ✓ | ✓ |
| інші `/api/**` (POST/PUT/DELETE книг) | 401 | 403 | ✓ |

Два ланцюжки фільтрів:
- `/api/**` – HTTP Basic, без сесії й CSRF, помилки 401/403 у JSON;
- решта – форма входу, сесія, CSRF-токен у кожній формі, гість перенаправляється на `/login`, порушення прав – сторінка `/403`.

Другий рубіж – захист методів (`@EnableMethodSecurity(jsr250Enabled = true)`):
- `@RolesAllowed("ADMIN")` на `BookService.add/update/delete` у core (анотація JSR-250, core не залежить від Spring);
- `@PreAuthorize("hasRole('ADMIN')")` на `MailService.sendNewBookEmail/renderNewBookEmail`, `@PreAuthorize("isAuthenticated()")` на `BookPageService.load`.

## Як працює вхід

1. `GET /login` – форма `templates/auth/login.html` (поля `username`, `password`, прихований `_csrf`).
2. `POST /login` обробляє Spring Security: викликає `AppUserDetailsService.loadUserByUsername`,
   той бере користувача з таблиці `users` через `UserService` з core.
3. `BCryptPasswordEncoder` порівнює пароль з хешем. Успіх – redirect на `/books`, помилка – `/login?error`,
   непідтверджений акаунт – `/login?disabled`.
4. `POST /logout` – redirect на `/login?logout`.

## Реєстрація і підтвердження email

1. `/register`: логін, email, пароль двічі (перевірка `@Valid` + Bean Validation).
2. `UserService.register` у core: унікальність логіна і email, пароль хешується BCrypt, роль USER, `verified = false`, випадковий код.
3. Лист `mail-templates/confirm_account.ftl` з посиланням `/confirm?code=...` (SMTP з лаб. 7).
4. Після переходу за посиланням акаунт підтверджено, можна увійти.

Якщо пошту не налаштовано (немає `MAIL_USERNAME`), посилання показується прямо на сторінці після реєстрації
і пишеться в лог. Це вмикає параметр `app.registration.show-link-when-mail-unavailable: true` (лише для розробки).

## База даних

Нова міграція `V3__user_security.sql`:
- колонки `email` (унікальна), `verified`, `verification_token`;
- обмеження `role in ('USER', 'ADMIN')`;
- користувачі з V2 отримують email і стають підтвердженими;
- з хешів прибирається префікс `{bcrypt}`, бо `PasswordEncoder` – це `BCryptPasswordEncoder`.

Міграції V1 і V2 не змінювались, тому база з лаб. 8 оновиться сама під час запуску.

## Аудит безпеки

Окремий лог `security.audit`:

```
REGISTER user=ivan_k email=ivan@test.local
LOGIN FAILED user=ivan_k reason=DisabledException ip=127.0.0.1
CONFIRM user=ivan_k
LOGIN OK user=ivan_k roles=[ROLE_USER] ip=127.0.0.1
ACCESS DENIED user=ivan_k GET /books/add
LOGOUT user=ivan_k
API 401 GET /api/books
API 403 user=dmytro DELETE /api/books/1
```

## Перевірка в Postman

1. `GET http://localhost:8080/api/books` без авторизації → **401 Unauthorized**.
2. Вкладка **Authorization** → Type **Basic Auth** → `dmytro` / `user123`:
   `GET /api/books` → 200, `DELETE /api/books/12` → **403 Forbidden**.
3. Basic Auth `admin` / `admin123`: `DELETE /api/books/12` → 204.

Ті самі запити є у файлі `requests.http` (його можна запустити прямо з IntelliJ).

## Запуск

```bash
mvn clean install            # збірка і 84 тести
mvn -pl web spring-boot:run  # або Run для AppInit в IntelliJ
```

## Тести

| Тест | Що перевіряє |
|---|---|
| `SecurityTest` | гість → /login і 401 в API; вхід/вихід і редиректи; CSRF; реєстрація → вхід заборонено → підтвердження → вхід; USER отримує 403 на адмінські дії (додати, редагувати, видалити) і не бачить адмінських кнопок; ADMIN може все; `@RolesAllowed` і `@PreAuthorize`; сторінки /403 і /404 |
| `UserServiceTest`, `CommentServiceTest` | реєстрація, унікальність, підтвердження; видалення відгуків: автор/чужий/адмін/24 год |
| `JpaPersistenceTest` | міграції V1–V3, підтвердження акаунта в БД |
| `ThymeleafTest`, `MailTest`, `UserCommentsTest` | функціонал попередніх лаб (від імені ADMIN) |

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21) |
| Spring Boot | 3.3.4 |
| Spring Security | 6.3.3 |
| thymeleaf-extras-springsecurity6 | 3.1.2 |
