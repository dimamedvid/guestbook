package sumdu.edu.ua.web.error;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.ForbiddenException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;

/**
 * Обробка помилок REST API (/api/...): відповідь у JSON.
 * @RestControllerAdvice(annotations = RestController.class) діє лише на REST-контролери;
 * помилки HTML-сторінок обробляє ViewExceptionHandler. @ExceptionHandler
 * визначає, який HTTP-статус повернути. Формат відповіді однаковий:
 *   {"timestamp": "...", "status": 404, "error": "Not Found", "message": "...", "path": "/books/999"}
 * Логування: WARN для 4xx, ERROR зі стектрейсом для 5xx.
 */
@RestControllerAdvice(annotations = RestController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  // --- помилки бізнес-логіки з core ---

  @ExceptionHandler(ValidationException.class)
  public ResponseEntity<Map<String, Object>> validation(ValidationException e, HttpServletRequest req) {
    return error(HttpStatus.BAD_REQUEST, e.getMessage(), req, null);
  }

  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<Map<String, Object>> notFound(NotFoundException e, HttpServletRequest req) {
    return error(HttpStatus.NOT_FOUND, e.getMessage(), req, null);
  }

  @ExceptionHandler(ForbiddenException.class)
  public ResponseEntity<Map<String, Object>> forbidden(ForbiddenException e, HttpServletRequest req) {
    return error(HttpStatus.FORBIDDEN, e.getMessage(), req, null);
  }

  /** Відмову методного захисту передаємо фільтру Spring Security (він поверне 401/403 у JSON). */
  @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
  public void security(RuntimeException e) {
    throw e;
  }

  @ExceptionHandler(ConflictException.class)
  public ResponseEntity<Map<String, Object>> conflict(ConflictException e, HttpServletRequest req) {
    return error(HttpStatus.CONFLICT, e.getMessage(), req, null);
  }

  // --- помилки запиту, які кидає сам Spring MVC ---

  /** /books/abc або ?page=abc: значення не перетворюється в число. */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<Map<String, Object>> typeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
    return error(HttpStatus.BAD_REQUEST, e.getName() + " must be a number", req, null);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<Map<String, Object>> missingParam(MissingServletRequestParameterException e, HttpServletRequest req) {
    return error(HttpStatus.BAD_REQUEST, e.getParameterName() + " is required", req, null);
  }

  /** @RequestBody: порожнє тіло або некоректний JSON. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException e, HttpServletRequest req) {
    return error(HttpStatus.BAD_REQUEST, "request body must be valid JSON", req, null);
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<Map<String, Object>> mediaType(HttpMediaTypeNotSupportedException e, HttpServletRequest req) {
    return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type must be application/json", req, null);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<Map<String, Object>> method(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
    return error(HttpStatus.METHOD_NOT_ALLOWED, e.getMessage(), req, null);
  }

  /** Для адреси немає жодного контролера. */
  @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
  public ResponseEntity<Map<String, Object>> noRoute(Exception e, HttpServletRequest req) {
    return error(HttpStatus.NOT_FOUND, "No route for " + req.getMethod() + " " + req.getRequestURI(), req, null);
  }

  // --- усе інше ---

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> unexpected(Exception e, HttpServletRequest req) {
    return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", req, e);
  }

  private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message,
                                                           HttpServletRequest req, Throwable cause) {
    if (status.is5xxServerError()) {
      log.error("{} {} -> {} {}", req.getMethod(), req.getRequestURI(), status.value(), message, cause);
    } else {
      log.warn("{} {} -> {} {}", req.getMethod(), req.getRequestURI(), status.value(), message);
    }
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("timestamp", Instant.now().toString());
    body.put("status", status.value());
    body.put("error", status.getReasonPhrase());
    body.put("message", message);
    body.put("path", req.getRequestURI());
    return ResponseEntity.status(status).body(body);
  }
}
