package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Дані, потрібні фрагменту header.html на кожній HTML-сторінці.
 * currentPath – адреса поточної сторінки, щоб перемикач мови лишав користувача на ній.
 * Після POST (форма з помилками) повертаємося на /books, бо POST-адресу не можна відкрити посиланням.
 */
@ControllerAdvice(annotations = Controller.class)
public class ViewModelAdvice {

  @ModelAttribute("currentPath")
  public String currentPath(HttpServletRequest request) {
    return "GET".equals(request.getMethod()) ? request.getRequestURI() : "/books";
  }
}
