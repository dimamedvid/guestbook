# Лабораторна робота 8: JPA/Hibernate, Flyway і сторінка коментарів користувача

Курс «Сучасні фреймворки програмування». Каталог книг з лабораторної 7.
Шар даних переведено з JDBC на JPA/Hibernate і Spring Data JPA, схему БД створює Flyway.
Додано користувачів (таблиця `users`) і сторінку з усіма коментарями користувача.

## Що змінилось

| Було (лаб. 1–7) | Стало (лаб. 8) |
|---|---|
| `JdbcBookRepository`, `JdbcCommentRepository` з ручним SQL | сутності `BookEntity`, `UserEntity`, `CommentEntity` + репозиторії Spring Data |
| `schema.sql` і `DbInit` при кожному старті | міграції Flyway `V1__init.sql`, `V2__seed_data.sql` |
| автор відгуку – просто рядок | автор – користувач з таблиці `users` (`@ManyToOne`) |
| – | сторінки `/users` і `/users/{id}/comments` |
| – | видалення книги разом з відгуками (`CascadeType.ALL`) |

## Структура

```
core/          домен і сервіси, без Spring і без JDBC
  domain/User.java                  новий
  port/UserRepositoryPort.java      новий
  service/UserService.java          новий; findById, findAll, getOrCreate
  service/CommentService.java       add, list, getCommentsByUser, delete
  service/BookService.java          + delete
persistence/   JPA
  entity/BookEntity, UserEntity, CommentEntity
  repository/BookRepository, UserRepository, CommentRepository (JpaRepository)
  adapter/Jpa*RepositoryAdapter     реалізують порти core через репозиторії
  JpaConfig.java                    @EntityScan + @EnableJpaRepositories
  resources/db/migration/V1__init.sql, V2__seed_data.sql
web/
  controller/UserController.java    GET /users, GET /users/{id}/comments
  templates/users.html, user-comments.html
```

### Звʼязки

```
books 1 ──< comments >── 1 users
      @OneToMany(mappedBy="book")      @OneToMany(mappedBy="user")
      cascade = ALL, LAZY              cascade = PERSIST/MERGE, LAZY
             @ManyToOne BookEntity book; @ManyToOne UserEntity user
```

- видалили книгу – видаляються її відгуки (`CascadeType.ALL` + `ON DELETE CASCADE`);
- видалили користувача – відгуки залишаються без автора (`ON DELETE SET NULL`).

### Транзакції

Сервіси core позначені `@Transactional` з `jakarta.transaction` (це специфікація, не Spring),
тому core як і раніше не залежить від Spring. Spring бачить цю анотацію і загортає біни з `CoreConfig` у проксі.
Адаптери в persistence мають `@Transactional(readOnly = true)` від Spring, а методи запису – звичайний `@Transactional`.

## Запуск

```bash
mvn clean install            # збірка і 60 тестів
mvn -pl web spring-boot:run  # або Run для AppInit в IntelliJ
```

Під час першого старту в консолі має бути:

```
Migrating schema "PUBLIC" to version "1 - init"
Migrating schema "PUBLIC" to version "2 - seed data"
Successfully applied 2 migrations to schema "PUBLIC", now at version v2
```

Нова база лежить у `./data/bookapp.mv.db` (стара `guest` з попередніх лаб не використовується).
Якщо треба почати з нуля – зупиніть застосунок і видаліть файли `data/bookapp*`.

Попередження `Flyway upgrade recommended: H2 2.2.224 is newer than this version of Flyway` не заважає:
Flyway 10.10 перевіряли з H2 2.2.220, а Spring Boot 3.3.4 підключає 2.2.224.

## Сторінки

| Адреса | Що показує |
|---|---|
| http://localhost:8080/books | список книг |
| http://localhost:8080/books/1 | книга з відгуками; імʼя автора – посилання на його сторінку |
| http://localhost:8080/users | користувачі і кількість їхніх відгуків |
| http://localhost:8080/users/2/comments | усі коментарі користувача `dmytro` |
| http://localhost:8080/h2-console | вебконсоль H2 |

## H2 Console

1. Запустіть застосунок і відкрийте http://localhost:8080/h2-console
2. JDBC URL: `jdbc:h2:file:./data/bookapp;AUTO_SERVER=TRUE`, User Name: `sa`, пароль порожній.
3. Connect. Ліворуч видно таблиці `BOOKS`, `COMMENTS`, `USERS`, `flyway_schema_history`.

Приклад запиту:

```sql
SELECT c.ID, u.USERNAME, b.TITLE, c.TEXT
FROM COMMENTS c
JOIN USERS u ON u.ID = c.USER_ID
JOIN BOOKS b ON b.ID = c.BOOK_ID
ORDER BY c.ID;
```

## Користувачі з міграції V2

| Логін | Пароль | Роль |
|---|---|---|
| admin | admin123 | ADMIN |
| dmytro | user123 | USER |
| olena | user123 | USER |

Паролі зберігаються як BCrypt-хеші (`{bcrypt}$2a$10$...`), знадобляться в лаб. 9 (Spring Security).
Якщо в формі відгуку ввести нове імʼя, створюється новий користувач з роллю USER і без пароля.

## Тести

| Тест | Що перевіряє |
|---|---|
| `JpaPersistenceTest` (`@DataJpaTest`) | Flyway застосував V1 і V2; `ddl-auto=validate` – сутності збігаються з таблицями; `findByUserId`; каскадне видалення; пошук і сортування |
| `PersistenceArchitectureTest` | репозиторії – інтерфейси `JpaRepository`; адаптери реалізують порти core; сутності не виходять з persistence; **немає `java.sql` в жодному модулі** |
| `UserCommentsTest` | сторінки `/users` і `/users/{id}/comments`, 404, створення користувача через форму, видалення книги, сервіси – транзакційні проксі |
| `ThymeleafTest`, `MailTest`, тести core | функціонал з попередніх лаб |

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21) |
| Maven | 3.9.16 (вбудований в IntelliJ IDEA) |
| Spring Boot | 3.3.4 |
| Hibernate ORM | 6.5.3.Final |
| Flyway | 10.10.0 |
| H2 | 2.2.224 |
