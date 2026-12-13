package sumdu.edu.ua.config;

import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * Після старту виводить у лог параметри застосунку (@Value з application.yaml)
 * і список бінів проєкту, щоб перевірити, що всі вони створені.
 */
@Component
public class StartupReport implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(StartupReport.class);

  private final ApplicationContext context;
  private final String appName;
  private final int port;

  public StartupReport(ApplicationContext context,
                       @Value("${spring.application.name}") String appName,
                       @Value("${server.port}") int port) {
    this.context = context;
    this.appName = appName;
    this.port = port;
  }

  @Override
  public void run(ApplicationArguments args) {
    log.info("Application '{}' started at http://localhost:{}/books", appName, port);
    log.info("Project beans in the Spring context:");
    var factory = ((ConfigurableApplicationContext) context).getBeanFactory();
    Arrays.stream(context.getBeanDefinitionNames())
        .sorted()
        .forEach(name -> {
          Class<?> type = context.getType(name);
          // біни з @Bean-методів наших конфігурацій (наприклад Clock) мають чужий тип, але наш factory-клас
          String factoryBean = factory.getBeanDefinition(name).getFactoryBeanName();
          boolean ours = type != null && type.getName().startsWith("sumdu.edu.ua");
          boolean fromOurConfig = factoryBean != null && factoryBean.endsWith("Config");
          if (ours || fromOurConfig) {
            log.info("  {} -> {}{}", name, type == null ? "?" : type.getName(),
                fromOurConfig ? "  (@Bean in " + factoryBean + ")" : "");
          }
        });
  }
}
