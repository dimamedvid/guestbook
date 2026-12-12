package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.config.Beans;
import sumdu.edu.ua.web.controller.BooksController;
import sumdu.edu.ua.web.controller.CommentsController;
import sumdu.edu.ua.web.error.ErrorHandlers;

/** Точка входу: створює Javalin, реєструє middleware, обробники помилок і маршрути. */
public class JavalinBookApp {
  private static final Logger log = LoggerFactory.getLogger(JavalinBookApp.class);
  public static final int PORT = 8080;

  public static void main(String[] args) {
    Beans.init(); // схема БД і залежності (core-сервіси з JDBC-репозиторіями)
    create().start(PORT);
    log.info("App started at: http://localhost:{}/", PORT);
  }

  public static Javalin create() {
    Javalin app = Javalin.create(config -> {
      // Instant у JSON як рядок ISO-8601, а не число
      config.jsonMapper(new JavalinJackson().updateMapper(mapper -> mapper
          .registerModule(new JavaTimeModule())
          .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)));
      // index.html – простий клієнт REST API
      config.staticFiles.add("/public", Location.CLASSPATH);
      config.showJavalinBanner = false;
    });

    // Middleware: логування кожного HTTP-запиту
    app.before(ctx -> log.info("{} {}", ctx.method(), ctx.path()));
    app.after(ctx -> log.info("{} {} -> {}", ctx.method(), ctx.path(), ctx.status().getCode()));

    // Централізована обробка винятків
    ErrorHandlers.register(app);

    // Маршрути
    new BooksController(Beans.bookService()).registerRoutes(app);
    new CommentsController(Beans.commentService()).registerRoutes(app);
    return app;
  }
}
