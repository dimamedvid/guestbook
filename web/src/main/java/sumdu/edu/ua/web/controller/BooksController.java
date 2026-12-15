package sumdu.edu.ua.web.controller;

import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sumdu.edu.ua.config.CatalogProperties;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.form.BookForm;
import sumdu.edu.ua.web.form.CommentForm;
import sumdu.edu.ua.web.mail.MailService;
import sumdu.edu.ua.web.service.BookPageService;

/**
 * MVC-контролер каталогу. Методи повертають не JSON, а ім'я шаблону:
 * Spring передає Model у Thymeleaf, і той генерує HTML з templates/&lt;ім'я&gt;.html.
 *   GET  /books?q=&page=&size=&sort=   books.html          список книг
 *   GET  /books/add                     book-form.html      форма додавання
 *   POST /books/add                     redirect:/books     збереження + лист адміністратору (або форма з помилками)
 *   GET  /books/{id}                    book-comments.html  книга з відгуками
 *   POST /books/{id}/comments           redirect:/books/{id} додати відгук (автор – поточний користувач)
 * Видалення відгуку – у CommentsController (POST /comments/delete).
 *   GET  /books/{id}/edit               book-form.html      форма редагування (ADMIN)
 *   POST /books/{id}/edit               redirect:/books/{id} зберегти зміни (ADMIN)
 *   POST /books/{id}/delete             redirect:/books     видалити книгу разом з відгуками (ADMIN)
 */
@Controller
@RequestMapping("/books")
public class BooksController {
  private static final Logger log = LoggerFactory.getLogger(BooksController.class);

  private final BookService books;
  private final BookPageService pages;
  private final CatalogProperties catalog;
  private final MailService mail;
  private final CommentService comments;

  public BooksController(BookService books, BookPageService pages, CatalogProperties catalog,
                         MailService mail, CommentService comments) {
    this.books = books;
    this.pages = pages;
    this.catalog = catalog;
    this.mail = mail;
    this.comments = comments;
  }

  @GetMapping
  public String list(@RequestParam(required = false) String q,
                     @RequestParam(defaultValue = "0") int page,
                     @RequestParam(required = false) Integer size,
                     @RequestParam(defaultValue = "title") String sort,
                     Model model) {
    int pageSize = size == null ? catalog.defaultPageSize() : size;
    model.addAttribute("result", books.search(q, page, pageSize, sort));
    model.addAttribute("q", q == null ? "" : q.trim());
    model.addAttribute("sort", sort);
    model.addAttribute("size", pageSize);
    return "books";
  }

  @GetMapping("/add")
  public String addForm(Model model) {
    model.addAttribute("bookForm", new BookForm());
    return "book-form";
  }

  /**
   * Form binding: Spring створює BookForm і заповнює його полями форми (title, author, pubYear).
   * Помилки перевірки записуються в BindingResult і показуються біля полів через th:errors.
   */
  @PostMapping("/add")
  public String add(@ModelAttribute("bookForm") BookForm form, BindingResult errors,
                    RedirectAttributes redirect) {
    if (form.getTitle() == null || form.getTitle().isBlank()) {
      errors.rejectValue("title", "error.required");
    }
    if (form.getAuthor() == null || form.getAuthor().isBlank()) {
      errors.rejectValue("author", "error.required");
    }
    if (form.getPubYear() == null && !errors.hasFieldErrors("pubYear")) {
      errors.rejectValue("pubYear", "error.required");
    }
    if (errors.hasErrors()) {
      return "book-form";
    }
    try {
      Book saved = books.add(form.getTitle(), form.getAuthor(), form.getPubYear());
      log.info("Book created: id={}, title='{}'", saved.getId(), saved.getTitle());
      redirect.addFlashAttribute("flash", "flash.bookAdded");
      redirect.addFlashAttribute("flashArg", saved.getTitle());

      // лист про нову книгу (FreeMarker + SMTP); помилка пошти не скасовує збереження книги
      switch (mail.sendNewBookEmail(saved)) {
        case SENT -> redirect.addFlashAttribute("flashMail", "flash.mailSent");
        case NOT_CONFIGURED -> redirect.addFlashAttribute("flashMail", "flash.mailNotConfigured");
        case FAILED -> redirect.addFlashAttribute("flashMail", "flash.mailFailed");
      }
      redirect.addFlashAttribute("flashMailArg", mail.recipient());
      return "redirect:/books";
    } catch (ValidationException e) {
      // правила з core (наприклад, рік у майбутньому або задовга назва)
      errors.reject("error.invalid", new Object[] {e.getMessage()}, e.getMessage());
      return "book-form";
    }
  }

