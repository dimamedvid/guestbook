package sumdu.edu.ua.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletRegistrationBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import sumdu.edu.ua.config.WebConfig;
import sumdu.edu.ua.web.controller.BooksApiController;
import sumdu.edu.ua.web.controller.BooksController;
import sumdu.edu.ua.web.controller.CommentsController;

/**
 * Піднімає весь застосунок на випадковому порту і перевіряє Spring MVC:
 * DispatcherServlet, @EnableWebMvc, контролери, JSON-відповіді, CRUD і обробку помилок.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SpringMvcTest {

  @Autowired ApplicationContext context;
  @Autowired TestRestTemplate http;
  private final ObjectMapper json = new ObjectMapper();

  @Test
  void dispatcherServletIsRegisteredAutomatically() {
    assertThat(context.getBean(DispatcherServlet.class)).isNotNull();
    assertThat(context.getBean(DispatcherServletRegistrationBean.class).getPath()).isEqualTo("/");
  }

  @Test
  void webConfigEnablesWebMvc() {
    assertThat(WebConfig.class.isAnnotationPresent(EnableWebMvc.class)).isTrue();
    assertThat(context.getBeansWithAnnotation(EnableWebMvc.class)).containsKey("webConfig");
  }

  @Test
  void controllersAreBeans() {
    assertThat(context.getBean(BooksController.class)).isNotNull();
    assertThat(context.getBean(CommentsController.class)).isNotNull();
    assertThat(context.getBean(BooksApiController.class)).isNotNull();
  }

  @Test
  void booksReturnsJsonList() throws Exception {
    ResponseEntity<String> r = http.getForEntity("/books?size=5", String.class);
    assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(r.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
    JsonNode body = json.readTree(r.getBody());
    assertThat(body.get("items").size()).isBetween(1, 5);
    assertThat(body.get("total").asLong()).isGreaterThanOrEqualTo(12);
  }

  @Test
  void bookWithCommentsAndAddingComment() throws Exception {
    // C: POST /comments
    var created = http.postForEntity("/comments",
        jsonEntity(Map.of("bookId", 1, "author", "Тест", "text", "Відгук з тесту")), String.class);
    assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    JsonNode comment = json.readTree(created.getBody());
    assertThat(comment.get("author").asText()).isEqualTo("Тест");
    assertThat(comment.get("createdAt").isTextual()).isTrue(); // Instant як рядок ISO-8601

    // R: GET /books/{id} повертає книгу разом з відгуками
    JsonNode page = json.readTree(http.getForEntity("/books/1", String.class).getBody());
    assertThat(page.get("book").get("id").asLong()).isEqualTo(1);
    assertThat(page.get("comments").findValuesAsText("text")).contains("Відгук з тесту");

    // D: DELETE видаляє відгук (свіжий, тому правило 24 годин дозволяє)
    long id = comment.get("id").asLong();
    var deleted = http.exchange("/books/1/comments/" + id, HttpMethod.DELETE, null, String.class);
    assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
  }

  @Test
  void bookCrudThroughApi() throws Exception {
    var created = http.postForEntity("/api/books",
        jsonEntity(Map.of("title", "Тестова книга", "author", "Автор", "pubYear", 2020)), String.class);
    assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    long id = json.readTree(created.getBody()).get("id").asLong();
    assertThat(created.getHeaders().getLocation()).hasToString("/api/books/" + id);

    var updated = http.exchange("/api/books/" + id, HttpMethod.PUT,
        jsonEntity(Map.of("title", "Нова назва", "author", "Автор", "pubYear", 2021)), String.class);
    assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);

    JsonNode read = json.readTree(http.getForEntity("/api/books/" + id, String.class).getBody());
    assertThat(read.get("title").asText()).isEqualTo("Нова назва");
    assertThat(read.get("pubYear").asInt()).isEqualTo(2021);
  }

  @Test
  void errorsHaveStatusAndJsonBody() throws Exception {
    assertError(http.getForEntity("/books/999999", String.class), 404);
    assertError(http.getForEntity("/books/abc", String.class), 400);
    assertError(http.getForEntity("/books/0", String.class), 400);
    assertError(http.getForEntity("/books?sort=password", String.class), 400);
    assertError(http.getForEntity("/nope", String.class), 404);
    assertError(http.postForEntity("/comments", jsonEntity(Map.of("bookId", 1, "author", " ", "text", "x")), String.class), 400);
    assertError(http.exchange("/comments", HttpMethod.POST, rawJson("{oops"), String.class), 400);
    assertError(http.exchange("/books", HttpMethod.PUT, null, String.class), 405);
  }

  @Test
  void rootRedirectsToBooks() {
    var r = http.getForEntity("/", String.class);
    // TestRestTemplate сам іде за перенаправленням
    assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(r.getBody()).contains("\"items\"");
  }

  private void assertError(ResponseEntity<String> r, int status) throws Exception {
    assertThat(r.getStatusCode().value()).isEqualTo(status);
    JsonNode body = json.readTree(r.getBody());
    assertThat(body.get("status").asInt()).isEqualTo(status);
    assertThat(body.has("message")).isTrue();
    assertThat(body.has("path")).isTrue();
  }

  private static HttpEntity<Map<String, Object>> jsonEntity(Map<String, Object> body) {
    var headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    return new HttpEntity<>(body, headers);
  }

  private static HttpEntity<String> rawJson(String body) {
    var headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    return new HttpEntity<>(body, headers);
  }
}
