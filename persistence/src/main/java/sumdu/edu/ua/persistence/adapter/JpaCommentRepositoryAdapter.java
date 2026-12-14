package sumdu.edu.ua.persistence.adapter;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.persistence.entity.CommentEntity;
import sumdu.edu.ua.persistence.repository.BookRepository;
import sumdu.edu.ua.persistence.repository.CommentRepository;
import sumdu.edu.ua.persistence.repository.UserRepository;

/** Реалізація порту відгуків через Spring Data JPA. */
@Component
@Transactional(readOnly = true)
public class JpaCommentRepositoryAdapter implements CommentRepositoryPort {
  private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

  private final CommentRepository comments;
  private final BookRepository books;
  private final UserRepository users;

  public JpaCommentRepositoryAdapter(CommentRepository comments, BookRepository books, UserRepository users) {
    this.comments = comments;
    this.books = books;
    this.users = users;
  }

  /** Привʼязуємо відгук до книги і користувача через методи двостороннього звʼязку. */
  @Override
  @Transactional
  public Comment add(long bookId, long userId, String text) {
    var book = books.findById(bookId)
        .orElseThrow(() -> new NotFoundException("Book " + bookId + " not found"));
    var user = users.findById(userId)
        .orElseThrow(() -> new NotFoundException("User " + userId + " not found"));
    var comment = new CommentEntity(text);
    book.addComment(comment);
    user.addComment(comment);
    return EntityMapper.toComment(comments.save(comment));
  }

  @Override
  public Page<Comment> listByBook(long bookId, PageRequest request) {
    var page = comments.findByBookId(bookId,
        org.springframework.data.domain.PageRequest.of(request.getPage(), request.getSize(), NEWEST_FIRST));
    return new Page<>(page.map(EntityMapper::toComment).getContent(), request, page.getTotalElements());
  }

  @Override
  public List<Comment> findByUser(long userId) {
    return comments.findByUserId(userId).stream()
        .sorted(Comparator.comparing(CommentEntity::getCreatedAt).reversed())
        .map(EntityMapper::toComment)
        .toList();
  }

  @Override
  public Optional<Comment> findById(long bookId, long commentId) {
    return comments.findByIdAndBookId(commentId, bookId).map(EntityMapper::toComment);
  }

  @Override
  @Transactional
  public void delete(long bookId, long commentId) {
    comments.findByIdAndBookId(commentId, bookId).ifPresent(comments::delete);
  }
}
