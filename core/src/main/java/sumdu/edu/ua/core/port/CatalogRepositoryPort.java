package sumdu.edu.ua.core.port;

import java.util.Optional;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;

/** Контракт доступу до каталогу книг. Реалізація – у модулі persistence (JPA). */
public interface CatalogRepositoryPort {
  Page<Book> search(String query, PageRequest request);

  Optional<Book> findById(long id);

  Book add(String title, String author, int pubYear);

  /** Оновлює книгу; порожній результат, якщо книги з таким id немає. */
  Optional<Book> update(long id, String title, String author, int pubYear);

  /** Видаляє книгу разом з її відгуками; false, якщо книги немає. */
  boolean delete(long id);
}
