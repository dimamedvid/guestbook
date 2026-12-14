package sumdu.edu.ua.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Відгук – рядок таблиці comments.
 * Замість чисел book_id і user_id сутність тримає посилання на обʼєкти (@ManyToOne):
 * багато відгуків належать одній книзі і одному користувачу.
 */
@Entity
@Table(name = "comments")
public class CommentEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "book_id", nullable = false)
  private BookEntity book;

  /** Може бути null, якщо користувача видалили (ON DELETE SET NULL у міграції V1). */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  private UserEntity user;

  @Column(nullable = false, length = 1000)
  private String text;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected CommentEntity() {
    // потрібен Hibernate
  }

  public CommentEntity(String text) {
    this.text = text;
  }

  /** Дату ставимо перед першим INSERT. */
  @PrePersist
  void onCreate() {
    if (createdAt == null) {
      createdAt = Instant.now();
    }
  }

  public Long getId() { return id; }
  public BookEntity getBook() { return book; }
  void setBook(BookEntity book) { this.book = book; }
  public UserEntity getUser() { return user; }
  void setUser(UserEntity user) { this.user = user; }
  public String getText() { return text; }
  public Instant getCreatedAt() { return createdAt; }
}