  /** Новий відгук. Текст перевіряє CommentService (InvalidCommentException) – помилка показується біля поля. */
  @PostMapping("/{id}/comments")
  public String addComment(@PathVariable long id,
                           @ModelAttribute("commentForm") CommentForm form, BindingResult errors,
                           Model model, RedirectAttributes redirect, Principal principal) {
    if (form.getText() == null || form.getText().isBlank()) {
      errors.rejectValue("text", "error.required");
    }
    if (!errors.hasErrors()) {
      try {
        Comment c = comments.add(id, principal.getName(), form.getText());
        log.info("Comment created: id={}, bookId={}, author='{}', length={}",
            c.getId(), id, c.getAuthor(), c.getText().length());
        redirect.addFlashAttribute("flash", "flash.commentAdded");
        return "redirect:/books/" + id;
      } catch (ValidationException e) {
        errors.rejectValue("text", "error.invalid", new Object[] {e.getMessage()}, e.getMessage());
      }
    }
    // показуємо ту саму сторінку з помилкою біля поля
    var page = pages.load(id);
    model.addAttribute("book", page.book());
    model.addAttribute("comments", page.comments());
    return "book-comments";
  }

  @GetMapping("/{id}/edit")
  public String editForm(@PathVariable long id, Model model) {
    Book book = books.get(id);
    var form = new BookForm();
    form.setTitle(book.getTitle());
    form.setAuthor(book.getAuthor());
    form.setPubYear(book.getPubYear());
    model.addAttribute("bookForm", form);
    model.addAttribute("editId", id);
    return "book-form";
  }

  @PostMapping("/{id}/edit")
  public String edit(@PathVariable long id, @ModelAttribute("bookForm") BookForm form, BindingResult errors,
                     Model model, RedirectAttributes redirect) {
    model.addAttribute("editId", id);
    if (form.getTitle() == null || form.getTitle().isBlank()) {
      errors.rejectValue("title", "error.required");
    }
    if (form.getAuthor() == null || form.getAuthor().isBlank()) {
      errors.rejectValue("author", "error.required");
    }
    if (form.getPubYear() == null && !errors.hasFieldErrors("pubYear")) {
      errors.rejectValue("pubYear", "error.required");
    }
    if (errors.hasErrors()) {
      return "book-form";
    }
    try {
      Book saved = books.update(id, form.getTitle(), form.getAuthor(), form.getPubYear());
      log.info("Book updated: id={}, title='{}'", id, saved.getTitle());
      redirect.addFlashAttribute("flash", "flash.bookUpdated");
      return "redirect:/books/" + id;
    } catch (ValidationException e) {
      errors.reject("error.invalid", new Object[] {e.getMessage()}, e.getMessage());
      return "book-form";
    }
  }

  @PostMapping("/{id}/delete")
  public String delete(@PathVariable long id, RedirectAttributes redirect) {
    Book book = books.get(id);
    books.delete(id);
    log.info("Book deleted: id={}, title='{}'", id, book.getTitle());
    redirect.addFlashAttribute("flash", "flash.bookDeleted");
    redirect.addFlashAttribute("flashArg", book.getTitle());
    return "redirect:/books";
  }

  @GetMapping("/{id}")
  public String book(@PathVariable long id, Model model) {
    var page = pages.load(id);
    model.addAttribute("book", page.book());
    model.addAttribute("comments", page.comments());
    if (!model.containsAttribute("commentForm")) {
      model.addAttribute("commentForm", new CommentForm());
    }
    return "book-comments";
  }
}
