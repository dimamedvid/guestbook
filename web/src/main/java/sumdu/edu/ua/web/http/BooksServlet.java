package sumdu.edu.ua.web.http;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.config.Beans;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;

/**
 * HTML-інтерфейс каталогу.
 *   GET    /books?q=&page=&size=&sort=          список книг
 *   GET    /books/{id}                           сторінка книги з відгуками
 *   POST   /books/{id}/comments                  додати відгук (author, text)
 *   POST   /books/{id}/comments  _method=delete  видалити відгук з HTML-форми (commentId)
 *   DELETE /books/{id}/comments/{commentId}      видалити відгук (204)
 * Помилки перетворює на JSON ErrorFilter.
 */
public class BooksServlet extends HttpServlet {
  private static final Logger log = LoggerFactory.getLogger(BooksServlet.class);

  private BookService books;
  private CommentService comments;

  @Override
  public void init() {
    books = Beans.bookService();
    comments = Beans.commentService();
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String[] path = segments(req);

    if (path.length == 0) {
      String q = req.getParameter("q");
      int page = Params.intParam(req.getParameter("page"), "page", 0);
      int size = Params.intParam(req.getParameter("size"), "size", 10);
      String sort = req.getParameter("sort");
      if (sort == null || sort.isBlank()) {
        sort = "title";
      }
      req.setAttribute("result", books.search(q, page, size, sort));
      req.setAttribute("q", q == null ? "" : q.trim());
      req.setAttribute("sort", sort);
      req.getRequestDispatcher("/WEB-INF/views/books.jsp").forward(req, resp);
      return;
    }

    if (path.length == 1) {
      long id = Params.longParam(path[0], "id");
      Book book = books.get(id);
      req.setAttribute("book", book);
      req.setAttribute("comments", comments.list(id, 0, 50).getItems());
      req.getRequestDispatcher("/WEB-INF/views/book.jsp").forward(req, resp);
      return;
    }

    throw notFound(req);
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    req.setCharacterEncoding("UTF-8");
    String[] path = segments(req);
    if (path.length != 2 || !"comments".equals(path[1])) {
      throw notFound(req);
    }
    long bookId = Params.longParam(path[0], "id");

    if ("delete".equalsIgnoreCase(req.getParameter("_method"))) {
      long commentId = Params.longParam(req.getParameter("commentId"), "commentId");
      deleteComment(bookId, commentId);
    } else {
      Comment c = comments.add(bookId, req.getParameter("author"), req.getParameter("text"));
      log.info("Comment created: id={}, bookId={}, author='{}', length={}",
          c.getId(), bookId, c.getAuthor(), c.getText().length());
    }
    resp.sendRedirect(req.getContextPath() + "/books/" + bookId);
  }

  @Override
  protected void doDelete(HttpServletRequest req, HttpServletResponse resp) {
    String[] path = segments(req);
    if (path.length != 3 || !"comments".equals(path[1])) {
      throw notFound(req);
    }
    deleteComment(Params.longParam(path[0], "id"), Params.longParam(path[2], "commentId"));
    resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
  }

  private void deleteComment(long bookId, long commentId) {
    Comment c = comments.delete(bookId, commentId);
    log.info("Comment deleted: id={}, bookId={}, author='{}'", commentId, bookId, c.getAuthor());
  }

  /** "/5/comments" → ["5", "comments"]; null або "/" → []. */
  private static String[] segments(HttpServletRequest req) {
    String info = req.getPathInfo();
    if (info == null || info.equals("/")) {
      return new String[0];
    }
    String trimmed = info.startsWith("/") ? info.substring(1) : info;
    if (trimmed.endsWith("/")) {
      trimmed = trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed.split("/");
  }

  private static NotFoundException notFound(HttpServletRequest req) {
    return new NotFoundException("No route for " + req.getMethod() + " " + req.getRequestURI());
  }
}
