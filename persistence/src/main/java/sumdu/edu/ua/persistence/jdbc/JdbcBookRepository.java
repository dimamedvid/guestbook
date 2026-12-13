package sumdu.edu.ua.persistence.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;

/** Реалізація CatalogRepositoryPort через JDBC/H2.
 * @Repository: бін Spring, який знаходить сканування компонентів і впроваджує за типом порту з core.
 */
@Repository
public class JdbcBookRepository implements CatalogRepositoryPort {

  /** Білий список: поле сортування → колонка. Значення від клієнта ніколи не потрапляє в SQL напряму. */
  private static final Map<String, String> SORT_COLUMNS = Map.of(
      "id", "id",
      "title", "lower(title)",
      "author", "lower(author)",
      "pubYear", "pub_year");

  @Override
  public Page<Book> search(String q, PageRequest request) {
    boolean filter = q != null && !q.isBlank();
    String where = filter ? " where lower(title) like ? or lower(author) like ?" : "";

    String sortField = request.getSortField();
    // Map.of не допускає null-ключів, тому відсутнє сортування обробляємо окремо
    String column = sortField == null ? "id" : SORT_COLUMNS.getOrDefault(sortField, "id");
    String direction = request.getSortField() == null || request.isDescending() ? "desc" : "asc";
    // друге поле id робить порядок стабільним для однакових значень
    String sql = "select id, title, author, pub_year from books" + where
        + " order by " + column + " " + direction + ", id " + direction
        + " limit ? offset ?";

    try (var c = Db.get()) {
      var items = new ArrayList<Book>();
      try (var ps = c.prepareStatement(sql)) {
        int i = bindFilter(ps, filter, q);
        ps.setInt(i++, request.getSize());
        ps.setInt(i, request.getOffset());
        try (var rs = ps.executeQuery()) {
          while (rs.next()) {
            items.add(map(rs));
          }
        }
      }

      long total;
      try (var ps = c.prepareStatement("select count(*) from books" + where)) {
        bindFilter(ps, filter, q);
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
  public Optional<Book> findById(long id) {
    try (var c = Db.get();
         var ps = c.prepareStatement("select id, title, author, pub_year from books where id = ?")) {
      ps.setLong(1, id);
      try (var rs = ps.executeQuery()) {
        return rs.next() ? Optional.of(map(rs)) : Optional.empty();
      }
    } catch (SQLException e) {
      throw new IllegalStateException("DB query error", e);
    }
  }

  @Override
  public Book add(String title, String author, int pubYear) {
    try (var c = Db.get();
         var ps = c.prepareStatement(
             "insert into books(title, author, pub_year) values (?, ?, ?)",
             Statement.RETURN_GENERATED_KEYS)) {
      ps.setString(1, title);
      ps.setString(2, author);
      ps.setInt(3, pubYear);
      ps.executeUpdate();
      try (var keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
          return new Book(keys.getLong(1), title, author, pubYear);
        }
      }
      throw new IllegalStateException("Insert succeeded but no id generated");
    } catch (SQLException e) {
      throw new IllegalStateException("DB insert book failed", e);
    }
  }

  @Override
  public Optional<Book> update(long id, String title, String author, int pubYear) {
    try (var c = Db.get();
         var ps = c.prepareStatement("update books set title = ?, author = ?, pub_year = ? where id = ?")) {
      ps.setString(1, title);
      ps.setString(2, author);
      ps.setInt(3, pubYear);
      ps.setLong(4, id);
      return ps.executeUpdate() == 1 ? Optional.of(new Book(id, title, author, pubYear)) : Optional.empty();
    } catch (SQLException e) {
      throw new IllegalStateException("DB update book failed", e);
    }
  }

  private static int bindFilter(PreparedStatement ps, boolean filter, String q) throws SQLException {
    int i = 1;
    if (filter) {
      String pattern = "%" + q.toLowerCase() + "%";
      ps.setString(i++, pattern);
      ps.setString(i++, pattern);
    }
    return i;
  }

  private static Book map(ResultSet rs) throws SQLException {
    return new Book(rs.getLong("id"), rs.getString("title"), rs.getString("author"), rs.getInt("pub_year"));
  }
}
