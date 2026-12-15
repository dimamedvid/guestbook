package sumdu.edu.ua.web.mail;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Надсилання листа через HTTP API сервісу Resend (https://resend.com).
 * На Render вихідні SMTP-порти (465/587) заблоковані, тому замість SMTP застосунок робить
 * звичайний HTTPS-запит: POST https://api.resend.com/emails з ключем у заголовку Authorization.
 * SMTP-сервер при цьому працює на боці Resend.
 */
@Component
public class ResendClient {
  private static final Logger log = LoggerFactory.getLogger(ResendClient.class);
  public static final String API_URL = "https://api.resend.com/emails";

  private final RestClient http;

  public ResendClient(RestClient.Builder builder) {
    this.http = builder.build();
  }

  /** Кидає виняток, якщо Resend відповів помилкою (наприклад, 403 для чужої адреси на безкоштовному тарифі). */
  public void send(String apiKey, String from, String to, String subject, String html) {
    Map<String, Object> body = Map.of(
        "from", from,
        "to", List.of(to),
        "subject", subject,
        "html", html);
    String response = http.post()
        .uri(API_URL)
        .contentType(MediaType.APPLICATION_JSON)
        .headers(h -> h.setBearerAuth(apiKey))
        .body(body)
        .retrieve()
        .body(String.class);
    log.info("Resend accepted email to {} with subject '{}': {}", to, subject, response);
  }
}
