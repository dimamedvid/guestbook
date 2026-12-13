package sumdu.edu.ua.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.view.RedirectView;

/**
 * Приклад звичайного @Controller (без @ResponseBody): метод повертає не дані, а представлення.
 * Тут це перенаправлення з кореня сайту на /books.
 */
@Controller
public class HomeController {

  @GetMapping("/")
  public RedirectView home() {
    return new RedirectView("/books");
  }
}
