package sumdu.edu.ua.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Корінь сайту: префікс "redirect:" у назві представлення перенаправляє браузер на /books. */
@Controller
public class HomeController {

  @GetMapping("/")
  public String home() {
    return "redirect:/books";
  }
}
