# Лабораторна робота 4: Spring Core & Boot

Курс «Сучасні фреймворки програмування». Каталог книг з відгуками з лабораторної 2 (сервлети + JSP),
переведений на Spring Boot: IoC-контейнер створює і зв'язує всі об'єкти, вбудований Tomcat
замінює `web.xml` і `jetty:run`, параметри задаються в `application.yaml`.

## Що змінилося порівняно з лаб. 2

| Було (лаб. 2) | Стало (лаб. 4) |
|---|---|
| `web.xml`: listener, сервлети, фільтр | `ServletConfig` (`@Configuration` + `@Bean ServletRegistrationBean` / `FilterRegistrationBean`) |
| `Beans` – ручне створення об'єктів (`new JdbcBookRepository()`) | IoC-контейнер Spring: сканування компонентів і `@Bean`-методи |
| `AppInit implements ServletContextListener` | `AppInit` з `@SpringBootApplication` і `main()` |
| `mvn jetty:run` | `main()` або `mvn -pl web spring-boot:run` (вбудований Tomcat) |
| константи в коді | `application.yaml`: назва, порт, власні параметри `catalog.*` |

Модуль `core` не змінився і не залежить від Spring (перевіряє ArchUnit).

## Біни

| Бін | Як створюється | Модуль |
|---|---|---|
| `JdbcBookRepository`, `JdbcCommentRepository` | `@Repository` | persistence |
| `SchemaInitializer` (`@PostConstruct` / `@PreDestroy`) | `@Component` | persistence |
| `BookService`, `CommentService` | `@Bean` у `CoreConfig` (core без Spring) | core → web |
| `Clock` – кастомний бін для правила 24 годин | `@Bean` у `CoreConfig` | web |
| `BookPageService` | `@Service` | web |
| `BooksServlet`, `BooksApiServlet` | `@Component` + `ServletRegistrationBean` | web |
| `ErrorFilter` | `FilterRegistrationBean` | web |
| `CatalogProperties` (`catalog.*`) | `@ConfigurationProperties` | web |
| `StartupReport` (лог бінів після старту), `TomcatCustomizer` | `@Component` | web |

### Ін'єкція залежностей

- **через конструктор** – усі обов'язкові залежності: `CommentService(CommentRepositoryPort, CatalogRepositoryPort, Clock)`,
  `BooksServlet(BookService, CommentService, BookPageService)`, `BookPageService(...)`;
- **через поле** – `@Autowired private CatalogProperties catalog;` у `BooksServlet`;
- **через `@Value`** – `StartupReport` отримує `spring.application.name` і `server.port`.

## application.yaml

```yaml
spring.application.name: book-catalog
server.port: 8080
catalog:
  title: Каталог книг
  default-page-size: 10
  comments-page-size: 50
```

Spring MVC не використовується (HTTP обробляють власні сервлети), тому вимкнено
`WebMvcAutoConfiguration`, `DispatcherServletAutoConfiguration` і `ErrorMvcAutoConfiguration`,
а для `/` увімкнено стандартний сервлет Tomcat (`server.servlet.register-default-servlet`).

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21) |
| Maven | 3.9.16 (вбудований в IntelliJ IDEA) |
| Spring Boot | 3.3.4 (BOM `spring-boot-dependencies` у кореневому `pom.xml`) |
| Tomcat (вбудований) | 10.1.30 |
| JSTL | 3.0 |
| H2 | 2.2.224 |
| JUnit / ArchUnit | 5.10.3 / 1.3.0 |

## Збірка і запуск

```bash
mvn clean install            # збірка всіх модулів і тести
mvn -pl web spring-boot:run  # запуск на http://localhost:8080/books
```

В IntelliJ: відкрийте `web/src/main/java/sumdu/edu/ua/web/AppInit.java` і натисніть зелену стрілку біля `main`.

Після старту в лозі видно список бінів проєкту (`StartupReport`) і `SchemaInitializer @PostConstruct`.

## HTTP

| Метод | Адреса | Опис |
|---|---|---|
| GET | `/` | перенаправлення на `/books` |
| GET | `/books?q=&page=&size=&sort=` | каталог (HTML) |
| GET | `/books/{id}` | сторінка книги з відгуками |
| POST | `/books/{id}/comments` | додати відгук (форма) |
| DELETE | `/books/{id}/comments/{commentId}` | видалити відгук (204; 409 після 24 год) |
| GET / POST | `/api/books` | JSON-API каталогу |

Помилки – JSON `{"timestamp","status","error","message","path"}` з кодами 400 / 404 / 405 / 409 / 500.

## База даних

`jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`, файл `./data/guest.mv.db` відносно робочої папки запуску.

## Тести

| Модуль | Тест | Що перевіряє |
|---|---|---|
| core | `CoreArchitectureTest`, `CommentServiceTest` | архітектура core; правило 24 годин |
| persistence | `PersistenceArchitectureTest` | репозиторії лише у persistence і реалізують порти |
| web | `WebArchitectureTest` | web не залежить від persistence і JDBC; core без Spring |
| web | `SpringContextTest` (`@SpringBootTest`) | біни створено і зв'язано (конструктор, поле, кастомний `Clock`), сервлети зареєстровано, параметри з `application.yaml`, HTTP-відповіді |
