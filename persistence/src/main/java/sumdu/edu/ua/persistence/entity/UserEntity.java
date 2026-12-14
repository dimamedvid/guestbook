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

  /** Хеш пароля для Spring Security (лаб. 9). Користувачі, створені через форму відгуку, пароля ще не мають. */
  @Column
  private String password;

  @Column(nullable = false, length = 20)
  private String role;

  @OneToMany(mappedBy = "user", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
  private List<CommentEntity> comments = new ArrayList<>();

  protected UserEntity() {
    // потрібен Hibernate
  }

  public UserEntity(String username, String password, String role) {
    this.username = username;
    this.password = password;
    this.role = role;
  }

  public void addComment(CommentEntity comment) {
    comments.add(comment);
    comment.setUser(this);
  }

  public Long getId() { return id; }
  public String getUsername() { return username; }
  public String getPassword() { return password; }
  public void setPassword(String password) { this.password = password; }
  public String getRole() { return role; }
  public void setRole(String role) { this.role = role; }
  public List<CommentEntity> getComments() { return comments; }
}
