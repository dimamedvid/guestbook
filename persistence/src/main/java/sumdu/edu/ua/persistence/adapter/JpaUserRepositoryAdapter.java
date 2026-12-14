package sumdu.edu.ua.persistence.adapter;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.persistence.entity.UserEntity;
import sumdu.edu.ua.persistence.repository.UserRepository;

/** Реалізація порту користувачів через Spring Data JPA. */
@Component
@Transactional(readOnly = true)
public class JpaUserRepositoryAdapter implements UserRepositoryPort {

  private final UserRepository repo;

  public JpaUserRepositoryAdapter(UserRepository repo) {
    this.repo = repo;
  }

  @Override
  public Optional<User> findById(long id) {
    return repo.findById(id).map(EntityMapper::toUser);
  }

  @Override
  public Optional<User> findByUsername(String username) {
    return repo.findByUsername(username).map(EntityMapper::toUser);
  }

  @Override
  public Optional<User> findByEmail(String email) {
    return repo.findByEmail(email).map(EntityMapper::toUser);
  }

  @Override
  public Optional<Credentials> findCredentials(String username) {
    return repo.findByUsername(username)
        .map(u -> new Credentials(u.getUsername(), u.getPassword(), u.getRole(), u.isVerified()));
  }

  @Override
  @Transactional
  public User create(String username, String email, String passwordHash, String role, String verificationCode) {
    return EntityMapper.toUser(repo.save(new UserEntity(username, email, passwordHash, role, verificationCode)));
  }

  /** Змінюємо керовану сутність; UPDATE Hibernate виконає під час commit. */
  @Override
  @Transactional
  public Optional<User> confirm(String verificationCode) {
    return repo.findByVerificationToken(verificationCode).map(u -> {
      u.markVerified();
      return EntityMapper.toUser(u);
    });
  }

  @Override
  public List<UserStats> findAllWithCommentCount() {
    return repo.findAllWithCommentCount().stream()
        .map(r -> new UserStats(EntityMapper.toUser(r.getUser()), r.getComments()))
        .toList();
  }
}
