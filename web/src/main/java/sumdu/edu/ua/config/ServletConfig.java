package sumdu.edu.ua.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import sumdu.edu.ua.web.error.ErrorFilter;
import sumdu.edu.ua.web.http.BooksApiServlet;
import sumdu.edu.ua.web.http.BooksServlet;

/**
 * Реєстрація сервлетів і фільтра замість web.xml.
 * Самі сервлети – біни Spring (@Component), тому отримують залежності через DI,
 * а тут лише прив'язуються до URL.
 */
@Configuration
public class ServletConfig {

  @Bean
  public ServletRegistrationBean<BooksServlet> booksServletRegistration(BooksServlet servlet) {
    return new ServletRegistrationBean<>(servlet, "/books/*");
  }

  @Bean
  public ServletRegistrationBean<BooksApiServlet> booksApiServletRegistration(BooksApiServlet servlet) {
    return new ServletRegistrationBean<>(servlet, "/api/books");
  }

  /** Уніфіковані JSON-помилки для всіх запитів; спрацьовує першим. */
  @Bean
  public FilterRegistrationBean<ErrorFilter> errorFilterRegistration() {
    var registration = new FilterRegistrationBean<>(new ErrorFilter());
    registration.addUrlPatterns("/*");
    registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
    return registration;
  }
}
