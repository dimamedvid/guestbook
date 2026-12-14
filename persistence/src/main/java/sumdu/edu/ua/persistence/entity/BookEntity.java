package sumdu.edu.ua.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/**
 * Книга – рядок таблиці books.
 * Одна книга має багато відгуків (@OneToMany). Відгуки належать книзі повністю,
 * тому CascadeType.ALL + orphanRemoval: видалили книгу – видалились і її відгуки.
 */
@Entity
@Table(name = "books")
public class BookEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String author;

  /** year – зарезервоване слово в SQL, тому колонка називається pub_year. */
  @Column(name = "pub_year", nullable = false)
  private Integer year;

  /** LAZY: відгуки не завантажуються разом з книгою, поки їх не попросили. */
  @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
  @OrderBy("createdAt DESC")
  private List<CommentEntity> comments = new ArrayList<>();

  protected BookEntity() {
    // потрібен Hibernate
  }

  public BookEntity(String title, String author, Integer year) {
    this.title = title;
    this.author = author;
    this.year = year;
  }

  /** Двосторонній звʼязок: оновлюємо обидві сторони одразу. */
  public void addComment(CommentEntity comment) {
    comments.add(comment);
    comment.setBook(this);
  }

  public void removeComment(CommentEntity comment) {
    comments.remove(comment);
    comment.setBook(null);
  }

  public Long getId() { return id; }
  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }
  public String getAuthor() { return author; }
  public void setAuthor(String author) { this.author = author; }
  public Integer getYear() { return year; }
  public void setYear(Integer year) { this.year = year; }
  public List<CommentEntity> getComments() { return comments; }
}
