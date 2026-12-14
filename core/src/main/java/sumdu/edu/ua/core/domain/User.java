package sumdu.edu.ua.core.domain;

/**
 * Користувач, який пише відгуки.
 * Пароль сюди не потрапляє: він потрібен лише для входу (лаб. 9) і лежить тільки в UserEntity.
 */
public class User {
  public static final String ROLE_USER = "USER";
  public static final String ROLE_ADMIN = "ADMIN";

  private final long id;
  private final String username;
  private final String role;

  public User(long id, String username, String role) {
    this.id = id;
    this.username = username;
    this.role = role;
  }

  public long getId() { return id; }
  public String getUsername() { return username; }
  public String getRole() { return role; }
}
