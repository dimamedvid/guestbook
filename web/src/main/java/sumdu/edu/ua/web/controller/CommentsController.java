package sumdu.edu.ua.web.controller;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sumdu.edu.ua.core.service.CommentService;

/**
 * Видалення відгуку (лаб. 10).
 *   POST /comments/delete   bookId, commentId, createdAt (ISO, напр. 2026-12-14T10:00:00Z)
 *
 * Контролер лише передає параметри сервісу: уся валідація (id, дата, правило 24 годин, автор)
 * – у CommentService з core. Успіх – redirect на сторінку книги.
 * Винятки сервісу перетворює на JSON-відповідь GlobalApiExceptionHandler:
 *   InvalidCommentDeleteException, CommentTooOldException -> 400, BookNotFoundException -> 404.
 *
 * createdAt не обовʼязковий на рівні Spring (required = false): якщо його немає,
 * відповідь формує саме сервіс (InvalidCommentDeleteException), а не Spring MVC.
 */
@Controller
@RequestMapping("/comments")
public class CommentsController {
  private static final Logger log = LoggerFactory.getLogger(CommentsController.class);

  private final CommentService commentService;

  public CommentsController(CommentService commentService) {
    this.commentService = commentService;
  }

  @PostMapping("/delete")
  public String delete(@RequestParam long bookId,
                       @RequestParam long commentId,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdAt,
                       RedirectAttributes redirect) {
    commentService.delete(bookId, commentId, createdAt);
    log.info("Comment deleted: id={}, bookId={}", commentId, bookId);
    redirect.addFlashAttribute("flash", "flash.commentDeleted");
    return "redirect:/books/" + bookId;
  }
}
