package sumdu.edu.ua.web.controller;

import java.net.URI;
import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.dto.CommentRequest;

/**
 * REST API відгуків (JSON) з лаб. 5, перенесене під /api, бо /books тепер віддає HTML-сторінки.
 *   POST   /api/comments                                 додати відгук (201)
 *   GET    /api/books/{bookId}/comments?page=&size=      відгуки до книги
 *   DELETE /api/books/{bookId}/comments/{commentId}      видалити відгук (204; 403 – чужий; 400 – старший за 24 год)
 * Автор відгуку – користувач з HTTP Basic (Principal), а не поле в JSON.
 */
@RestController
public class CommentsApiController {
  private static final Logger log = LoggerFactory.getLogger(CommentsApiController.class);

  private final CommentService comments;

  public CommentsApiController(CommentService comments) {
    this.comments = comments;
  }

  @PostMapping("/api/comments")
  public ResponseEntity<Comment> add(@RequestBody CommentRequest req, Principal principal) {
    if (req.bookId() == null) {
      throw new ValidationException("bookId is required");
    }
    Comment c = comments.add(req.bookId(), principal.getName(), req.text());
    log.info("Comment created: id={}, bookId={}, author='{}', length={}",
        c.getId(), c.getBookId(), c.getAuthor(), c.getText().length());
    return ResponseEntity.created(URI.create("/api/books/" + c.getBookId() + "/comments")).body(c);
  }

  @GetMapping("/api/books/{bookId}/comments")
  public Page<Comment> list(@PathVariable long bookId,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "20") int size) {
    return comments.list(bookId, page, size);
  }

  @DeleteMapping("/api/books/{bookId}/comments/{commentId}")
  public ResponseEntity<Void> delete(@PathVariable long bookId, @PathVariable long commentId) {
    // клієнт API дату не передає, тому беремо її з БД; усі правила перевіряє CommentService.delete
    Comment c = comments.get(bookId, commentId);
    comments.delete(bookId, commentId, c.getCreatedAt());
    log.info("Comment deleted: id={}, bookId={}, author='{}'", commentId, bookId, c.getAuthor());
    return ResponseEntity.noContent().build();
  }
}
