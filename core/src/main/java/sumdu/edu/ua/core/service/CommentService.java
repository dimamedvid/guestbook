package sumdu.edu.ua.core.service;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.ForbiddenException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

/**
 * Бізнес-правила для відгуків:
 * автор відгуку – користувач, який увійшов у систему;
 * видалити відгук може адміністратор або сам автор протягом 24 годин після створення.
 */
@Transactional
public class CommentService {
  public static final int MAX_TEXT = 1000;
  public static final Duration DELETE_WINDOW = Duration.ofHours(24);

  private final CommentRepositoryPort comments;
  private final CatalogRepositoryPort books;
  private final UserService users;
  private final Clock clock;

  public CommentService(CommentRepositoryPort comments, CatalogRepositoryPort books, UserService users) {
    this(comments, books, users, Clock.systemUTC());
  }

  /** Clock передається ззовні, щоб правило 24 годин можна було перевірити в тестах. */
  public CommentService(CommentRepositoryPort comments, CatalogRepositoryPort books, UserService users, Clock clock) {
    this.comments = comments;
    this.books = books;
    this.users = users;
    this.clock = clock;
  }

  /** Додає відгук від імені користувача username (логін береться з сесії, а не з форми). */
  public Comment add(long bookId, String username, String text) {
    BookService.requireId(bookId, "bookId");
    requireBook(bookId);
    String t = BookService.requireText(text, "text", MAX_TEXT);
    User user = users.findByUsername(username);
    return comments.add(bookId, user.getId(), t);
  }

  public Page<Comment> list(long bookId, int page, int size) {
    BookService.requireId(bookId, "bookId");
    requireBook(bookId);
    if (page < 0 || size < 1 || size > BookService.MAX_PAGE_SIZE) {
      throw new ValidationException("invalid page or size");
    }
    return comments.listByBook(bookId, new PageRequest(page, size));
  }

  /** Усі відгуки користувача (сторінка /users/{id}/comments). Неіснуючий користувач – 404. */
  public List<Comment> getCommentsByUser(long userId) {
    users.findById(userId);
    return comments.findByUser(userId);
  }

  /** Чи може користувач видалити цей відгук (для кнопки «Видалити» на сторінці). */
  public boolean canDelete(Comment comment, User actor) {
    if (actor.isAdmin()) {
      return true;
    }
    return comment.getUserId() != null && comment.getUserId() == actor.getId() && isFresh(comment);
  }

  /**
   * Видаляє відгук. Адміністратор видаляє будь-який відгук,
   * користувач – лише свій і лише протягом 24 годин. Дата створення береться з бази.
   */
  public Comment delete(long bookId, long commentId, String actorUsername) {
    BookService.requireId(bookId, "bookId");
    BookService.requireId(commentId, "commentId");
    Comment comment = comments.findById(bookId, commentId)
        .orElseThrow(() -> new NotFoundException(
            "Comment " + commentId + " for book " + bookId + " not found"));
    User actor = users.findByUsername(actorUsername);

    if (!actor.isAdmin()) {
      if (comment.getUserId() == null || comment.getUserId() != actor.getId()) {
        throw new ForbiddenException("Only the author or an administrator can delete this comment");
      }
      if (!isFresh(comment)) {
        throw new ConflictException("Comment is older than 24 hours and cannot be deleted");
      }
    }
    comments.delete(bookId, commentId);
    return comment;
  }

  private boolean isFresh(Comment comment) {
    return Duration.between(comment.getCreatedAt(), clock.instant()).compareTo(DELETE_WINDOW) <= 0;
  }

  private void requireBook(long bookId) {
    if (books.findById(bookId).isEmpty()) {
      throw new NotFoundException("Book " + bookId + " not found");
    }
  }
}
