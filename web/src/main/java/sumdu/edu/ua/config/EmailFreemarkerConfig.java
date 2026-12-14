package sumdu.edu.ua.config;

import freemarker.core.HTMLOutputFormat;
import freemarker.template.Configuration;
import freemarker.template.TemplateExceptionHandler;
import java.util.Locale;
import org.springframework.context.annotation.Bean;

/**
 * Окрема конфігурація FreeMarker для e-mail шаблонів (src/main/resources/mail-templates).
 * Веб-сторінки генерує Thymeleaf, а FreeMarker тут – звичайна бібліотека, яка перетворює
 * шаблон + модель (Map) на рядок з HTML листа.
 */
@org.springframework.context.annotation.Configuration
public class EmailFreemarkerConfig {

  @Bean(name = "emailFreemarkerConfiguration")
  public Configuration emailFreemarkerConfiguration() {
    Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
    cfg.setClassLoaderForTemplateLoading(getClass().getClassLoader(), "mail-templates");
    cfg.setDefaultEncoding("UTF-8");
    cfg.setLocale(Locale.forLanguageTag("uk"));
    // автоекранування: ${title} з "<script>" виведеться як текст, а не як HTML
    cfg.setOutputFormat(HTMLOutputFormat.INSTANCE);
    // помилка в шаблоні (наприклад, немає змінної) – виняток, а не наполовину згенерований лист
    cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
    cfg.setLogTemplateExceptions(false);
    return cfg;
  }
}
