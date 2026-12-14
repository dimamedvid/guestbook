package sumdu.edu.ua.web.error;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.ForbiddenException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;

/**
 * Обробка помилок HTML-сторінок: замість JSON показується шаблон error.html
 * з правильним HTTP-статусом і перекладеним текстом.
 * Діє після ApiExceptionHandler (той перехоплює помилки REST-контролерів першим).
 */
@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class ViewExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ViewExceptionHandler.class);

  @ExceptionHandler({ValidationException.class, MethodArgumentTypeMismatchException.class})
  public ModelAndView badRequest(Exception e, HttpServletRequest req, HttpServletResponse resp) {
    String detail = e instanceof MethodArgumentTypeMismatchException m ? m.getName() + " must be a number" : e.getMessage();
    return page(HttpStatus.BAD_REQUEST, detail, req, resp, null);
  }

  @ExceptionHandler({NotFoundException.class, NoHandlerFoundException.class, NoResourceFoundException.class})
  public ModelAndView notFound(Exception e, HttpServletRequest req, HttpServletResponse resp) {
    String detail = e instanceof NotFoundException ? e.getMessage() : req.getRequestURI();
    return page(HttpStatus.NOT_FOUND, detail, req, resp, null);
  }

  /** Правило з core: наприклад, видалення чужого відгуку. */
  @ExceptionHandler(ForbiddenException.class)
  public ModelAndView forbidden(ForbiddenException e, HttpServletRequest req, HttpServletResponse resp) {
    return page(HttpStatus.FORBIDDEN, e.getMessage(), req, resp, null);
  }

  /**
   * Відмову від @PreAuthorize / @RolesAllowed не обробляємо тут, а передаємо далі:
   * її перехопить фільтр Spring Security і покаже /403 (або відправить гостя на /login).
   */
  @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
  public void security(RuntimeException e) {
    throw e;
  }

  @ExceptionHandler(ConflictException.class)
  public ModelAndView conflict(ConflictException e, HttpServletRequest req, HttpServletResponse resp) {
    return page(HttpStatus.CONFLICT, e.getMessage(), req, resp, null);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ModelAndView method(HttpRequestMethodNotSupportedException e, HttpServletRequest req, HttpServletResponse resp) {
    return page(HttpStatus.METHOD_NOT_ALLOWED, e.getMessage(), req, resp, null);
  }

  @ExceptionHandler(Exception.class)
  public ModelAndView unexpected(Exception e, HttpServletRequest req, HttpServletResponse resp) {
    return page(HttpStatus.INTERNAL_SERVER_ERROR, null, req, resp, e);
  }

  private static ModelAndView page(HttpStatus status, String detail, HttpServletRequest req,
                                   HttpServletResponse resp, Throwable cause) {
    if (status.is5xxServerError()) {
      log.error("{} {} -> {}", req.getMethod(), req.getRequestURI(), status.value(), cause);
    } else {
      log.warn("{} {} -> {} {}", req.getMethod(), req.getRequestURI(), status.value(), detail);
    }
    resp.setStatus(status.value());
    ModelAndView mv = new ModelAndView("error", status);
    mv.addObject("status", status.value());
    mv.addObject("detail", detail);
    return mv;
  }
}
