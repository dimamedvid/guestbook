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
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.service.UserService;
import sumdu.edu.ua.core.service.CommentService;

/** Перевірка бізнес-правил CommentService без БД: порти підмінені простими реалізаціями в пам'яті. */
class CommentServiceTest {
  private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");

  private final List<Comment> stored = new ArrayList<>();
  private final List<User> users = new ArrayList<>();
  private CommentService service;

  @BeforeEach
  void setUp() {
    stored.clear();
    users.clear();
    users.add(new User(1, "Anna", User.ROLE_USER));
    service = new CommentService(new InMemoryComments(), new OneBookCatalog(),
        new UserService(new InMemoryUsers()), Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void deletesCommentYoungerThan24Hours() {
    stored.add(new Comment(1, 1, "Кобзар", 1L, "Anna", "ok", NOW.minus(Duration.ofHours(23))));
    service.delete(1, 1);
    assertTrue(stored.isEmpty());
  }

  @Test
  void refusesToDeleteCommentOlderThan24Hours() {
    stored.add(new Comment(1, 1, "Кобзар", 1L, "Anna", "old", NOW.minus(Duration.ofHours(25))));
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

  @Test
  void addUsesExistingUserOrCreatesNewOne() {
    Comment c1 = service.add(1, "Anna", "перший");
    Comment c2 = service.add(1, "  Борис ", "другий");
    assertEquals(1L, c1.getUserId());
    assertEquals(2, users.size());
    assertEquals("Борис", users.get(1).getUsername());
    assertEquals(users.get(1).getId(), c2.getUserId());
  }

  @Test
  void commentsByUserRequireExistingUser() {
    service.add(1, "Anna", "текст");
    assertEquals(1, service.getCommentsByUser(1).size());
    assertThrows(NotFoundException.class, () -> service.getCommentsByUser(77));
  }

  private final class InMemoryComments implements CommentRepositoryPort {
    @Override
    public Comment add(long bookId, long userId, String text) {
      String name = users.stream().filter(u -> u.getId() == userId).findFirst().orElseThrow().getUsername();
      var c = new Comment(stored.size() + 1, bookId, "Кобзар", userId, name, text, NOW);
      stored.add(c);
      return c;
    }

    @Override
    public Page<Comment> listByBook(long bookId, PageRequest request) {
      return new Page<>(stored, request, stored.size());
    }

    @Override
    public List<Comment> findByUser(long userId) {
      return stored.stream().filter(c -> c.getUserId() == userId).toList();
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

  private final class InMemoryUsers implements UserRepositoryPort {
    @Override
    public Optional<User> findById(long id) {
      return users.stream().filter(u -> u.getId() == id).findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
      return users.stream().filter(u -> u.getUsername().equals(username)).findFirst();
    }

    @Override
    public User create(String username, String role) {
      var u = new User(users.size() + 1, username, role);
      users.add(u);
      return u;
    }

    @Override
    public List<UserStats> findAllWithCommentCount() {
      return users.stream().map(u -> new UserStats(u, 0)).toList();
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

    @Override
    public boolean delete(long id) {
      throw new UnsupportedOperationException();
    }
  }
}
