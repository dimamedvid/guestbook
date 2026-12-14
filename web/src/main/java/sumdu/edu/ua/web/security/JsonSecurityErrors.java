package sumdu.edu.ua.web.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Помилки безпеки для REST API у тому ж JSON-форматі, що й ApiExceptionHandler:
 *   401 – запит без логіна/пароля або з неправильними (WWW-Authenticate: Basic);
 *   403 – користувач увійшов, але його роль не дозволяє дію.
 */
@Component
public class JsonSecurityErrors implements AuthenticationEntryPoint, AccessDeniedHandler {
  private static final Logger audit = LoggerFactory.getLogger("security.audit");

  private final ObjectMapper mapper;

  public JsonSecurityErrors(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public void commence(HttpServletRequest req, HttpServletResponse resp, AuthenticationException e) throws IOException {
    audit.warn("API 401 {} {} – {}", req.getMethod(), req.getRequestURI(), e.getMessage());
    resp.setHeader("WWW-Authenticate", "Basic realm=\"book-catalog\"");
    write(resp, req, HttpStatus.UNAUTHORIZED, "Authentication required");
  }

  @Override
  public void handle(HttpServletRequest req, HttpServletResponse resp, AccessDeniedException e) throws IOException {
    String user = req.getUserPrincipal() == null ? "anonymous" : req.getUserPrincipal().getName();
    audit.warn("API 403 user={} {} {}", user, req.getMethod(), req.getRequestURI());
    write(resp, req, HttpStatus.FORBIDDEN, "Access denied");
  }

  private void write(HttpServletResponse resp, HttpServletRequest req, HttpStatus status, String message) throws IOException {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("timestamp", Instant.now().toString());
    body.put("status", status.value());
    body.put("error", status.getReasonPhrase());
    body.put("message", message);
    body.put("path", req.getRequestURI());
    resp.setStatus(status.value());
    resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
    resp.setCharacterEncoding("UTF-8");
    mapper.writeValue(resp.getOutputStream(), body);
  }
}
