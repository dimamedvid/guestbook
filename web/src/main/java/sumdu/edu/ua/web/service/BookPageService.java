package sumdu.edu.ua.web.service;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import sumdu.edu.ua.config.CatalogProperties;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;

/**
 * Сервіс веб-рівня (@Service): збирає дані для сторінки книги з двох доменних сервісів.
 * Усі залежності – через конструктор.
 */
@Service
public class BookPageService {

  /** Дані сторінки книги. */
  public record BookPage(Book book, List<Comment> comments) {}

  private final BookService books;
  private final CommentService comments;
  private final CatalogProperties catalog;

  public BookPageService(BookService books, CommentService comments, CatalogProperties catalog) {
    this.books = books;
    this.comments = comments;
    this.catalog = catalog;
  }

  /** Сторінку книги бачать лише ті, хто увійшов (другий рубіж після правил SecurityConfig). */
  @PreAuthorize("isAuthenticated()")
  public BookPage load(long bookId) {
    Book book = books.get(bookId); // 404, якщо книги немає
    List<Comment> list = comments.list(bookId, 0, catalog.commentsPageSize()).getItems();
    return new BookPage(book, list);
  }
}
