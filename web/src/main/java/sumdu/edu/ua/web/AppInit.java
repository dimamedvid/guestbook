package sumdu.edu.ua.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Точка входу Spring Boot.
 * scanBasePackages = "sumdu.edu.ua": сканування знаходить біни в усіх модулях
 * (@Repository у persistence, @Configuration/@Component/@Service у web).
 * Автоконфігурація піднімає вбудований Tomcat замість розгортання WAR через web.xml.
 */
@SpringBootApplication(scanBasePackages = "sumdu.edu.ua")
@ConfigurationPropertiesScan("sumdu.edu.ua")
public class AppInit {

  public static void main(String[] args) {
    SpringApplication.run(AppInit.class, args);
  }
}
