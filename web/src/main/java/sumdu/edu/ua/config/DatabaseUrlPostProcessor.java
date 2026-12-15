package sumdu.edu.ua.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Render показує адресу бази у форматі postgresql://USER:PASSWORD@HOST[:PORT]/DATABASE,
 * а Spring Boot (JDBC) чекає jdbc:postgresql://HOST:5432/DATABASE і окремо логін і пароль.
 *
 * Якщо в SPRING_DATASOURCE_URL вставили URL у форматі Render, цей клас ще до старту Spring
 * перетворює його: робить JDBC-URL, додає порт 5432, а логін і пароль бере з URL
 * (якщо SPRING_DATASOURCE_USERNAME / PASSWORD не задані окремо).
 * Для зовнішнього URL (хост *.render.com) додає sslmode=require.
 * URL у форматі jdbc:... не змінюється.
 *
 * Реєстрація: META-INF/spring.factories.
 */
public class DatabaseUrlPostProcessor implements EnvironmentPostProcessor {

  static final String SOURCE_NAME = "convertedDatabaseUrl";

  @Override
  public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
    String url = env.getProperty("spring.datasource.url");
    Map<String, Object> converted = convert(url,
        env.getProperty("spring.datasource.username"), env.getProperty("spring.datasource.password"));
    if (!converted.isEmpty()) {
      env.getPropertySources().addFirst(new MapPropertySource(SOURCE_NAME, converted));
    }
  }

  /** Порожня мапа – перетворення не потрібне. Окремий метод, щоб його можна було перевірити тестом. */
  static Map<String, Object> convert(String url, String username, String password) {
    Map<String, Object> result = new HashMap<>();
    if (url == null || !(url.startsWith("postgres://") || url.startsWith("postgresql://"))) {
      return result;
    }
    URI uri = URI.create(url.replaceFirst("^postgres(ql)?://", "http://"));
    int port = uri.getPort() == -1 ? 5432 : uri.getPort();
    String jdbc = "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath();
    if (uri.getHost().endsWith(".render.com")) {
      jdbc += "?sslmode=require";
    }
    result.put("spring.datasource.url", jdbc);

    String userInfo = uri.getRawUserInfo();
    if (userInfo != null) {
      String[] parts = userInfo.split(":", 2);
      // локальне значення за замовчуванням "sa" (H2) не вважаємо заданим
      if (username == null || username.isBlank() || username.equals("sa")) {
        result.put("spring.datasource.username", decode(parts[0]));
      }
      if (parts.length > 1 && (password == null || password.isBlank())) {
        result.put("spring.datasource.password", decode(parts[1]));
      }
    }
    return result;
  }

  private static String decode(String s) {
    return URLDecoder.decode(s, StandardCharsets.UTF_8);
  }
}
