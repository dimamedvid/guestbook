package sumdu.edu.ua.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;

/**
 * Конфігурація бінів доменного шару.
 * Модуль core не залежить від Spring, тому його сервіси реєструються тут методами @Bean,
 * а не анотаціями на самих класах. Параметри методів Spring підставляє з контейнера:
 * CatalogRepositoryPort і CommentRepositoryPort – це @Repository-біни з модуля persistence.
 */
@Configuration
public class CoreConfig {

  /** Кастомний бін: системний годинник. CommentService використовує його для правила 24 годин. */
  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  public BookService bookService(CatalogRepositoryPort bookRepo) {
    return new BookService(bookRepo);
  }

  @Bean
  public CommentService commentService(CommentRepositoryPort commentRepo,
                                       CatalogRepositoryPort bookRepo,
                                       Clock clock) {
    return new CommentService(commentRepo, bookRepo, clock);
  }
}
