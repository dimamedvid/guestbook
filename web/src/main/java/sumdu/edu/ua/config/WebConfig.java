package sumdu.edu.ua.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import sumdu.edu.ua.web.RequestLoggingInterceptor;

/**
 * Налаштування Spring MVC поверх автоконфігурації Spring Boot.
 *
 * У лаб. 5 тут стояв @EnableWebMvc. Він вимикає автоконфігурацію MVC від Spring Boot
 * і сам оголошує біни на зразок localeResolver. Через це власний LocaleResolver для
 * локалізації (LanguageConfig) зареєструвати неможливо: Spring падає з конфліктом бінів.
 * Тому в лаб. 6 MVC налаштовує Spring Boot (DispatcherServlet, Thymeleaf ViewResolver,
 * JSON через Jackson), а цей клас лише доповнює його через WebMvcConfigurer.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

  private final RequestLoggingInterceptor requestLogging;

  public WebConfig(RequestLoggingInterceptor requestLogging) {
    this.requestLogging = requestLogging;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(requestLogging);
  }
}
