package sumdu.edu.ua.core.service;

import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.PasswordHasher;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort.Credentials;
import sumdu.edu.ua.core.port.UserRepositoryPort.UserStats;

/**
 * Бізнес-логіка користувачів: пошук, реєстрація, підтвердження акаунта.
 * Нові користувачі отримують роль USER; пароль зберігається лише як хеш.
 */
@Transactional
public class UserService {
  public static final int MIN_PASSWORD = 6;
  private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]{3,32}");
  private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

  /** Результат реєстрації: користувач і код, який треба надіслати йому листом. */
  public record Registration(User user, String verificationCode) {}

  private final UserRepositoryPort users;
  private final PasswordHasher hasher;

  public UserService(UserRepositoryPort users, PasswordHasher hasher) {
    this.users = users;
    this.hasher = hasher;
  }

  public User findById(long id) {
    BookService.requireId(id, "userId");
    return users.findById(id)
        .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
  }

  public User findByUsername(String username) {
    return users.findByUsername(username)
        .orElseThrow(() -> new NotFoundException("User " + username + " not found"));
  }

  /** Для Spring Security (UserDetailsService): хеш пароля, роль і статус акаунта. */
  public Optional<Credentials> findCredentials(String username) {
    return username == null ? Optional.empty() : users.findCredentials(username.trim());
  }

  public List<UserStats> findAll() {
    return users.findAllWithCommentCount();
  }

  /**
   * Реєстрація: перевірка полів, унікальність логіна і email, хешування пароля.
   * Акаунт створюється непідтвердженим, з роллю USER і випадковим кодом підтвердження.
   */
  public Registration register(String username, String email, String rawPassword) {
    String name = username == null ? "" : username.trim();
    if (!USERNAME.matcher(name).matches()) {
      throw new ValidationException("username must be 3-32 characters: letters, digits, '.', '_' or '-'");
    }
    String mail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    if (mail.length() > 128 || !EMAIL.matcher(mail).matches()) {
      throw new ValidationException("email is not valid");
    }
    if (rawPassword == null || rawPassword.length() < MIN_PASSWORD) {
      throw new ValidationException("password must be at least " + MIN_PASSWORD + " characters");
    }
    if (users.findByUsername(name).isPresent()) {
      throw new ConflictException("username is already taken");
    }
    if (users.findByEmail(mail).isPresent()) {
      throw new ConflictException("email is already registered");
    }
    String code = UUID.randomUUID().toString();
    User user = users.create(name, mail, hasher.hash(rawPassword), User.ROLE_USER, code);
    return new Registration(user, code);
  }

  /** Підтвердження акаунта за кодом з листа; порожньо, якщо код неправильний або вже використаний. */
  public Optional<User> confirm(String code) {
    if (code == null || code.isBlank()) {
      return Optional.empty();
    }
    return users.confirm(code.trim());
  }
}
