package sumdu.edu.ua.web.controller;

import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.form.CommentForm;
import sumdu.edu.ua.web.service.BookPageService;

/**
 * MVC-контролер відгуків (HTML-форми на сторінці книги). Автор – поточний користувач (Principal).
 *   POST /books/{id}/comments                       додати відгук
 *   POST /books/{id}/comments/{commentId}/delete    видалити відгук (HTML-форма не вміє DELETE)
 * Після успішної дії – redirect на сторінку книги (шаблон Post/Redirect/Get).
 */
@Controller
public class CommentsController {
  private static final Logger log = LoggerFactory.getLogger(CommentsController.class);

  private final CommentService comments;
  private final BookPageService pages;

  public CommentsController(CommentService comments, BookPageService pages) {
    this.comments = comments;
    this.pages = pages;
  }

  @PostMapping("/books/{id}/comments")
  public String add(@PathVariable long id,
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
        errors.reject("error.invalid", new Object[] {e.getMessage()}, e.getMessage());
      }
    }
    // показуємо ту саму сторінку з помилками біля полів форми
    var page = pages.load(id);
    model.addAttribute("book", page.book());
    model.addAttribute("comments", page.comments());
    return "book-comments";
  }

  @PostMapping("/books/{id}/comments/{commentId}/delete")
  public String delete(@PathVariable long id, @PathVariable long commentId,
                       RedirectAttributes redirect, Principal principal) {
    try {
      // чужий відгук – ForbiddenException з core, її перетворює на 403 ViewExceptionHandler
      Comment c = comments.delete(id, commentId, principal.getName());
      log.info("Comment deleted: id={}, bookId={}, author='{}'", commentId, id, c.getAuthor());
      redirect.addFlashAttribute("flash", "flash.commentDeleted");
    } catch (ConflictException e) {
      log.warn("POST /books/{}/comments/{}/delete -> 409 {}", id, commentId, e.getMessage());
      redirect.addFlashAttribute("flashError", "comments.tooOld");
    }
    return "redirect:/books/" + id;
  }
}
