package sumdu.edu.ua.config;

import java.util.Arrays;
import java.util.Comparator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.ViewResolver;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Після старту виводить у лог:
 * параметри застосунку (@Value з application.yaml), де зареєстровано DispatcherServlet,
 * який LocaleResolver і які ViewResolver працюють (Thymeleaf), усі маршрути і біни проєкту.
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

    var dispatcher = context.getBean(DispatcherServletRegistrationBean.class);
    log.info("DispatcherServlet registered automatically at '{}'", dispatcher.getPath());
    log.info("LocaleResolver: {}", context.getBean("localeResolver", LocaleResolver.class).getClass().getSimpleName());
    log.info("View resolvers: {}", context.getBeansOfType(ViewResolver.class).keySet());

    log.info("Request mappings:");
    context.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class)
        .getHandlerMethods().entrySet().stream()
        .sorted(Comparator.comparing(e -> e.getKey().toString()))
        .forEach(e -> log.info("  {} -> {}.{}()", e.getKey(),
            e.getValue().getBeanType().getSimpleName(), e.getValue().getMethod().getName()));

    log.info("Project beans in the Spring context:");
    Arrays.stream(context.getBeanDefinitionNames())
        .sorted()
        .forEach(name -> {
          Class<?> type = context.getType(name);
          if (type != null && type.getName().startsWith("sumdu.edu.ua")) {
            log.info("  {} -> {}", name, type.getName());
          }
        });
  }
}
