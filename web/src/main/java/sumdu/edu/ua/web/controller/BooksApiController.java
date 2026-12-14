package sumdu.edu.ua.web.controller;

import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.web.dto.BookRequest;

/**
 * Замінює BooksApiServlet: REST API каталогу з повним CRUD для книг.
 *   GET  /api/books?q=&page=&size=&sort=   пошук (200)
 *   GET  /api/books/{id}                    одна книга (200 / 404)
 *   POST /api/books                         створити (201 + Location)
 *   PUT    /api/books/{id}                  оновити (200 / 404)
 *   DELETE /api/books/{id}                  видалити разом з відгуками (204 / 404)
 */
@RestController
@RequestMapping("/api/books")
public class BooksApiController {
  private static final Logger log = LoggerFactory.getLogger(BooksApiController.class);

  private final BookService books;

  public BooksApiController(BookService books) {
    this.books = books;
  }

  @GetMapping
  public ResponseEntity<Page<Book>> getBooks(
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size,
      @RequestParam(required = false) String sort) {
    return ResponseEntity.ok(books.search(q, page, size, sort));
  }

  @GetMapping("/{id}")
  public ResponseEntity<Book> getBook(@PathVariable long id) {
    return ResponseEntity.ok(books.get(id));
  }

  @PostMapping
  public ResponseEntity<Book> addBook(@RequestBody BookRequest req) {
    Book saved = books.add(req.title(), req.author(), requireYear(req));
    log.info("Book created: id={}, title='{}'", saved.getId(), saved.getTitle());
    return ResponseEntity.created(URI.create("/api/books/" + saved.getId())).body(saved);
  }

  @PutMapping("/{id}")
  public ResponseEntity<Book> updateBook(@PathVariable long id, @RequestBody BookRequest req) {
    Book updated = books.update(id, req.title(), req.author(), requireYear(req));
    log.info("Book updated: id={}, title='{}'", updated.getId(), updated.getTitle());
    return ResponseEntity.status(HttpStatus.OK).body(updated);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteBook(@PathVariable long id) {
    books.delete(id);
    log.info("Book deleted: id={}", id);
    return ResponseEntity.noContent().build();
  }

  private static int requireYear(BookRequest req) {
    if (req.pubYear() == null) {
      throw new ValidationException("pubYear is required");
    }
    return req.pubYear();
  }
}
