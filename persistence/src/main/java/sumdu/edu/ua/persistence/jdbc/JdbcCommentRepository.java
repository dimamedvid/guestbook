package sumdu.edu.ua.persistence.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

/** Реалізація CommentRepositoryPort через JDBC/H2.
 * @Repository: бін Spring, який знаходить сканування компонентів і впроваджує за типом порту з core.
 */
@Repository
public class JdbcCommentRepository implements CommentRepositoryPort {

  @Override
  public Comment add(long bookId, String author, String text) {
    try (var c = Db.get();
         var ps = c.prepareStatement(
             "insert into comments(book_id, author, text) values (?, ?, ?)",
             Statement.RETURN_GENERATED_KEYS)) {
      ps.setLong(1, bookId);
      ps.setString(2, author);
      ps.setString(3, text);
      ps.executeUpdate();
      try (var keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
          return findById(bookId, keys.getLong(1))
              .orElseThrow(() -> new IllegalStateException("Inserted comment not found"));
        }
      }
      throw new IllegalStateException("Insert succeeded but no id generated");
    } catch (SQLException e) {
      throw new IllegalStateException("DB insert error", e);
    }
  }

  @Override
  public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
    var where = new StringBuilder(" where book_id = ?");
    if (author != null && !author.isBlank()) {
      where.append(" and author like ?");
    }
    if (since != null) {
      where.append(" and created_at >= ?");
    }

    try (var c = Db.get()) {
      var items = new ArrayList<Comment>();
      try (var ps = c.prepareStatement(
          "select id, book_id, author, text, created_at from comments" + where
              + " order by created_at desc, id desc limit ? offset ?")) {
        int i = 1;
        ps.setLong(i++, bookId);
        if (author != null && !author.isBlank()) {
          ps.setString(i++, "%" + author + "%");
        }
        if (since != null) {
          ps.setTimestamp(i++, Timestamp.from(since));
        }
        ps.setInt(i++, request.getSize());
        ps.setInt(i, request.getOffset());
        try (var rs = ps.executeQuery()) {
          while (rs.next()) {
            items.add(map(rs));
          }
        }
      }

      long total;
      try (var ps = c.prepareStatement("select count(*) from comments" + where)) {
        int i = 1;
        ps.setLong(i++, bookId);
        if (author != null && !author.isBlank()) {
          ps.setString(i++, "%" + author + "%");
        }
        if (since != null) {
          ps.setTimestamp(i, Timestamp.from(since));
        }
        try (var rs = ps.executeQuery()) {
          rs.next();
          total = rs.getLong(1);
        }
      }
      return new Page<>(items, request, total);
    } catch (SQLException e) {
      throw new IllegalStateException("DB query error", e);
    }
  }

  @Override
  public Optional<Comment> findById(long bookId, long commentId) {
    try (var c = Db.get();
         var ps = c.prepareStatement(
             "select id, book_id, author, text, created_at from comments where id = ? and book_id = ?")) {
      ps.setLong(1, commentId);
      ps.setLong(2, bookId);
      try (var rs = ps.executeQuery()) {
        return rs.next() ? Optional.of(map(rs)) : Optional.empty();
      }
    } catch (SQLException e) {
      throw new IllegalStateException("DB query error", e);
    }
  }

  @Override
  public void delete(long bookId, long commentId) {
    try (var c = Db.get();
         var ps = c.prepareStatement("delete from comments where id = ? and book_id = ?")) {
      ps.setLong(1, commentId);
      ps.setLong(2, bookId);
      ps.executeUpdate();
    } catch (SQLException e) {
      throw new IllegalStateException("DB delete error", e);
    }
  }

  private static Comment map(ResultSet rs) throws SQLException {
    Instant createdAt = rs.getObject("created_at", OffsetDateTime.class).toInstant();
    return new Comment(rs.getLong("id"), rs.getLong("book_id"),
        rs.getString("author"), rs.getString("text"), createdAt);
  }
}
