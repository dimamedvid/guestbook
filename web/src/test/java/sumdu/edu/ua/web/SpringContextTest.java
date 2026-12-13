package sumdu.edu.ua.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;
import org.springframework.test.util.ReflectionTestUtils;
import sumdu.edu.ua.config.CatalogProperties;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.http.BooksServlet;
import sumdu.edu.ua.web.service.BookPageService;

/**
 * Піднімає весь застосунок (Spring-контекст + вбудований Tomcat на випадковому порту)
 * і перевіряє, що біни створені, зв'язані між собою і що HTTP працює.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SpringContextTest {

  @Autowired ApplicationContext context;
  @Autowired TestRestTemplate http;

  @Test
  void repositoriesFromPersistenceAreBeansBehindCorePorts() {
    var bookRepo = context.getBean(CatalogRepositoryPort.class);
    var commentRepo = context.getBean(CommentRepositoryPort.class);
    assertThat(bookRepo.getClass().getSimpleName()).isEqualTo("JdbcBookRepository");
    assertThat(commentRepo.getClass().getSimpleName()).isEqualTo("JdbcCommentRepository");
    assertThat(bookRepo.getClass().isAnnotationPresent(Repository.class)).isTrue();
  }

  @Test
  void coreServicesAreBeansWiredWithRepositoriesAndCustomClock() {
    var commentService = context.getBean(CommentService.class);
    assertThat(context.getBean(BookService.class)).isNotNull();
    // CommentService отримав саме кастомний бін Clock і ті самі репозиторії, що є в контексті
    assertThat(ReflectionTestUtils.getField(commentService, "clock")).isSameAs(context.getBean(Clock.class));
    assertThat(ReflectionTestUtils.getField(commentService, "comments")).isSameAs(context.getBean(CommentRepositoryPort.class));
    assertThat(ReflectionTestUtils.getField(commentService, "books")).isSameAs(context.getBean(CatalogRepositoryPort.class));
  }

  @Test
  void servletReceivesDependenciesThroughConstructorAndField() {
    var servlet = context.getBean(BooksServlet.class);
    // конструктор
    assertThat(ReflectionTestUtils.getField(servlet, "books")).isSameAs(context.getBean(BookService.class));
    assertThat(ReflectionTestUtils.getField(servlet, "pages")).isSameAs(context.getBean(BookPageService.class));
    // поле з @Autowired
    assertThat(ReflectionTestUtils.getField(servlet, "catalog")).isSameAs(context.getBean(CatalogProperties.class));
  }

  @Test
  void servletsAreRegisteredThroughBeanConfiguration() {
    assertThat(context.getBeansOfType(ServletRegistrationBean.class).values())
        .extracting(r -> r.getUrlMappings().iterator().next())
        .containsExactlyInAnyOrder("/books/*", "/api/books");
  }

  @Test
  void propertiesAreLoadedFromApplicationYaml() {
    var props = context.getBean(CatalogProperties.class);
    assertThat(props.title()).isEqualTo("Каталог книг");
    assertThat(props.defaultPageSize()).isEqualTo(10);
    assertThat(props.commentsPageSize()).isEqualTo(50);
    assertThat(context.getEnvironment().getProperty("spring.application.name")).isEqualTo("book-catalog");
  }

  @Test
  void httpEndpointsWork() {
    var page = http.getForEntity("/books", String.class);
    assertThat(page.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(page.getBody()).contains("<h1>Каталог книг</h1>");

    var api = http.getForEntity("/api/books?size=3", String.class);
    assertThat(api.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(api.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();

    var missing = http.getForEntity("/books/999999", String.class);
    assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(missing.getBody()).contains("\"status\":404");
  }
}
