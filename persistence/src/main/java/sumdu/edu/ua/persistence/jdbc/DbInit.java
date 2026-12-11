package sumdu.edu.ua.persistence.jdbc;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Створює схему з schema.sql і заповнює каталог кількома книгами, якщо він порожній. */
public final class DbInit {
  private static final Logger log = LoggerFactory.getLogger(DbInit.class);

  private static final Object[][] SEED_BOOKS = {
      {"Кобзар", "Тарас Шевченко", 1840},
      {"Лісова пісня", "Леся Українка", 1911},
      {"Тіні забутих предків", "Михайло Коцюбинський", 1911},
      {"Захар Беркут", "Іван Франко", 1883},
      {"Intermezzo", "Михайло Коцюбинський", 1908},
      {"Місто", "Валер'ян Підмогильний", 1928},
      {"Тигролови", "Іван Багряний", 1944},
      {"Clean Code", "Robert C. Martin", 2008},
      {"Effective Java", "Joshua Bloch", 2018},
      {"Patterns of Enterprise Application Architecture", "Martin Fowler", 2002},
      {"Domain-Driven Design", "Eric Evans", 2003},
      {"Java Concurrency in Practice", "Brian Goetz", 2006},
  };

  private DbInit() {}

  public static void init() {
    try (Connection c = Db.get(); var st = c.createStatement()) {
      for (String cmd : readSchema().split(";")) {
        if (!cmd.isBlank()) {
          st.execute(cmd);
        }
      }
      seedBooks(c);
    } catch (Exception e) {
      throw new IllegalStateException("DB schema init failed", e);
    }
  }

  private static String readSchema() throws Exception {
    try (var in = DbInit.class.getClassLoader().getResourceAsStream("schema.sql")) {
      if (in == null) {
        throw new IllegalStateException("schema.sql not found in resources");
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static void seedBooks(Connection c) throws SQLException {
    try (var st = c.createStatement(); var rs = st.executeQuery("select count(*) from books")) {
      rs.next();
      if (rs.getLong(1) > 0) {
        return;
      }
    }
    try (var ps = c.prepareStatement("insert into books(title, author, pub_year) values (?, ?, ?)")) {
      for (Object[] b : SEED_BOOKS) {
        ps.setString(1, (String) b[0]);
        ps.setString(2, (String) b[1]);
        ps.setInt(3, (Integer) b[2]);
        ps.addBatch();
      }
      ps.executeBatch();
    }
    log.info("DB: seeded {} books", SEED_BOOKS.length);
  }
}
