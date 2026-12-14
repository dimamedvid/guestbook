package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.port.UserRepositoryPort;

/**
 * Дані, потрібні фрагменту header.html на кожній HTML-сторінці.
 * currentPath – адреса поточної сторінки, щоб перемикач мови лишав користувача на ній.
 * currentUser – користувач, який увійшов (або null для гостя); шаблони за ним вирішують,
 * які кнопки показати (наприклад, «Видалити» біля власного відгуку).
 */
@ControllerAdvice(annotations = Controller.class)
public class ViewModelAdvice {

  private final UserRepositoryPort users;

  public ViewModelAdvice(UserRepositoryPort users) {
    this.users = users;
  }

  @ModelAttribute("currentPath")
  public String currentPath(HttpServletRequest request) {
    return "GET".equals(request.getMethod()) ? request.getRequestURI() : "/books";
  }

  @ModelAttribute("currentUser")
  public User currentUser(Principal principal) {
    return principal == null ? null : users.findByUsername(principal.getName()).orElse(null);
  }
}
