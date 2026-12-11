package sumdu.edu.ua.config;

import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.persistence.jdbc.DbInit;
import sumdu.edu.ua.persistence.jdbc.JdbcBookRepository;
import sumdu.edu.ua.persistence.jdbc.JdbcCommentRepository;

/**
 * Composition root: єдине місце, яке знає про конкретні реалізації портів (JDBC).
 * Сервлети з пакету web отримують звідси лише сервіси з core,
 * тому самі від persistence не залежать.
 */
public final class Beans {
  private static BookService bookService;
  private static CommentService commentService;

  private Beans() {}

  public static synchronized void init() {
    DbInit.init();
    CatalogRepositoryPort bookRepo = new JdbcBookRepository();
    CommentRepositoryPort commentRepo = new JdbcCommentRepository();
    bookService = new BookService(bookRepo);
    commentService = new CommentService(commentRepo, bookRepo);
  }

  public static BookService bookService() {
    return require(bookService);
  }

  public static CommentService commentService() {
    return require(commentService);
  }

  private static <T> T require(T bean) {
    if (bean == null) {
      throw new IllegalStateException("Beans are not initialized: is AppInit registered in web.xml?");
    }
    return bean;
  }
}
