package sumdu.edu.ua.persistence.jdbc;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Бін, що демонструє життєвий цикл: Spring створює його під час старту контексту,
 * викликає @PostConstruct (створення схеми БД) і @PreDestroy під час зупинки застосунку.
 * Раніше цю роль виконував ServletContextListener AppInit з web.xml.
 */
@Component
public class SchemaInitializer {
  private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);

  @PostConstruct
  public void init() {
    DbInit.init();
    log.info("Bean lifecycle: SchemaInitializer @PostConstruct – database schema is ready");
  }

  @PreDestroy
  public void shutdown() {
    log.info("Bean lifecycle: SchemaInitializer @PreDestroy – application context is closing");
  }
}
