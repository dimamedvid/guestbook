package sumdu.edu.ua.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.BookNotFoundException;
import sumdu.edu.ua.core.exception.CommentTooOldException;
import sumdu.edu.ua.core.exception.ForbiddenException;
import sumdu.edu.ua.core.exception.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exception.InvalidCommentException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.CurrentUserPort;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;

/**
 * Юніт-тести CommentService (JUnit 5 + Mockito).
 * Усі залежності – моки, тому перевіряється лише логіка сервісу, без БД і без Spring.
 */
class CommentServiceTest {
  private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");
  private static final User ANNA = new User(1, "anna", "anna@test.local", User.ROLE_USER, true);
  private static final User BORIS = new User(2, "boris", "boris@test.local", User.ROLE_USER, true);
  private static final User ADMIN = new User(3, "admin", "admin@test.local", User.ROLE_ADMIN, true);

  private CommentRepositoryPort repo;
  private CatalogRepositoryPort books;
  private UserService users;
  private CurrentUserPort currentUser;
  private CommentService service;

  @BeforeEach
  void setUp() {
    repo = mock(CommentRepositoryPort.class);
    books = mock(CatalogRepositoryPort.class);
    users = mock(UserService.class);
    currentUser = mock(CurrentUserPort.class);
    service = new CommentService(repo, books, users, currentUser, Clock.fixed(NOW, ZoneOffset.UTC));

    when(books.findById(anyLong())).thenReturn(Optional.empty());
    when(books.findById(10)).thenReturn(Optional.of(new Book(10, "Кобзар", "Тарас Шевченко", 1840)));
    when(users.findByUsername("anna")).thenReturn(ANNA);
    when(users.findByUsername("boris")).thenReturn(BORIS);
    when(users.findByUsername("admin")).thenReturn(ADMIN);
  }

  /** Відгук anna до книги 10, створений age тому. */
  private Instant storedComment(long commentId, Duration age) {
    Instant created = NOW.minus(age);
    when(repo.findById(10, commentId))
        .thenReturn(Optional.of(new Comment(commentId, 10, "Кобзар", 1L, "anna", "текст", created)));
    return created;
  }

  private void loggedIn(String username) {
    when(currentUser.username()).thenReturn(Optional.ofNullable(username));
  }

  // ------------------------------------------------------------ вимоги методички (5.1)

  @Nested
  class DeleteValidation {

    @ParameterizedTest(name = "bookId={0}, commentId={1}")
    @CsvSource({"-1, 0", "0, 5", "5, 0", "-3, -7"})
    void invalidIdsThrowInvalidCommentDeleteException(long bookId, long commentId) {
      var e = assertThrows(InvalidCommentDeleteException.class,
          () -> service.delete(bookId, commentId, NOW));
      assertEquals("Некоректний ідентифікатор книги або коментаря", e.getMessage());
      verifyNoInteractions(repo);
    }

    @Test
    void missingCreatedAtThrowsInvalidCommentDeleteException() {
      assertThrows(InvalidCommentDeleteException.class, () -> service.delete(1, 1, null));
      verifyNoInteractions(repo);
    }

    @Test
    void commentOlderThan24HoursThrowsCommentTooOldException() {
      Instant twoDaysAgo = NOW.minus(Duration.ofHours(48));
      var e = assertThrows(CommentTooOldException.class, () -> service.delete(10, 20, twoDaysAgo));
      assertEquals("Коментар створено більше ніж 24 години тому і не може бути видалений", e.getMessage());
      verifyNoInteractions(repo);
    }

    @Test
    void validDataCallsRepositoryDelete() {
      Instant oneHourAgo = storedComment(20, Duration.ofHours(1));
      loggedIn("anna");

      service.delete(10, 20, oneHourAgo);

      verify(repo).delete(10, 20);
    }
  }

  // ------------------------------------------------------------ додаткові сценарії

  @Nested
  class DeleteRules {

