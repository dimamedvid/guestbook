package sumdu.edu.ua.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.UserService;

/** Реєстрація і підтвердження акаунта. */
class UserServiceTest {
  private InMemory db;
  private UserService service;

  @BeforeEach
  void setUp() {
    db = new InMemory(Instant.now());
    service = new UserService(db.userRepo(), raw -> "hash:" + raw);
  }

  @Test
  void registerCreatesUnverifiedUserWithHashedPassword() {
    var reg = service.register(" newbie ", "New@Mail.com", "secret1");
    assertEquals("newbie", reg.user().getUsername());
    assertEquals("new@mail.com", reg.user().getEmail());
    assertEquals(User.ROLE_USER, reg.user().getRole());
    assertFalse(reg.user().isVerified());
    assertEquals("hash:secret1", db.passwords.get("newbie"));
    assertFalse(reg.verificationCode().isBlank());
  }

  @Test
  void confirmVerifiesOnlyOnce() {
    var reg = service.register("newbie", "n@mail.com", "secret1");
    assertTrue(service.confirm(reg.verificationCode()).orElseThrow().isVerified());
    assertTrue(service.confirm(reg.verificationCode()).isEmpty());
    assertTrue(service.confirm("wrong").isEmpty());
    assertTrue(service.findCredentials("newbie").orElseThrow().verified());
  }

  @Test
  void registerValidatesInput() {
    assertThrows(ValidationException.class, () -> service.register("ab", "a@b.cc", "secret1"));
    assertThrows(ValidationException.class, () -> service.register("with space", "a@b.cc", "secret1"));
    assertThrows(ValidationException.class, () -> service.register("good", "not-email", "secret1"));
    assertThrows(ValidationException.class, () -> service.register("good", "a@b.cc", "12345"));
  }

  @Test
  void usernameAndEmailMustBeUnique() {
    service.register("taken", "taken@mail.com", "secret1");
    assertThrows(ConflictException.class, () -> service.register("taken", "other@mail.com", "secret1"));
    assertThrows(ConflictException.class, () -> service.register("other", "TAKEN@mail.com", "secret1"));
  }
}
