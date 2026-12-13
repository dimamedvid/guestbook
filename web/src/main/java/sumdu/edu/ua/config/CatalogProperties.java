package sumdu.edu.ua.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Власні параметри застосунку з application.yaml (префікс "catalog").
 * Spring створює з них бін і перевіряє типи під час старту.
 *
 * @param title            заголовок сторінки каталогу
 * @param defaultPageSize  кількість книг на сторінці за замовчуванням
 * @param commentsPageSize скільки відгуків показувати на сторінці книги
 */
@ConfigurationProperties(prefix = "catalog")
public record CatalogProperties(
    @DefaultValue("Каталог книг") String title,
    @DefaultValue("10") int defaultPageSize,
    @DefaultValue("50") int commentsPageSize) {
}
