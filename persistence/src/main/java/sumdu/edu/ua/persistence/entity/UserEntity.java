package sumdu.edu.ua.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/**
 * Користувач – рядок таблиці users.
 * Один користувач пише багато відгуків (@OneToMany).
 * Дані для Spring Security: хеш пароля, роль, статус підтвердження.
 * Каскад тут лише PERSIST/MERGE: якщо користувача видалять, його відгуки залишаються
 * (у БД зовнішній ключ ON DELETE SET NULL).
 */
@Entity
@Table(name = "users")
public class UserEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String username;

  /** Пошта для підтвердження акаунта; унікальна. */
  @Column(unique = true, length = 128)
  private String email;

  /** BCrypt-хеш пароля у форматі Spring Security ({bcrypt}$2a$10$...). Сам пароль ніде не зберігається. */
  @Column
  private String password;

  /** USER або ADMIN. */
  @Column(nullable = false, length = 20)
  private String role;

  /** false, поки користувач не перейшов за посиланням з листа; такий акаунт не може увійти. */
  @Column(nullable = false)
  private boolean verified;

  /** Код з посилання /confirm?code=...; після підтвердження стирається. */
  @Column(name = "verification_token", length = 64)
  private String verificationToken;

  @OneToMany(mappedBy = "user", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
  private List<CommentEntity> comments = new ArrayList<>();

  protected UserEntity() {
    // потрібен Hibernate
  }

  public UserEntity(String username, String email, String password, String role, String verificationToken) {
    this.username = username;
    this.email = email;
    this.password = password;
    this.role = role;
    this.verified = false;
    this.verificationToken = verificationToken;
  }

  /** Підтвердження акаунта: код одноразовий, тому стираємо його. */
  public void markVerified() {
    this.verified = true;
    this.verificationToken = null;
  }

  public void addComment(CommentEntity comment) {
    comments.add(comment);
    comment.setUser(this);
  }

  public Long getId() { return id; }
  public String getUsername() { return username; }
  public String getEmail() { return email; }
  public String getPassword() { return password; }
  public void setPassword(String password) { this.password = password; }
  public String getRole() { return role; }
  public void setRole(String role) { this.role = role; }
  public boolean isVerified() { return verified; }
  public String getVerificationToken() { return verificationToken; }
  public List<CommentEntity> getComments() { return comments; }
}
