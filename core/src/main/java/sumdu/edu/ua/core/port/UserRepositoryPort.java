package sumdu.edu.ua.core.port;

import java.util.List;
import java.util.Optional;
import sumdu.edu.ua.core.domain.User;

/** Контракт доступу до користувачів. Реалізація – у модулі persistence (JPA). */
public interface UserRepositoryPort {
  Optional<User> findById(long id);

  Optional<User> findByUsername(String username);

  Optional<User> findByEmail(String email);

  /** Дані для входу: логін, хеш пароля, роль, чи підтверджено акаунт. */
  Optional<Credentials> findCredentials(String username);

  /** Новий користувач з уже захешованим паролем і кодом підтвердження. */
  User create(String username, String email, String passwordHash, String role, String verificationCode);

  /** Підтверджує акаунт за кодом із листа і стирає код; порожньо, якщо код невідомий. */
  Optional<User> confirm(String verificationCode);

  /** Усі користувачі за алфавітом разом з кількістю їхніх відгуків. */
  List<UserStats> findAllWithCommentCount();

  record UserStats(User user, long comments) {}

  record Credentials(String username, String passwordHash, String role, boolean verified) {}
}
