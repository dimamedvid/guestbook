# Лабораторна робота 7: FreeMarker і HTML-листи (Gmail SMTP)

Курс «Сучасні фреймворки програмування». Каталог книг з лабораторної 6.
Веб-сторінки, як і раніше, генерує Thymeleaf. FreeMarker використовується лише для листів:
після додавання книги через `/books/add` застосунок формує HTML-лист і надсилає його через SMTP.

## Як це працює

```
POST /books/add -> BooksController -> BookService.add (книга збережена)
                -> MailService.sendNewBookEmail(book)
                     -> EmailTemplateProcessor: mail-templates/new_book.ftl + модель -> HTML
                     -> JavaMailSender -> SMTP (Gmail) -> лист адміністратору
                -> redirect:/books + повідомлення "Лист надіслано" / "не налаштовано" / "не вдалося"
```

Якщо пошта не налаштована або SMTP недоступний, книга все одно зберігається, а помилка пишеться в лог.

## Структура

```
web/src/main/java/sumdu/edu/ua/
├─ config/EmailFreemarkerConfig.java   окрема конфігурація FreeMarker для mail-templates
├─ config/AppMailProperties.java       app.mail.* (кому, адреса сайту, логотип)
├─ web/mail/EmailTemplateProcessor.java шаблон + модель -> HTML
├─ web/mail/MailService.java           формує і надсилає MIME-лист (JavaMailSender)
└─ web/controller/MailPreviewController.java  GET /mail/preview/{bookId} – лист у браузері

web/src/main/resources/
├─ templates/                Thymeleaf-сторінки (без змін, лише рядок про результат надсилання)
├─ mail-templates/
│  ├─ new_book.ftl           лист "Нова книга в каталозі"
│  └─ layout/header.ftl, footer.ftl
└─ static/img/logo.png       логотип, у листі – через raw-URL з GitHub
```

## Шаблон листа

- змінні `${title}`, `${author}`, `${year}`, `${added}` (формат `yyyy-MM-dd HH:mm`);
- `<#if year < 2000>` – блок «Раритетне видання!»;
- логотип: `https://raw.githubusercontent.com/dimamedvid/guestbook/lab7-freemarker/web/src/main/resources/static/img/logo.png`;
- inline CSS: панель повідомлення, кнопка, футер «BookApp © рік»;
- `<#include "layout/header.ftl">` і `footer.ftl`;
- автоекранування HTML (`HTMLOutputFormat`), щоб дані книги не ламали лист.

## Налаштування Gmail

1. У Google-акаунті увімкніть **двоетапну перевірку** (Security → 2-Step Verification).
2. Створіть **пароль застосунку** (Security → App passwords), наприклад з назвою «Spring Boot App».
   Google покаже 16 символів – вводьте їх без пробілів.
3. **Не записуйте пароль у файли проєкту** – вони потрапляють на GitHub.
   Задайте змінні оточення в IntelliJ: Run → Edit Configurations → `AppInit` → Environment variables:
   ```
   MAIL_USERNAME=ваша_пошта@gmail.com;MAIL_PASSWORD=пароль_застосунку_16_символів
   ```
   Необов'язково: `MAIL_TO=інша_адреса@gmail.com` (кому надсилати; за замовчуванням – на `MAIL_USERNAME`).
4. Запустіть `AppInit`, додайте книгу через `/books/add`. У лозі має з'явитися
   `Email sent to ... with subject 'Нова книга в каталозі'`.

Для іншого сервісу (наприклад Mailtrap) задайте ще `MAIL_HOST` і `MAIL_PORT`.

Без цих змінних застосунок працює, але лист не надсилає (`Email not sent: SMTP is not configured`).
Вигляд листа можна подивитися в браузері: http://localhost:8080/mail/preview/1

## Версії

| Інструмент | Версія |
|---|---|
| JDK | 27 (код компілюється з `release` = 21, `-parameters`) |
| Maven | 3.9.16 (вбудований в IntelliJ IDEA) |
| Spring Boot | 3.3.4 |
| FreeMarker | 2.3.33 (`spring-boot-starter-freemarker`) |
| Thymeleaf | 3.1 |
| GreenMail (тести) | 2.0.1 |

## Запуск

```bash
mvn clean install            # збірка і 42 тести
mvn -pl web spring-boot:run  # http://localhost:8080/books
```

## Тести

| Тест | Що перевіряє |
|---|---|
| `MailTest` (GreenMail – вбудований SMTP) | лист приходить після `/books/add`; тема, отримувач, змінні, «Раритетне видання» для 1798 р. і його відсутність для 2021 р., логотип, футер, формат дати, екранування HTML, недоступний SMTP не ламає додавання, попередній перегляд |
| `ThymeleafTest` | сторінки Thymeleaf; без налаштованої пошти книга додається з повідомленням «не налаштовано» |
| `WebArchitectureTest`, тести core і persistence | архітектура і бізнес-правила |
