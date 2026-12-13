package sumdu.edu.ua.config;

import java.io.File;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.stereotype.Component;

/**
 * Налаштування вбудованого Tomcat, які раніше задавались у web.xml або залежали від контейнера.
 *
 * 1. Welcome-файл: запит "/" віддає index.jsp, який перенаправляє на /books.
 *    Вбудований Tomcat у Spring Boot не має списку welcome-файлів за замовчуванням.
 *
 * 2. Папка з JSP під час запуску з IDE: Spring Boot шукає src/main/webapp відносно робочої папки.
 *    IntelliJ запускає main() з кореня багатомодульного проєкту, де такої папки немає,
 *    тому підставляємо web/src/main/webapp. У зібраному WAR і при mvn -pl web spring-boot:run
 *    це налаштування не спрацьовує.
 */
@Component
public class TomcatCustomizer implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

  @Override
  public void customize(TomcatServletWebServerFactory factory) {
    factory.addContextCustomizers(context -> context.addWelcomeFile("index.jsp"));

    File moduleRoot = new File("src/main/webapp");
    File fromProjectRoot = new File("web/src/main/webapp");
    if (!moduleRoot.isDirectory() && fromProjectRoot.isDirectory()) {
      factory.setDocumentRoot(fromProjectRoot);
    }
  }
}
