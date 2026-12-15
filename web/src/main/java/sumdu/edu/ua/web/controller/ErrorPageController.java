package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Сторінки помилок /403 і /404.
 * На /403 Spring Security перенаправляє (forward) при порушенні прав доступу (LoggingAccessDeniedHandler).
 * Обидві адреси можна відкрити і напряму. Статус відповіді відповідає помилці.
 */
@Controller
public class ErrorPageController {

  @RequestMapping("/403")
  public String forbidden(Model model, HttpServletResponse resp) {
    resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
    model.addAttribute("status", 403);
    return "error";
  }

  /**
   * Сторінка, на яку ViewExceptionHandler робить redirect при порушенні бізнес-правил.
   * Статус і текст приходять у flash-атрибутах; без них (сторінку відкрили напряму) – на каталог.
   */
  @RequestMapping("/error-page")
  public String errorPage(Model model) {
    return model.containsAttribute("detail") ? "error" : "redirect:/books";
  }

  @RequestMapping("/404")
  public String notFound(Model model, HttpServletResponse resp) {
    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
    model.addAttribute("status", 404);
    return "error";
  }
}
