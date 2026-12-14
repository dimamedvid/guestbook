package sumdu.edu.ua.core.port;

import java.util.List;
import java.util.Optional;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;

/** Контракт доступу до відгуків. Реалізація – у модулі persistence (JPA). */
public interface CommentRepositoryPort {
  Comment add(long bookId, long userId, String text);

  /** Відгуки до книги, нові спочатку. */
  Page<Comment> listByBook(long bookId, PageRequest request);

  /** Усі відгуки користувача, нові спочатку. */
  List<Comment> findByUser(long userId);

  Optional<Comment> findById(long bookId, long commentId);

  void delete(long bookId, long commentId);
}
