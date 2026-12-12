package sumdu.edu.ua.web.controller;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.dto.CommentRequest;

/**
 * Маршрути відгуків:
 *   GET    /api/books/{bookId}/comments?page=&size=      відгуки до книги
 *   POST   /api/comments  {"bookId","author","text"}      додати відгук (201)
 *   DELETE /api/books/{bookId}/comments/{commentId}       видалити відгук (204; 409, якщо старший за 24 год)
 */
public class CommentsController {
  private static final Logger log = LoggerFactory.getLogger(CommentsController.class);
  private final CommentService comments;

  public CommentsController(CommentService comments) {
    this.comments = comments;
  }

  public void registerRoutes(Javalin app) {
    app.get("/api/books/{bookId}/comments", this::listComments);
    app.post("/api/comments", this::addComment);
    app.delete("/api/books/{bookId}/comments/{commentId}", this::deleteComment);
  }

  private void listComments(Context ctx) {
    long bookId = Params.longParam(ctx.pathParam("bookId"), "bookId");
    int page = Params.intParam(ctx.queryParam("page"), "page", 0);
    int size = Params.intParam(ctx.queryParam("size"), "size", 20);
    ctx.json(comments.list(bookId, page, size));
  }

  private void addComment(Context ctx) {
    CommentRequest req = ctx.bodyAsClass(CommentRequest.class);
    if (req.bookId() == null) {
      throw new ValidationException("bookId is required");
    }
    Comment c = comments.add(req.bookId(), req.author(), req.text());
    log.info("Comment created: id={}, bookId={}, author='{}', length={}",
        c.getId(), c.getBookId(), c.getAuthor(), c.getText().length());
    ctx.status(201).json(c);
  }

  private void deleteComment(Context ctx) {
    long bookId = Params.longParam(ctx.pathParam("bookId"), "bookId");
    long commentId = Params.longParam(ctx.pathParam("commentId"), "commentId");
    Comment c = comments.delete(bookId, commentId);
    log.info("Comment deleted: id={}, bookId={}, author='{}'", commentId, bookId, c.getAuthor());
    ctx.status(204);
  }
}
