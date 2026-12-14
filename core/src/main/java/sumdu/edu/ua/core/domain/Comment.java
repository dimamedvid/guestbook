package sumdu.edu.ua.core.domain;

import java.time.Instant;

/**
 * Відгук до книги.
 * Автор тепер не просто рядок, а користувач з таблиці users (userId + його username).
 * bookTitle потрібен сторінці коментарів користувача, щоб показати, до якої книги відгук.
 */
public class Comment {
  private final long id;
  private final long bookId;
  private final String bookTitle;
  private final Long userId;
  private final String author;
  private final String text;
  private final Instant createdAt;

  public Comment(long id, long bookId, String bookTitle, Long userId, String author, String text, Instant createdAt) {
    this.id = id;
    this.bookId = bookId;
    this.bookTitle = bookTitle;
    this.userId = userId;
    this.author = author;
    this.text = text;
    this.createdAt = createdAt;
  }

  public long getId() { return id; }
  public long getBookId() { return bookId; }
  public String getBookTitle() { return bookTitle; }
  /** null, якщо користувача видалили (ON DELETE SET NULL). */
  public Long getUserId() { return userId; }
  public String getAuthor() { return author; }
  public String getText() { return text; }
  public Instant getCreatedAt() { return createdAt; }
}
