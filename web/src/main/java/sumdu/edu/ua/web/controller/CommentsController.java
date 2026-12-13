package sumdu.edu.ua.web.controller;

import java.net.URI;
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
 * Замінює обробку відгуків з BooksServlet / CommentsServlet.
 *   POST   /comments                                 додати відгук (201)
 *   GET    /books/{bookId}/comments?page=&size=      відгуки до книги
 *   DELETE /books/{bookId}/comments/{commentId}      видалити відгук (204; 409, якщо старший за 24 год)
 */
@RestController
public class CommentsController {
  private static final Logger log = LoggerFactory.getLogger(CommentsController.class);

  private final CommentService comments;

  public CommentsController(CommentService comments) {
    this.comments = comments;
  }

  @PostMapping("/comments")
  public ResponseEntity<Comment> add(@RequestBody CommentRequest req) {
    if (req.bookId() == null) {
      throw new ValidationException("bookId is required");
    }
    Comment c = comments.add(req.bookId(), req.author(), req.text());
    log.info("Comment created: id={}, bookId={}, author='{}', length={}",
        c.getId(), c.getBookId(), c.getAuthor(), c.getText().length());
    return ResponseEntity.created(URI.create("/books/" + c.getBookId())).body(c);
  }

  @GetMapping("/books/{bookId}/comments")
  public Page<Comment> list(@PathVariable long bookId,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "20") int size) {
    return comments.list(bookId, page, size);
  }

  @DeleteMapping("/books/{bookId}/comments/{commentId}")
  public ResponseEntity<Void> delete(@PathVariable long bookId, @PathVariable long commentId) {
    Comment c = comments.delete(bookId, commentId);
    log.info("Comment deleted: id={}, bookId={}, author='{}'", commentId, bookId, c.getAuthor());
    return ResponseEntity.noContent().build();
  }
}
