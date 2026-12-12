package sumdu.edu.ua.web.controller;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.web.dto.BookRequest;

/**
 * Маршрути каталогу:
 *   GET  /api/books?q=&page=&size=&sort=   сторінка книг
 *   GET  /api/books/{id}                    одна книга
 *   POST /api/books                         додати книгу (201)
 */
public class BooksController {
  private static final Logger log = LoggerFactory.getLogger(BooksController.class);
  private final BookService books;

  public BooksController(BookService books) {
    this.books = books;
  }

  public void registerRoutes(Javalin app) {
    app.get("/api/books", this::getBooks);
    app.get("/api/books/{id}", this::getBook);
    app.post("/api/books", this::addBook);
  }

  /** Query-параметри: ctx.queryParam() повертає null, якщо параметр не передано. */
  private void getBooks(Context ctx) {
    String q = ctx.queryParam("q");
    int page = Params.intParam(ctx.queryParam("page"), "page", 0);
    int size = Params.intParam(ctx.queryParam("size"), "size", 10);
    String sort = ctx.queryParam("sort");
    ctx.json(books.search(q, page, size, sort));
  }

  /** Path-параметр {id}: ctx.pathParam("id"). Неіснуюча книга – NotFoundException → 404. */
  private void getBook(Context ctx) {
    long id = Params.longParam(ctx.pathParam("id"), "id");
    ctx.json(books.get(id));
  }

  /** Тіло запиту: ctx.bodyAsClass() перетворює JSON на record. */
  private void addBook(Context ctx) {
    BookRequest req = ctx.bodyAsClass(BookRequest.class);
    if (req.pubYear() == null) {
      throw new ValidationException("pubYear is required");
    }
    Book saved = books.add(req.title(), req.author(), req.pubYear());
    log.info("Book created: id={}, title='{}'", saved.getId(), saved.getTitle());
    ctx.status(201).json(saved);
  }
}
