package sumdu.edu.ua.persistence.adapter;

import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.persistence.entity.BookEntity;
import sumdu.edu.ua.persistence.repository.BookRepository;

/**
 * Реалізація порту каталогу через Spring Data JPA.
 * Раніше тут був JdbcBookRepository з ручним SQL; тепер запити будує Hibernate.
 */
@Component
@Transactional(readOnly = true)
public class JpaCatalogRepositoryAdapter implements CatalogRepositoryPort {

  /** Білий список: поле сортування з API → властивість сутності. */
  private static final Map<String, String> SORT_PROPERTIES = Map.of(
      "id", "id",
      "title", "title",
      "author", "author",
      "pubYear", "year");

  private final BookRepository repo;

  public JpaCatalogRepositoryAdapter(BookRepository repo) {
    this.repo = repo;
  }

  @Override
  public Page<Book> search(String q, PageRequest request) {
    var pageable = org.springframework.data.domain.PageRequest.of(
        request.getPage(), request.getSize(), toSort(request));
    var page = (q == null || q.isBlank())
        ? repo.findAll(pageable)
        : repo.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(q, q, pageable);
    return new Page<>(page.map(EntityMapper::toBook).getContent(), request, page.getTotalElements());
  }

  @Override
  public Optional<Book> findById(long id) {
    return repo.findById(id).map(EntityMapper::toBook);
  }

  @Override
  @Transactional
  public Book add(String title, String author, int pubYear) {
    return EntityMapper.toBook(repo.save(new BookEntity(title, author, pubYear)));
  }

  /** Змінюємо поля керованої сутності; UPDATE Hibernate виконає сам під час commit (dirty checking). */
  @Override
  @Transactional
  public Optional<Book> update(long id, String title, String author, int pubYear) {
    return repo.findById(id).map(book -> {
      book.setTitle(title);
      book.setAuthor(author);
      book.setYear(pubYear);
      return EntityMapper.toBook(book);
    });
  }

  @Override
  @Transactional
  public boolean delete(long id) {
    return repo.findById(id).map(book -> {
      repo.delete(book); // CascadeType.ALL видаляє і відгуки книги
      return true;
    }).orElse(false);
  }

  /** Без сортування – нові книги спочатку; друге поле id робить порядок стабільним. */
  private static Sort toSort(PageRequest request) {
    String field = request.getSortField();
    if (field == null) {
      return Sort.by(Sort.Direction.DESC, "id");
    }
    String property = SORT_PROPERTIES.getOrDefault(field, "id");
    Sort.Direction dir = request.isDescending() ? Sort.Direction.DESC : Sort.Direction.ASC;
    Sort.Order order = new Sort.Order(dir, property);
    if (property.equals("title") || property.equals("author")) {
      order = order.ignoreCase();
    }
    return Sort.by(order, new Sort.Order(dir, "id"));
  }
}
