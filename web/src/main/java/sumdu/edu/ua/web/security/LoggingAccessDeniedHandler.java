package sumdu.edu.ua.web.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.stereotype.Component;

/** Порушення прав на HTML-сторінках: запис в аудит-лог і сторінка /403 зі статусом 403. */
@Component
public class LoggingAccessDeniedHandler extends AccessDeniedHandlerImpl {
  private static final Logger audit = LoggerFactory.getLogger("security.audit");

  public LoggingAccessDeniedHandler() {
    setErrorPage("/403");
  }

  @Override
  public void handle(HttpServletRequest req, HttpServletResponse resp, AccessDeniedException e)
      throws IOException, ServletException {
    String user = req.getUserPrincipal() == null ? "anonymous" : req.getUserPrincipal().getName();
    audit.warn("ACCESS DENIED user={} {} {}", user, req.getMethod(), req.getRequestURI());
    super.handle(req, resp, e);
  }
}
