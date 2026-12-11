package sumdu.edu.ua.core.port;

import java.time.Instant;
import java.util.Optional;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;

/** Контракт доступу до відгуків. Реалізація – у модулі persistence. */
public interface CommentRepositoryPort {
  Comment add(long bookId, String author, String text);

  Page<Comment> list(long bookId, String author, Instant since, PageRequest request);

  Optional<Comment> findById(long bookId, long commentId);

  void delete(long bookId, long commentId);
}
