package sumdu.edu.ua.core.domain;

/**
 * Користувач каталогу.
 * Хеш пароля сюди не потрапляє: його бачить лише вхід у систему (UserRepositoryPort.Credentials).
 */
public class User {
  public static final String ROLE_USER = "USER";
  public static final String ROLE_ADMIN = "ADMIN";

  private final long id;
  private final String username;
  private final String email;
  private final String role;
  private final boolean verified;

  public User(long id, String username, String email, String role, boolean verified) {
    this.id = id;
    this.username = username;
    this.email = email;
    this.role = role;
    this.verified = verified;
  }

  public long getId() { return id; }
  public String getUsername() { return username; }
  public String getEmail() { return email; }
  public String getRole() { return role; }
  /** true, коли акаунт підтверджено через лист (/confirm?code=...). */
  public boolean isVerified() { return verified; }
  public boolean isAdmin() { return ROLE_ADMIN.equals(role); }
}
