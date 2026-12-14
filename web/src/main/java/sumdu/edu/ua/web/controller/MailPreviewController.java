package sumdu.edu.ua.web.controller;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import sumdu.edu.ua.web.mail.MailService;
import sumdu.edu.ua.web.service.BookPageService;

/**
 * Попередній перегляд листа у браузері: той самий HTML, що піде поштою,
 * разом з відгуками до книги. Зручно перевіряти шаблон без SMTP.
 *   GET /mail/preview/{bookId}
 */
@Controller
public class MailPreviewController {

  private final MailService mail;
  private final BookPageService pages;

  public MailPreviewController(MailService mail, BookPageService pages) {
    this.mail = mail;
    this.pages = pages;
  }

  @GetMapping(value = "/mail/preview/{bookId}", produces = MediaType.TEXT_HTML_VALUE)
  @ResponseBody
  public String preview(@PathVariable long bookId) {
    var page = pages.load(bookId);
    return mail.renderNewBookEmail(page.book(), page.comments());
  }
}
