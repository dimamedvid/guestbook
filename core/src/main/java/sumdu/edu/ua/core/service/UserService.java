package sumdu.edu.ua.core.service;

import jakarta.transaction.Transactional;
import java.util.List;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort.UserStats;

/** Бізнес-логіка користувачів. */
@Transactional
public class UserService {
  public static final int MAX_USERNAME = 64;

  private final UserRepositoryPort users;

  public UserService(UserRepositoryPort users) {
    this.users = users;
  }

  public User findById(long id) {
    BookService.requireId(id, "userId");
    return users.findById(id)
        .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
  }

  public List<UserStats> findAll() {
    return users.findAllWithCommentCount();
  }

  /**
   * Повертає користувача з таким імʼям або створює нового з роллю USER.
   * Так форма відгуку працює, як і раніше: людина просто пише своє імʼя.
   */
  public User getOrCreate(String username) {
    String name = BookService.requireText(username, "author", MAX_USERNAME);
    return users.findByUsername(name)
        .orElseGet(() -> users.create(name, User.ROLE_USER));
  }
}