    @Test
    void exactly24HoursIsStillAllowed() {
      Instant created = storedComment(20, Duration.ofHours(24));
      loggedIn("anna");
      service.delete(10, 20, created);
      verify(repo).delete(10, 20);
    }

    @Test
    void fakeFreshDateDoesNotHelpWhenDatabaseSaysOld() {
      storedComment(20, Duration.ofDays(3));
      loggedIn("anna");
      // клієнт підставив свіжу дату, але в БД відгуку вже 3 дні
      assertThrows(CommentTooOldException.class, () -> service.delete(10, 20, NOW.minusSeconds(60)));
      verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void missingBookThrowsBookNotFoundException() {
      var e = assertThrows(BookNotFoundException.class, () -> service.delete(99, 20, NOW));
      assertEquals("Книгу з id=99 не знайдено", e.getMessage());
      verifyNoInteractions(repo);
    }

    @Test
    void missingCommentThrowsNotFound() {
      when(repo.findById(10, 77)).thenReturn(Optional.empty());
      assertThrows(NotFoundException.class, () -> service.delete(10, 77, NOW));
      verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void otherUserCannotDelete() {
      Instant created = storedComment(20, Duration.ofHours(1));
      loggedIn("boris");
      assertThrows(ForbiddenException.class, () -> service.delete(10, 20, created));
      verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void adminDeletesSomeoneElsesFreshComment() {
      Instant created = storedComment(20, Duration.ofHours(2));
      loggedIn("admin");
      service.delete(10, 20, created);
      verify(repo).delete(10, 20);
    }

    @Test
    void adminAlsoFollowsThe24HourRule() {
      Instant created = storedComment(20, Duration.ofDays(2));
      loggedIn("admin");
      assertThrows(CommentTooOldException.class, () -> service.delete(10, 20, created));
      verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void anonymousCannotDelete() {
      Instant created = storedComment(20, Duration.ofHours(1));
      loggedIn(null);
      assertThrows(ForbiddenException.class, () -> service.delete(10, 20, created));
      verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void canDeleteMatchesRules() {
      var fresh = new Comment(1, 10, "Кобзар", 1L, "anna", "t", NOW.minus(Duration.ofHours(1)));
      var old = new Comment(2, 10, "Кобзар", 1L, "anna", "t", NOW.minus(Duration.ofDays(2)));
      assertTrue(service.canDelete(fresh, ANNA));
      assertTrue(service.canDelete(fresh, ADMIN));
      assertFalse(service.canDelete(fresh, BORIS));
      assertFalse(service.canDelete(old, ANNA));
      assertFalse(service.canDelete(old, ADMIN));
      assertFalse(service.canDelete(fresh, null));
    }
  }

  // ------------------------------------------------------------ +20%: перевірка тексту відгуку

  @Nested
  class AddValidation {

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "a", "   b  "})
    void tooShortTextIsRejected(String text) {
      assertThrows(InvalidCommentException.class, () -> service.add(10, "anna", text));
      verify(repo, never()).add(anyLong(), anyLong(), anyString());
    }

    @Test
    void tooLongTextIsRejected() {
      assertThrows(InvalidCommentException.class, () -> service.add(10, "anna", "x".repeat(1001)));
      verifyNoInteractions(repo);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Найкраще КАЗИНО тут", "visit casino now", "Кредит онлайн без довідок"})
    void bannedWordsAreRejected(String text) {
      var e = assertThrows(InvalidCommentException.class, () -> service.add(10, "anna", text));
      assertTrue(e.getMessage().startsWith("Відгук містить заборонене слово"));
      verifyNoInteractions(repo);
    }

    @Test
    void validTextIsTrimmedAndSaved() {
      service.add(10, "anna", "  Чудова книга  ");
      verify(repo).add(10, 1, "Чудова книга");
    }

    @Test
    void missingBookIsNotFound() {
      assertThrows(BookNotFoundException.class, () -> service.add(99, "anna", "Чудова книга"));
      verifyNoInteractions(repo);
    }
  }
}
