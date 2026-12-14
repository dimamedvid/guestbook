package sumdu.edu.ua.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.ForbiddenException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;

/** Бізнес-правила CommentService без БД: порти підмінені реалізаціями в памʼяті (InMemory). */
class CommentServiceTest {
  private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");

  private InMemory db;
  private CommentService service;

  @BeforeEach
  void setUp() {
    db = new InMemory(NOW);
    db.users.add(new User(1, "anna", "anna@test.local", User.ROLE_USER, true));
    db.users.add(new User(2, "boris", "boris@test.local", User.ROLE_USER, true));
    db.users.add(new User(3, "admin", "admin@test.local", User.ROLE_ADMIN, true));
    service = new CommentService(db.comments(), db.catalog(), new UserService(db.userRepo(), raw -> "hash:" + raw),
        Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private void stored(long id, long userId, String name, Duration age) {
    db.stored.add(new Comment(id, 1, "Кобзар", userId, name, "text", NOW.minus(age)));
  }

  @Test
  void authorDeletesOwnFreshComment() {
    stored(1, 1, "anna", Duration.ofHours(23));
    service.delete(1, 1, "anna");
    assertTrue(db.stored.isEmpty());
  }

  @Test
  void authorCannotDeleteOldComment() {
    stored(1, 1, "anna", Duration.ofHours(25));
    assertThrows(ConflictException.class, () -> service.delete(1, 1, "anna"));
    assertEquals(1, db.stored.size());
  }

  @Test
  void otherUserCannotDeleteComment() {
    stored(1, 1, "anna", Duration.ofHours(1));
    assertThrows(ForbiddenException.class, () -> service.delete(1, 1, "boris"));
    assertEquals(1, db.stored.size());
  }

  @Test
  void adminDeletesAnyCommentEvenOld() {
    stored(1, 1, "anna", Duration.ofDays(30));
    service.delete(1, 1, "admin");
    assertTrue(db.stored.isEmpty());
  }

  @Test
  void canDeleteMatchesRules() {
    var fresh = new Comment(1, 1, "Кобзар", 1L, "anna", "t", NOW.minus(Duration.ofHours(1)));
    var old = new Comment(2, 1, "Кобзар", 1L, "anna", "t", NOW.minus(Duration.ofDays(2)));
    User anna = db.users.get(0);
    User boris = db.users.get(1);
    User admin = db.users.get(2);
    assertTrue(service.canDelete(fresh, anna));
    assertFalse(service.canDelete(old, anna));
    assertFalse(service.canDelete(fresh, boris));
    assertTrue(service.canDelete(old, admin));
  }

  @Test
  void deletingMissingCommentIsNotFound() {
    assertThrows(NotFoundException.class, () -> service.delete(1, 42, "anna"));
  }

  @Test
  void addUsesLoggedInUser() {
    Comment c = service.add(1, "boris", "текст");
    assertEquals(2L, c.getUserId());
    assertEquals("boris", c.getAuthor());
    assertThrows(NotFoundException.class, () -> service.add(1, "nobody", "текст"));
  }

  @Test
  void addValidatesFields() {
    assertThrows(ValidationException.class, () -> service.add(1, "anna", " "));
    assertThrows(ValidationException.class, () -> service.add(1, "anna", "t".repeat(1001)));
    assertThrows(NotFoundException.class, () -> service.add(999, "anna", "text"));
    assertThrows(ValidationException.class, () -> service.add(-1, "anna", "text"));
  }

  @Test
  void commentsByUserRequireExistingUser() {
    service.add(1, "anna", "текст");
    assertEquals(1, service.getCommentsByUser(1).size());
    assertThrows(NotFoundException.class, () -> service.getCommentsByUser(77));
  }

  @Test
  void rejectsNonPositiveIds() {
    assertThrows(ValidationException.class, () -> service.delete(0, 1, "anna"));
    assertThrows(ValidationException.class, () -> service.list(0, 0, 10));
  }
}
