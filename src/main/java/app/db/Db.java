package app.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Підключення до H2 (файлова БД у ./data/guest). */
public final class Db {
  private static final String URL = "jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE";

  static {
    try {
      Class.forName("org.h2.Driver");
    } catch (ClassNotFoundException e) {
      throw new IllegalStateException("H2 driver not found", e);
    }
  }

  private Db() {}

  public static Connection get() throws SQLException {
    return DriverManager.getConnection(URL, "sa", "");
  }
}
