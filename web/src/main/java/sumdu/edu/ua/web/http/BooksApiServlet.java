package sumdu.edu.ua.web.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.config.Beans;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.BookService;

/**
 * JSON-API каталогу.
 *   GET  /api/books?q=&page=&size=&sort=   сторінка книг у JSON
 *   POST /api/books  {"title","author","pubYear"}   додати книгу (201)
 */
public class BooksApiServlet extends HttpServlet {
  private static final Logger log = LoggerFactory.getLogger(BooksApiServlet.class);
  private final ObjectMapper om = new ObjectMapper();
  private BookService books;

  @Override
  public void init() {
    books = Beans.bookService();
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    int page = Params.intParam(req.getParameter("page"), "page", 0);
    int size = Params.intParam(req.getParameter("size"), "size", 10);
    var result = books.search(req.getParameter("q"), page, size, req.getParameter("sort"));
    resp.setContentType("application/json; charset=UTF-8");
    om.writeValue(resp.getWriter(), result);
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    JsonNode body;
    try {
      body = om.readTree(req.getInputStream());
    } catch (IOException e) {
      throw new ValidationException("request body must be valid JSON");
    }
    if (body == null || !body.isObject()) {
      throw new ValidationException("request body must be a JSON object");
    }
    JsonNode year = body.path("pubYear");
    if (!year.canConvertToInt()) {
      throw new ValidationException("pubYear must be a number");
    }
    Book saved = books.add(body.path("title").asText(null), body.path("author").asText(null), year.asInt());
    log.info("Book created: id={}, title='{}'", saved.getId(), saved.getTitle());

    resp.setStatus(HttpServletResponse.SC_CREATED);
    resp.setContentType("application/json; charset=UTF-8");
    om.writeValue(resp.getWriter(), saved);
  }
}
