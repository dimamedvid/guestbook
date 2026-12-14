package sumdu.edu.ua.persistence.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import sumdu.edu.ua.persistence.entity.CommentEntity;

/**
 * Spring Data репозиторій відгуків.
 * @EntityGraph: звʼязки book і user за замовчуванням LAZY, а тут вони потрібні одразу,
 * тому Hibernate підтягує їх тим самим запитом (join), без N+1 окремих select.
 */
public interface CommentRepository extends JpaRepository<CommentEntity, Long> {

  /** Відгуки користувача: where c.user.id = ? */
  @EntityGraph(attributePaths = {"book", "user"})
  List<CommentEntity> findByUserId(Long userId);

  /** Відгуки до книги сторінками; порядок задає Pageable. */
  @EntityGraph(attributePaths = {"book", "user"})
  Page<CommentEntity> findByBookId(Long bookId, Pageable pageable);

  @EntityGraph(attributePaths = {"book", "user"})
  Optional<CommentEntity> findByIdAndBookId(Long id, Long bookId);
}
