package sumdu.edu.ua.persistence.adapter;

import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.persistence.entity.BookEntity;
import sumdu.edu.ua.persistence.entity.CommentEntity;
import sumdu.edu.ua.persistence.entity.UserEntity;

/**
 * Перетворення JPA-сутностей у доменні обʼєкти core.
 * Сутності не виходять за межі persistence: web і core працюють лише з Book, Comment, User.
 */
final class EntityMapper {
  private EntityMapper() {}

  static Book toBook(BookEntity e) {
    return new Book(e.getId(), e.getTitle(), e.getAuthor(), e.getYear());
  }

  static User toUser(UserEntity e) {
    return new User(e.getId(), e.getUsername(), e.getEmail(), e.getRole(), e.isVerified());
  }

  static Comment toComment(CommentEntity e) {
    UserEntity user = e.getUser();
    return new Comment(e.getId(), e.getBook().getId(), e.getBook().getTitle(),
        user == null ? null : user.getId(),
        user == null ? null : user.getUsername(),
        e.getText(), e.getCreatedAt());
  }
}
