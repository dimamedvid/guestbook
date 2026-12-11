package sumdu.edu.ua.core.service;

import java.time.Year;
import java.util.Set;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;

/** Бізнес-логіка каталогу: перевірка параметрів пошуку, пагінації та нових книг. */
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
    return repo.findById(id)
        .orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
  }

  public Book add(String title, String author, int pubYear) {
    String t = requireText(title, "title", 255);
    String a = requireText(author, "author", 255);
    int maxYear = Year.now().getValue() + 1;
    if (pubYear < 1 || pubYear > maxYear) {
      throw new ValidationException("pubYear must be between 1 and " + maxYear);
    }
    return repo.add(t, a, pubYear);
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
