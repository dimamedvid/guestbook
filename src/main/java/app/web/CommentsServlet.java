package app.web;

import app.db.CommentDao;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CommentsServlet extends HttpServlet {
  private static final Logger log = LoggerFactory.getLogger(CommentsServlet.class);
  private static final int MAX_AUTHOR = 64;
  private static final int MAX_TEXT = 1000;

  private final CommentDao dao = new CommentDao();
  private final ObjectMapper om = new ObjectMapper();

  /**
   * GET /comments
   * 200 OK + JSON-масив коментарів (найновіші зверху).
   * Помилка БД: 500 + "DB error".
   */
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    try {
      var comments = dao.list();
      resp.setContentType("application/json; charset=UTF-8");
      om.writeValue(resp.getWriter(), comments);
    } catch (SQLException ex) {
      log.error("Failed to load comments", ex);
      resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DB error");
    }
  }

  /**
   * POST /comments
   * 204 No Content при успіху.
   * Валідація: 400 (порожні або задовгі поля).
   * Помилка БД: 500 + "DB error".
   */
  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    // Кодування треба задати ДО першого читання параметрів
    req.setCharacterEncoding("UTF-8");

    String author = trim(req.getParameter("author"));
    String text = trim(req.getParameter("text"));

    if (author.isEmpty() || text.isEmpty()) {
      resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "author and text are required");
      return;
    }
    if (author.length() > MAX_AUTHOR) {
      resp.sendError(HttpServletResponse.SC_BAD_REQUEST,
          "author must be at most " + MAX_AUTHOR + " characters");
      return;
    }
    if (text.length() > MAX_TEXT) {
      resp.sendError(HttpServletResponse.SC_BAD_REQUEST,
          "text must be at most " + MAX_TEXT + " characters");
      return;
    }

    try {
      long id = dao.add(author, text);
      log.info("New comment: id={}, author={}, length={}", id, author, text.length());
      resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    } catch (SQLException ex) {
      log.error("Failed to save comment", ex);
      resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DB error");
    }
  }

  private static String trim(String s) {
    return s == null ? "" : s.trim();
  }
}
