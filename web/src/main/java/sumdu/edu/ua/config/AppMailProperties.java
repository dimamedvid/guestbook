package sumdu.edu.ua.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Параметри листів з application.yaml (префікс "app.mail").
 *
 * @param to      кому надсилати лист про нову книгу
 * @param baseUrl адреса застосунку для посилання "Переглянути книгу"
 * @param logoUrl raw-URL логотипу на GitHub
 */
@ConfigurationProperties(prefix = "app.mail")
public record AppMailProperties(String to, String baseUrl, String logoUrl) {
}
