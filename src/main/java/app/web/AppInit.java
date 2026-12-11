package app.web;

import app.db.CommentDao;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Точка входу: при старті контексту створює схему БД. */
public class AppInit implements ServletContextListener {
  private static final Logger log = LoggerFactory.getLogger(AppInit.class);

  @Override
  public void contextInitialized(ServletContextEvent e) {
    try {
      new CommentDao().init();
      log.info("Database initialized (table comments is ready)");
    } catch (Exception ex) {
      throw new IllegalStateException("Cannot initialize database", ex);
    }
  }
}
