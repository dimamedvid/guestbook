package sumdu.edu.ua.persistence;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Головний клас застосунку лежить у пакеті sumdu.edu.ua.web, а Spring Boot за замовчуванням
 * шукає сутності і репозиторії лише в пакеті головного класу. Тому явно вказуємо пакети persistence.
 */
@Configuration
@EntityScan(basePackages = "sumdu.edu.ua.persistence.entity")
@EnableJpaRepositories(basePackages = "sumdu.edu.ua.persistence.repository")
public class JpaConfig {
}
