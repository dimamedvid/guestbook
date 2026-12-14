package sumdu.edu.ua.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.service.BookService;

/** Бізнес-правила BookService без БД: каталог підмінено простою реалізацією в пам'яті. */
class BookServiceTest {
  private final Map<Long, Book> books = new HashMap<>();
  private BookService service;

  @BeforeEach
  void setUp() {
    books.clear();
    books.put(1L, new Book(1, "Кобзар", "Тарас Шевченко", 1840));
    service = new BookService(new InMemoryCatalog());
  }

  @Test
  void getRejectsNonPositiveIdAndMissingBook() {
    assertThrows(ValidationException.class, () -> service.get(0));
    assertThrows(ValidationException.class, () -> service.get(-1));
    assertThrows(NotFoundException.class, () -> service.get(99));
    assertEquals("Кобзар", service.get(1).getTitle());
  }

  @Test
  void updateChangesBookAndTrimsFields() {
    Book updated = service.update(1, "  Кобзар (1840)  ", "Тарас Шевченко", 1840);
    assertEquals("Кобзар (1840)", updated.getTitle());
    assertEquals("Кобзар (1840)", books.get(1L).getTitle());
  }

  @Test
  void updateValidatesInput() {
    assertThrows(ValidationException.class, () -> service.update(0, "t", "a", 2000));
    assertThrows(ValidationException.class, () -> service.update(1, " ", "a", 2000));
    assertThrows(ValidationException.class, () -> service.update(1, "t", "a", 0));
    assertThrows(NotFoundException.class, () -> service.update(99, "t", "a", 2000));
  }

  @Test
  void deleteRemovesBookAndMissingBookIsNotFound() {
    service.delete(1);
    assertEquals(0, books.size());
    assertThrows(NotFoundException.class, () -> service.delete(1));
    assertThrows(ValidationException.class, () -> service.delete(0));
  }

  private final class InMemoryCatalog implements CatalogRepositoryPort {
    @Override
    public Page<Book> search(String query, PageRequest request) {
      return new Page<>(List.copyOf(books.values()), request, books.size());
    }

    @Override
    public Optional<Book> findById(long id) {
      return Optional.ofNullable(books.get(id));
    }

    @Override
    public Book add(String title, String author, int pubYear) {
      long id = books.size() + 1L;
      Book b = new Book(id, title, author, pubYear);
      books.put(id, b);
      return b;
    }

    @Override
    public Optional<Book> update(long id, String title, String author, int pubYear) {
      if (!books.containsKey(id)) {
        return Optional.empty();
      }
      Book b = new Book(id, title, author, pubYear);
      books.put(id, b);
      return Optional.of(b);
    }

    @Override
    public boolean delete(long id) {
      return books.remove(id) != null;
    }
  }
}
