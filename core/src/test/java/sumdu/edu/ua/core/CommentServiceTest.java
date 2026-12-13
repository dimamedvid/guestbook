package sumdu.edu.ua.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CommentService;

/** Перевірка бізнес-правил CommentService без БД: порти підмінені простими реалізаціями в пам'яті. */
class CommentServiceTest {
  private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");

  private final List<Comment> stored = new ArrayList<>();
  private CommentService service;

  @BeforeEach
  void setUp() {
    stored.clear();
    service = new CommentService(new InMemoryComments(), new OneBookCatalog(), Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void deletesCommentYoungerThan24Hours() {
    stored.add(new Comment(1, 1, "Anna", "ok", NOW.minus(Duration.ofHours(23))));
    service.delete(1, 1);
    assertTrue(stored.isEmpty());
  }

  @Test
  void refusesToDeleteCommentOlderThan24Hours() {
    stored.add(new Comment(1, 1, "Anna", "old", NOW.minus(Duration.ofHours(25))));
    assertThrows(ConflictException.class, () -> service.delete(1, 1));
    assertEquals(1, stored.size());
  }

  @Test
  void deletingMissingCommentIsNotFound() {
    assertThrows(NotFoundException.class, () -> service.delete(1, 42));
  }

  @Test
  void rejectsNonPositiveIds() {
    assertThrows(ValidationException.class, () -> service.delete(0, 1));
    assertThrows(ValidationException.class, () -> service.delete(1, -5));
    assertThrows(ValidationException.class, () -> service.add(-1, "Anna", "text"));
    assertThrows(ValidationException.class, () -> service.list(0, 0, 10));
  }

  @Test
  void addValidatesFields() {
    assertThrows(ValidationException.class, () -> service.add(1, " ", "text"));
    assertThrows(ValidationException.class, () -> service.add(1, "a".repeat(65), "text"));
    assertThrows(ValidationException.class, () -> service.add(1, "Anna", "t".repeat(1001)));
    assertThrows(NotFoundException.class, () -> service.add(999, "Anna", "text"));
  }

  private final class InMemoryComments implements CommentRepositoryPort {
    @Override
    public Comment add(long bookId, String author, String text) {
      var c = new Comment(stored.size() + 1, bookId, author, text, NOW);
      stored.add(c);
      return c;
    }

    @Override
    public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
      return new Page<>(stored, request, stored.size());
    }

    @Override
    public Optional<Comment> findById(long bookId, long commentId) {
      return stored.stream().filter(c -> c.getId() == commentId && c.getBookId() == bookId).findFirst();
    }

    @Override
    public void delete(long bookId, long commentId) {
      stored.removeIf(c -> c.getId() == commentId && c.getBookId() == bookId);
    }
  }

  private static final class OneBookCatalog implements CatalogRepositoryPort {
    private final Book book = new Book(1, "Кобзар", "Тарас Шевченко", 1840);

    @Override
    public Page<Book> search(String query, PageRequest request) {
      return new Page<>(List.of(book), request, 1);
    }

    @Override
    public Optional<Book> findById(long id) {
      return id == 1 ? Optional.of(book) : Optional.empty();
    }

    @Override
    public Book add(String title, String author, int pubYear) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Optional<Book> update(long id, String title, String author, int pubYear) {
      throw new UnsupportedOperationException();
    }
  }
}
