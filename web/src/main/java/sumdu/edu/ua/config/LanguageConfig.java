package sumdu.edu.ua.config;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

/**
 * Локалізація інтерфейсу (i18n).
 *
 * Як визначається мова сторінки:
 *   1. параметр ?lang=en (LocaleChangeInterceptor) – мова запам'ятовується в cookie "lang";
 *   2. cookie "lang" з попереднього вибору;
 *   3. мова браузера (заголовок Accept-Language), якщо вона серед підтримуваних;
 *   4. інакше українська.
 *
 * Тексти беруться з messages.properties (українська, за замовчуванням),
 * messages_en.properties і messages_fr.properties.
 */
@Configuration
public class LanguageConfig implements WebMvcConfigurer {

  public static final Locale DEFAULT_LOCALE = Locale.forLanguageTag("uk");
  public static final List<String> SUPPORTED = List.of("uk", "en", "fr");

  @Bean
  public LocaleResolver localeResolver() {
    CookieLocaleResolver resolver = new CookieLocaleResolver("lang");
    resolver.setCookieMaxAge(Duration.ofDays(30));
    // без cookie: перша підтримувана мова з Accept-Language (у порядку пріоритету q), інакше українська.
    // Заголовок перевіряємо явно: без нього request.getLocale() повертає мову сервера, а не користувача.
    resolver.setDefaultLocaleFunction(request -> {
      if (request.getHeader("Accept-Language") == null) {
        return DEFAULT_LOCALE;
      }
      for (Locale browser : Collections.list(request.getLocales())) {
        if (SUPPORTED.contains(browser.getLanguage())) {
          return Locale.forLanguageTag(browser.getLanguage());
        }
      }
      return DEFAULT_LOCALE;
    });
    return resolver;
  }

  @Bean
  public LocaleChangeInterceptor localeChangeInterceptor() {
    LocaleChangeInterceptor interceptor = new LocaleChangeInterceptor();
    interceptor.setParamName("lang");
    interceptor.setIgnoreInvalidLocale(true);
    return interceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(localeChangeInterceptor());
  }

  @Bean
  public MessageSource messageSource() {
    ResourceBundleMessageSource source = new ResourceBundleMessageSource();
    source.setBasenames("messages");
    source.setDefaultEncoding("UTF-8");
    // інакше для "uk" Spring спершу взяв би файл мови операційної системи (наприклад messages_en)
    source.setFallbackToSystemLocale(false);
    return source;
  }
}
