package sumdu.edu.ua.web.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;

/**
 * Єдиний формат помилок. Будь-яка помилка (виняток із сервісу або sendError контейнера)
 * повертається як JSON:
 *   {"timestamp": "...", "status": 404, "error": "Not Found", "message": "...", "path": "/books/999"}
 * Логування: WARN для 4xx, ERROR (зі стектрейсом) для 5xx.
 */
public class ErrorFilter implements Filter {
  private static final Logger log = LoggerFactory.getLogger(ErrorFilter.class);
  private static final ObjectMapper OM = new ObjectMapper();

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    var req = (HttpServletRequest) request;
    var resp = (HttpServletResponse) response;
    try {
      chain.doFilter(req, new ErrorAwareResponse(req, resp));
    } catch (Exception e) {
      Throwable cause = rootCause(e);
      int status = statusFor(cause);
      String message = status == 500 ? "Internal server error" : cause.getMessage();
      writeError(req, resp, status, message, status == 500 ? e : null);
    }
  }

  static int statusFor(Throwable t) {
    if (t instanceof ValidationException) return HttpServletResponse.SC_BAD_REQUEST;
    if (t instanceof NotFoundException) return HttpServletResponse.SC_NOT_FOUND;
    if (t instanceof ConflictException) return HttpServletResponse.SC_CONFLICT;
    return HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
  }

  /** Шукає наш доменний виняток усередині обгорток ServletException/JspException. */
  private static Throwable rootCause(Throwable e) {
    Throwable t = e;
    while (t != null) {
      if (t instanceof ValidationException || t instanceof NotFoundException || t instanceof ConflictException) {
        return t;
      }
      Throwable next = t instanceof ServletException se && se.getRootCause() != null ? se.getRootCause() : t.getCause();
      if (next == t) break;
      t = next;
    }
    return e;
  }

  static void writeError(HttpServletRequest req, HttpServletResponse resp,
                         int status, String message, Throwable error) throws IOException {
    String path = req.getRequestURI();
    if (message == null || message.isBlank()) {
      message = reason(status);
    }
    if (status >= 500) {
      log.error("{} {} -> {} {}", req.getMethod(), path, status, message, error);
    } else {
      log.warn("{} {} -> {} {}", req.getMethod(), path, status, message);
    }

    if (resp.isCommitted()) {
      return;
    }
    resp.resetBuffer();
    resp.setStatus(status);
    resp.setContentType("application/json; charset=UTF-8");

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("timestamp", Instant.now().toString());
    body.put("status", status);
    body.put("error", reason(status));
    body.put("message", message);
    body.put("path", path);
    OM.writeValue(resp.getWriter(), body);
  }

  private static String reason(int status) {
    return switch (status) {
      case 400 -> "Bad Request";
      case 404 -> "Not Found";
      case 405 -> "Method Not Allowed";
      case 409 -> "Conflict";
      case 500 -> "Internal Server Error";
      default -> "HTTP " + status;
    };
  }

  /** Перехоплює sendError (наприклад 404 для невідомої адреси або 405), щоб і ці помилки були в JSON. */
  private static final class ErrorAwareResponse extends HttpServletResponseWrapper {
    private final HttpServletRequest req;

    ErrorAwareResponse(HttpServletRequest req, HttpServletResponse resp) {
      super(resp);
      this.req = req;
    }

    @Override
    public void sendError(int sc, String msg) throws IOException {
      writeError(req, (HttpServletResponse) getResponse(), sc, msg, null);
    }

    @Override
    public void sendError(int sc) throws IOException {
      writeError(req, (HttpServletResponse) getResponse(), sc, null, null);
    }
  }
}
