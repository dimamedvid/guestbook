package sumdu.edu.ua.core.service;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.BookNotFoundException;
import sumdu.edu.ua.core.exception.CommentTooOldException;
import sumdu.edu.ua.core.exception.ForbiddenException;
import sumdu.edu.ua.core.exception.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exception.InvalidCommentException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.CurrentUserPort;

/**
 * Бізнес-правила для відгуків. Уся валідація тут, у core: контролери лише передають параметри,
 * а порушення правил повідомляються власними винятками (web перетворює їх на HTTP-відповіді).
 *
 * Видалення: коректні id, є дата створення, відгуку не більше 24 годин,
 * видаляє автор або адміністратор. Репозиторій викликається лише після всіх перевірок.
 */
@Transactional
public class CommentService {
  private static final Logger log = LoggerFactory.getLogger(CommentService.class);

  public static final int MIN_TEXT = 2;
  public static final int MAX_TEXT = 1000;
  public static final Duration DELETE_WINDOW = Duration.ofHours(24);
  /** Слова, з якими відгук не приймається (простий антиспам). */
  public static final Set<String> BANNED_WORDS = Set.of("казино", "casino", "кредит онлайн", "viagra");

  private final CommentRepositoryPort repo;
  private final CatalogRepositoryPort books;
  private final UserService users;
  private final CurrentUserPort currentUser;
  private final Clock clock;

  public CommentService(CommentRepositoryPort repo, CatalogRepositoryPort books,
                        UserService users, CurrentUserPort currentUser) {
    this(repo, books, users, currentUser, Clock.systemUTC());
  }

  /** Clock передається ззовні, щоб правило 24 годин можна було перевірити в тестах. */
  public CommentService(CommentRepositoryPort repo, CatalogRepositoryPort books,
                        UserService users, CurrentUserPort currentUser, Clock clock) {
    this.repo = repo;
    this.books = books;
    this.users = users;
    this.currentUser = currentUser;
    this.clock = clock;
  }

  // ---------------------------------------------------------------- видалення

  /**
   * Видаляє відгук.
   * 1) bookId > 0, commentId > 0, createdAt != null – інакше InvalidCommentDeleteException;
   * 2) createdAt не старший за 24 години – інакше CommentTooOldException;
   * 3) книга існує (BookNotFoundException), відгук існує (NotFoundException);
   * 4) createdAt приходить від клієнта, тому правило 24 годин ще раз перевіряється за датою з БД –
   *    підробити дату в запиті не вийде;
   * 5) видаляти може автор або ADMIN (ForbiddenException);
   * 6) лише після цього – repo.delete(bookId, commentId).
   */
  public void delete(long bookId, long commentId, Instant createdAt) {
    if (bookId <= 0 || commentId <= 0) {
      log.warn("Invalid delete request: bookId={}, commentId={}", bookId, commentId);
      throw new InvalidCommentDeleteException("Некоректний ідентифікатор книги або коментаря");
    }
    if (createdAt == null) {
      log.warn("Invalid delete request: createdAt is missing (bookId={}, commentId={})", bookId, commentId);
      throw new InvalidCommentDeleteException("Не вказано дату створення коментаря");
    }
    requireFresh(createdAt);

    if (books.findById(bookId).isEmpty()) {
      throw new BookNotFoundException(bookId);
    }
    Comment stored = repo.findById(bookId, commentId)
        .orElseThrow(() -> new NotFoundException(
            "Коментар з id=" + commentId + " до книги з id=" + bookId + " не знайдено"));
    requireFresh(stored.getCreatedAt());
    requireAuthorOrAdmin(stored);

    repo.delete(bookId, commentId);
  }

  /** Відгук за id (для REST API, де клієнт не передає дату створення). */
  public Comment get(long bookId, long commentId) {
    BookService.requireId(bookId, "bookId");
    BookService.requireId(commentId, "commentId");
    return repo.findById(bookId, commentId)
        .orElseThrow(() -> new NotFoundException(
            "Коментар з id=" + commentId + " до книги з id=" + bookId + " не знайдено"));
  }

  /** Чи показувати кнопку «Видалити»: автор або ADMIN, і відгуку ще немає 24 годин. */
  public boolean canDelete(Comment comment, User actor) {
    if (actor == null || !isFresh(comment.getCreatedAt())) {
      return false;
    }
    return actor.isAdmin() || (comment.getUserId() != null && comment.getUserId() == actor.getId());
  }

  // ---------------------------------------------------------------- додавання

  /**
   * Додає відгук від імені користувача username.
   * Текст перевіряє validateText (власний виняток InvalidCommentException).
   */
  public Comment add(long bookId, String username, String text) {
    BookService.requireId(bookId, "bookId");
    if (books.findById(bookId).isEmpty()) {
      throw new BookNotFoundException(bookId);
    }
    String t = validateText(text);
    User user = users.findByUsername(username);
    return repo.add(bookId, user.getId(), t);
  }

  /**
   * Перевірка тексту відгуку (+20%, лаб. 10): не порожній, від 2 до 1000 символів,
   * без заборонених слів. Повертає текст без пробілів по краях.
   */
  public String validateText(String text) {
    String t = text == null ? "" : text.strip();
    if (t.length() < MIN_TEXT) {
      throw new InvalidCommentException("Текст відгуку має містити щонайменше " + MIN_TEXT + " символи");
    }
    if (t.length() > MAX_TEXT) {
      throw new InvalidCommentException("Текст відгуку не може бути довшим за " + MAX_TEXT + " символів");
    }
    String lower = t.toLowerCase(Locale.ROOT);
    for (String word : BANNED_WORDS) {
      if (lower.contains(word)) {
        log.warn("Comment rejected: banned word '{}'", word);
        throw new InvalidCommentException("Відгук містить заборонене слово: " + word);
      }
    }
    return t;
  }

  // ---------------------------------------------------------------- читання

  public Page<Comment> list(long bookId, int page, int size) {
    BookService.requireId(bookId, "bookId");
    if (books.findById(bookId).isEmpty()) {
      throw new BookNotFoundException(bookId);
    }
    if (page < 0 || size < 1 || size > BookService.MAX_PAGE_SIZE) {
      throw new ValidationException("invalid page or size");
    }
    return repo.listByBook(bookId, new PageRequest(page, size));
  }

  /** Усі відгуки користувача (сторінка /users/{id}/comments). Неіснуючий користувач – 404. */
  public List<Comment> getCommentsByUser(long userId) {
    users.findById(userId);
    return repo.findByUser(userId);
  }

  // ---------------------------------------------------------------- допоміжне

  private boolean isFresh(Instant createdAt) {
    return Duration.between(createdAt, clock.instant()).compareTo(DELETE_WINDOW) <= 0;
  }

  private void requireFresh(Instant createdAt) {
    if (!isFresh(createdAt)) {
      throw new CommentTooOldException(CommentTooOldException.MESSAGE);
    }
  }

  private void requireAuthorOrAdmin(Comment comment) {
    String name = currentUser.username()
        .orElseThrow(() -> new ForbiddenException("Щоб видалити коментар, потрібно увійти"));
    User actor = users.findByUsername(name);
    boolean author = comment.getUserId() != null && comment.getUserId() == actor.getId();
    if (!author && !actor.isAdmin()) {
      throw new ForbiddenException("Видалити коментар може лише його автор або адміністратор");
    }
  }
}
