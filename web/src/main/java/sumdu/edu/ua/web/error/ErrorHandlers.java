package sumdu.edu.ua.web.error;

import com.fasterxml.jackson.core.JacksonException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import io.javalin.http.HttpStatus;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;

/**
 * Централізована обробка помилок через app.exception() замість try/catch у кожному маршруті.
 * Формат відповіді однаковий для всіх помилок:
 *   {"timestamp": "...", "status": 404, "error": "Not Found", "message": "...", "path": "/api/books/999"}
 * Логування: WARN для 4xx, ERROR зі стектрейсом для 5xx.
 */
public final class ErrorHandlers {
  private static final Logger log = LoggerFactory.getLogger(ErrorHandlers.class);

  private ErrorHandlers() {}

  public static void register(Javalin app) {
    // помилки бізнес-правил і валідації з core
    app.exception(ValidationException.class, (e, ctx) -> respond(ctx, HttpStatus.BAD_REQUEST, e.getMessage(), null));
    app.exception(NotFoundException.class, (e, ctx) -> respond(ctx, HttpStatus.NOT_FOUND, e.getMessage(), null));
    app.exception(ConflictException.class, (e, ctx) -> respond(ctx, HttpStatus.CONFLICT, e.getMessage(), null));

    // ctx.bodyAsClass(): некоректний JSON у тілі запиту
    app.exception(JacksonException.class, (e, ctx) ->
        respond(ctx, HttpStatus.BAD_REQUEST, "request body must be valid JSON", null));

    // вбудовані відповіді Javalin (наприклад MethodNotAllowedResponse)
    app.exception(HttpResponseException.class, (e, ctx) ->
        respond(ctx, HttpStatus.forStatus(e.getStatus()), e.getMessage(), null));

    // усе інше – 500 без внутрішніх деталей для клієнта
    app.exception(Exception.class, (e, ctx) ->
        respond(ctx, HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", e));

    // маршрут не знайдено: Javalin сам ставить 404, ми лише повертаємо той самий JSON-формат.
    // Якщо 404 уже сформовано обробником винятків вище (наприклад, книги немає), не перезаписуємо.
    app.error(404, ctx -> {
      if (ctx.attribute(WRITTEN) == null) {
        respond(ctx, HttpStatus.NOT_FOUND, "No route for " + ctx.method() + " " + ctx.path(), null);
      }
    });
  }

  private static final String WRITTEN = "error-response-written";

  private static void respond(Context ctx, HttpStatus status, String message, Throwable error) {
    ctx.attribute(WRITTEN, true);
    if (status.getCode() >= 500) {
      log.error("{} {} -> {} {}", ctx.method(), ctx.path(), status.getCode(), message, error);
    } else {
      log.warn("{} {} -> {} {}", ctx.method(), ctx.path(), status.getCode(), message);
    }
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("timestamp", Instant.now().toString());
    body.put("status", status.getCode());
    body.put("error", status.getMessage());
    body.put("message", message == null || message.isBlank() ? status.getMessage() : message);
    body.put("path", ctx.path());
    ctx.status(status).json(body);
  }
}
