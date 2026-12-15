package sumdu.edu.ua.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Параметри листів з application.yaml (префікс "app.mail").
 *
 * @param to      кому надсилати лист про нову книгу (APP_MAIL_ADMIN)
 * @param baseUrl адреса застосунку для посилань у листах (APP_BASE_URL)
 * @param logoUrl raw-URL логотипу на GitHub
 * @param resend  налаштування Resend HTTP API (RESEND_API_KEY, MAIL_FROM)
 */
@ConfigurationProperties(prefix = "app.mail")
public record AppMailProperties(String to, String baseUrl, String logoUrl, Resend resend) {

  public AppMailProperties {
    if (resend == null) {
      resend = new Resend(null, null);
    }
  }

  /** @param apiKey ключ API (лише зі змінної середовища); @param from відправник, напр. "Book App &lt;onboarding@resend.dev&gt;" */
  public record Resend(String apiKey, String from) {
    public boolean configured() {
      return apiKey != null && !apiKey.isBlank();
    }
  }
}
