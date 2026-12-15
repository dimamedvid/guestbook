package sumdu.edu.ua.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.CurrentUserPort;
import sumdu.edu.ua.core.port.PasswordHasher;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;

/**
 * Реєстрація сервісів core як Spring-бінів (у лаб. 4–9 цей клас називався CoreConfig).
 * Сюди ж підключаються AOP-аспекти: Spring загортає біни у проксі, а аспекти з пакета web.aop
 * перехоплюють виклики методів (логування CommentService.delete, час роботи всіх сервісів).
 * Модуль core не залежить від Spring, тому його сервіси реєструються тут методами @Bean,
 * а не анотаціями на самих класах. Параметри методів Spring підставляє з контейнера:
 * Порти (CatalogRepositoryPort, CommentRepositoryPort, UserRepositoryPort) – це JPA-адаптери з модуля persistence.
 * Сервіси позначені @Transactional (jakarta.transaction), тому Spring загортає ці біни у проксі,
 * яке відкриває транзакцію на кожен виклик методу.
 */
@Configuration
public class ServiceConfig {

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
  public UserService userService(UserRepositoryPort userRepo, PasswordHasher hasher) {
    return new UserService(userRepo, hasher);
  }

  @Bean
  public CommentService commentService(CommentRepositoryPort commentRepo,
                                       CatalogRepositoryPort bookRepo,
                                       UserService userService,
                                       CurrentUserPort currentUser,
                                       Clock clock) {
    return new CommentService(commentRepo, bookRepo, userService, currentUser, clock);
  }
}
