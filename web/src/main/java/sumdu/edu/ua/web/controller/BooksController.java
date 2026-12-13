package sumdu.edu.ua.web.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sumdu.edu.ua.config.CatalogProperties;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.web.service.BookPageService;
import sumdu.edu.ua.web.service.BookPageService.BookPage;

/**
 * Замінює BooksServlet з лаб. 4. Повертає JSON замість JSP.
 *   GET /books?q=&page=&size=&sort=   список книг
 *   GET /books/{id}                    книга разом з відгуками
 *
 * @RestController = @Controller + @ResponseBody: те, що повертає метод, Jackson перетворює в JSON.
 */
@RestController
@RequestMapping("/books")
public class BooksController {

  private final BookService books;
  private final BookPageService pages;
  private final CatalogProperties catalog;

  public BooksController(BookService books, BookPageService pages, CatalogProperties catalog) {
    this.books = books;
    this.pages = pages;
    this.catalog = catalog;
  }

  @GetMapping
  public Page<Book> list(@RequestParam(required = false) String q,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(required = false) Integer size,
                         @RequestParam(defaultValue = "title") String sort) {
    int pageSize = size == null ? catalog.defaultPageSize() : size;
    return books.search(q, page, pageSize, sort);
  }

  @GetMapping("/{id}")
  public BookPage book(@PathVariable long id) {
    return pages.load(id);
  }
}
