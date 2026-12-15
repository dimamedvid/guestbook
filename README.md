# Комплексна лабораторна робота: Spring Boot на Render

Курс «Сучасні фреймворки програмування». Каталог книг з лабораторних 1–10,
підготовлений до розгортання в хмарі: Docker-образ, керована PostgreSQL на Render,
конфігурація через змінні середовища, Spring Boot Actuator, GitHub Actions.

## Інфраструктура

```
 GitHub (dimamedvid/guestbook)
   гілка predeploy ──push──> GitHub Actions: PostgreSQL у контейнері, mvn verify (122 тести), JAR-артефакт
                               │ тести пройшли
                               ▼
   гілка deploy  <──fast-forward── job promote-to-deploy
       │ Render бачить новий коміт
       ▼
 Render Web Service (Docker): збирає образ з Dockerfile, запускає контейнер
       │ SPRING_DATASOURCE_URL / USERNAME / PASSWORD (Internal URL, приватна мережа Render)
       ▼
 Render PostgreSQL (керована БД): Flyway створює таблиці при першому старті
       │
 Resend HTTP API: листи (SMTP на Render заблоковано)
```

- **Код:** GitHub, гілки `predeploy` (розробка) і `deploy` (лише перевірений код).
- **Застосунок:** Render Web Service, Docker-контейнер з `Dockerfile`.
- **База даних:** Render PostgreSQL (Managed).
- **Підключення до БД:** через змінні середовища; у коді й Git паролів немає.

## Що змінилося порівняно з лаб. 10

| Що | Де |
|---|---|
| Драйвер PostgreSQL і `flyway-database-postgresql` | `persistence/pom.xml` |
| `spring.datasource.*` зі змінних середовища (локально – H2, на сервері – PostgreSQL) | `application.yaml` |
| `ddl-auto: validate`, `server.port: ${PORT:8080}`, `forward-headers-strategy` | `application.yaml` |
| Профіль `prod`: без SQL у логах, кеш шаблонів, без H2 Console | `application-prod.yaml` |
| Actuator: `/actuator/health`, `/actuator/info` (відкриті), `/actuator/metrics` (ADMIN) | `web/pom.xml`, `SecurityConfig` |
| Листи через Resend HTTP API (Mail-fix) | `ResendClient`, `MailService` |
| URL бази у форматі Render (`postgresql://...`) перетворюється в JDBC автоматично | `DatabaseUrlPostProcessor` |
| Docker-образ (двоетапний) | `Dockerfile`, `.dockerignore`, `web/Dockerfile` |
| CI/CD | `.github/workflows/ci.yml` |

Міграції V1–V3 не змінювалися: ті самі скрипти працюють на H2 і PostgreSQL.

## Змінні середовища

| Змінна | Значення на Render | Обовʼязкова |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<host>:5432/<database>` з Internal Database URL (або сам Internal URL `postgresql://...`) | так |
| `SPRING_DATASOURCE_USERNAME` | Username бази | так |
| `SPRING_DATASOURCE_PASSWORD` | Password бази | так |
| `APP_BASE_URL` | `https://<імʼя-сервісу>.onrender.com` (для посилань у листах) | так |
| `RESEND_API_KEY` | ключ з resend.com | для листів |
| `APP_MAIL_ADMIN` | ваша пошта (та, з якою реєструвалися на Resend) | для листів |
| `MAIL_FROM` | `Book App <onboarding@resend.dev>` (за замовчуванням) | ні |
| `APP_SHOW_CONFIRM_LINK` | `true` – показувати посилання підтвердження на сторінці, якщо лист не надіслано | ні |
| `PORT` | задає сам Render | – |
| `SPRING_PROFILES_ACTIVE` | `prod` (вже задано в Dockerfile) | – |

## Розгортання: крок за кроком

### 1. Гілки в GitHub
```
git checkout -b predeploy
git add .
git commit -m "Final lab: Docker, PostgreSQL, Actuator, CI for Render"
git push -u origin predeploy
git push origin predeploy:deploy
```
Гілка `deploy` створюється один раз; далі її оновлює GitHub Actions.
Перевірка: вкладка **Actions** у репозиторії → workflow «Java CI with Maven» зелений.

### 2. PostgreSQL на Render
1. https://dashboard.render.com → **New** → **Postgres**.
2. Name `mpf-labs-db`, Database `mpf_labs`, User `mpf_user`, Region – наприклад **Frankfurt (EU Central)**,
   PostgreSQL Version 16 (якщо є; інакше залишити за замовчуванням), Plan **Free** → **Create Database**.
3. На сторінці бази → **Connect** → **Internal** → скопіювати **Internal Database URL**:
   `postgresql://mpf_user:ПАРОЛЬ@dpg-xxxxxxxx-a/mpf_labs`.
4. Перетворити в JDBC: `jdbc:postgresql://dpg-xxxxxxxx-a:5432/mpf_labs`
   (замінити `postgresql://` на `jdbc:postgresql://`, прибрати `mpf_user:ПАРОЛЬ@`, додати `:5432`).

### 3. Resend (листи, необовʼязково)
1. https://resend.com → Sign up → **API Keys** → **Create API Key** (Sending access) → скопіювати ключ `re_...`
   (його показують лише один раз).
2. На безкоштовному тарифі листи йдуть лише на пошту, з якою ви зареєструвалися в Resend.

### 4. Web Service на Render
1. **New** → **Web Service** → **Git Provider: GitHub** → репозиторій `guestbook`.
2. Branch **deploy**, Language/Runtime **Docker**, Region – **той самий, що в бази**,
   Dockerfile Path `./Dockerfile`, Instance Type **Free**.
3. **Environment Variables** – додати змінні з таблиці вище.
4. **Advanced** → Health Check Path `/actuator/health`.
5. **Deploy Web Service**. Перша збірка триває 5–10 хвилин.

### 5. Перевірка
- **Logs**: `Successfully applied 3 migrations to schema "public"`, `Started AppInit`, без ERROR.
- `https://<імʼя>.onrender.com/actuator/health` → `{"status":"UP"}`.
- `https://<імʼя>.onrender.com/` → форма входу; увійти `admin` / `admin123` або зареєструватися.
- Дані в хмарній базі: на сторінці бази → **Connect** → **External** → команда **PSQL Command**, або DBeaver з External URL.

Безкоштовний сервіс «засинає» після 15 хвилин без запитів: перше відкриття після паузи триває до хвилини.
Безкоштовна база на Render діє 30 днів.

## Локальний запуск

```bash
mvn clean install                 # 122 тести на H2
mvn -pl web spring-boot:run       # H2, http://localhost:8080
```

З локальною PostgreSQL (якщо встановлена):
```
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/mpf_labs
SPRING_DATASOURCE_USERNAME=mpf_user
SPRING_DATASOURCE_PASSWORD=mpf_pass
```

## Користувачі з міграцій

| Логін | Пароль | Роль |
|---|---|---|
| admin | admin123 | ADMIN |
| dmytro | user123 | USER |
| olena | user123 | USER |

## Перевірено

- усі 122 тести проходять і на H2, і на PostgreSQL 16 (як у GitHub Actions);
- запуск з профілем `prod` на PostgreSQL 16: Flyway застосував V1–V3, Hibernate `validate` без помилок,
  `/actuator/health` → `UP`, реєстрація, вхід, відгуки, ролі; дані видно в таблицях PostgreSQL;
- кроки `Dockerfile` (`dependency:go-offline`, `package`) виконано з порожнім кешем Maven.
