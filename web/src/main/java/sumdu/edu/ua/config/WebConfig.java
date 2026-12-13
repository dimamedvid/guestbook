package sumdu.edu.ua.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import sumdu.edu.ua.web.RequestLoggingInterceptor;

/**
 * Конфігурація Spring MVC.
 *
 * @EnableWebMvc вмикає анотаційний режим MVC: Spring шукає @Controller/@RestController,
 * будує таблицю маршрутів з @RequestMapping/@GetMapping/@PostMapping і підключає Jackson
 * для перетворення об'єктів у JSON. Сам DispatcherServlet Spring Boot реєструє автоматично на "/".
 *
 * Важливо: з @EnableWebMvc Spring Boot вимикає свою автоконфігурацію MVC (WebMvcAutoConfiguration),
 * тому все потрібне налаштовується тут через WebMvcConfigurer:
 *   - інтерсептор, який логує кожен запит (аналог Filter у сервлетах);
 *   - JSON-конвертер отримує ObjectMapper від Spring Boot, щоб дати (Instant) були рядками ISO-8601.
 *
 * JSP-представлень у роботі немає (MVC без шару View), тому ViewResolver не налаштовується.
 */
@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {

  private final RequestLoggingInterceptor requestLogging;
  private final ObjectMapper objectMapper;

  public WebConfig(RequestLoggingInterceptor requestLogging, ObjectMapper objectMapper) {
    this.requestLogging = requestLogging;
    this.objectMapper = objectMapper;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(requestLogging);
  }

  @Override
  public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
    for (HttpMessageConverter<?> converter : converters) {
      if (converter instanceof MappingJackson2HttpMessageConverter jackson) {
        jackson.setObjectMapper(objectMapper);
      }
    }
  }
}
