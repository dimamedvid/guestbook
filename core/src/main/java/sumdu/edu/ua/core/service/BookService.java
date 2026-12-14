package sumdu.edu.ua.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import java.time.Year;
import java.util.Set;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;

/**
 * Бізнес-логіка каталогу: перевірка параметрів пошуку, пагінації та нових книг.
 * @Transactional (jakarta.transaction, специфікація без Spring): кожен публічний метод
 * виконується в одній транзакції; Spring відкриває її через проксі, бо бін створено в CoreConfig.
 * @RolesAllowed("ADMIN") (JSR-250, теж специфікація): змінювати каталог може лише адміністратор.
 * Перевірку виконує Spring Security (@EnableMethodSecurity(jsr250Enabled = true)) – це другий рубіж
 * після правил для URL у SecurityConfig.
 */
@Transactional
public class BookService {
  public static final int MAX_PAGE_SIZE = 100;
  public static final Set<String> SORT_FIELDS = Set.of("id", "title", "author", "pubYear");

  private final CatalogRepositoryPort repo;

  public BookService(CatalogRepositoryPort repo) {
    this.repo = repo;
  }

  public Page<Book> search(String query, int page, int size, String sort) {
    if (page < 0) {
      throw new ValidationException("page must be >= 0");
    }
    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw new ValidationException("size must be between 1 and " + MAX_PAGE_SIZE);
    }
    var request = new PageRequest(page, size, sort);
    String field = request.getSortField();
    if (field != null && !SORT_FIELDS.contains(field)) {
      throw new ValidationException("sort must be one of " + SORT_FIELDS + " (prefix '-' for descending)");
    }
    String q = query == null ? null : query.trim();
    if (q != null && q.length() > 255) {
      throw new ValidationException("q must be at most 255 characters");
    }
    return repo.search(q, request);
  }

  public Book get(long id) {
    requireId(id, "id");
    return repo.findById(id)
        .orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
  }

  @RolesAllowed(User.ROLE_ADMIN)
  public Book add(String title, String author, int pubYear) {
    String t = requireText(title, "title", 255);
    String a = requireText(author, "author", 255);
    requireYear(pubYear);
    return repo.add(t, a, pubYear);
  }

  /** Оновлює книгу (U у CRUD). Неіснуюча книга – 404, некоректні поля – 400. */
  @RolesAllowed(User.ROLE_ADMIN)
  public Book update(long id, String title, String author, int pubYear) {
    requireId(id, "id");
    String t = requireText(title, "title", 255);
    String a = requireText(author, "author", 255);
    requireYear(pubYear);
    return repo.update(id, t, a, pubYear)
        .orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
  }

  /** Видаляє книгу (D у CRUD). Відгуки видаляються каскадом (CascadeType.ALL + ON DELETE CASCADE). */
  @RolesAllowed(User.ROLE_ADMIN)
  public void delete(long id) {
    requireId(id, "id");
    if (!repo.delete(id)) {
      throw new NotFoundException("Book " + id + " not found");
    }
  }

  private static void requireYear(int pubYear) {
    int maxYear = Year.now().getValue() + 1;
    if (pubYear < 1 || pubYear > maxYear) {
      throw new ValidationException("pubYear must be between 1 and " + maxYear);
    }
  }

  /** Ідентифікатори в БД починаються з 1, тому 0 і від'ємні значення – помилка клієнта (400), а не 404. */
  static void requireId(long id, String field) {
    if (id < 1) {
      throw new ValidationException(field + " must be a positive number");
    }
  }

  static String requireText(String value, String field, int maxLength) {
    String v = value == null ? "" : value.trim();
    if (v.isEmpty()) {
      throw new ValidationException(field + " is required");
    }
    if (v.length() > maxLength) {
      throw new ValidationException(field + " must be at most " + maxLength + " characters");
    }
    return v;
  }
}
