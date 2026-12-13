package sumdu.edu.ua.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Логує кожен запит, який пройшов через DispatcherServlet:
 * до виклику контролера – метод, адресу і метод контролера, що його обробить;
 * після – код відповіді.
 */
@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {
  private static final Logger log = LoggerFactory.getLogger(RequestLoggingInterceptor.class);

  @Override
  public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) {
    if (handler instanceof HandlerMethod method) {
      log.info("{} {} -> {}.{}()", req.getMethod(), req.getRequestURI(),
          method.getBeanType().getSimpleName(), method.getMethod().getName());
    }
    return true;
  }

  @Override
  public void afterCompletion(HttpServletRequest req, HttpServletResponse resp, Object handler, Exception ex) {
    if (handler instanceof HandlerMethod) {
      log.info("{} {} <- {}", req.getMethod(), req.getRequestURI(), resp.getStatus());
    }
  }
}
