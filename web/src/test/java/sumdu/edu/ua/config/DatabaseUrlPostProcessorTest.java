package sumdu.edu.ua.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Перетворення URL бази з формату Render у JDBC-формат. */
class DatabaseUrlPostProcessorTest {

  @Test
  void internalRenderUrlBecomesJdbcWithPortAndCredentials() {
    Map<String, Object> r = DatabaseUrlPostProcessor.convert(
        "postgresql://mpf_user:s3cr%40t@dpg-abc123-a/mpf_labs", "sa", "");
    assertThat(r).containsEntry("spring.datasource.url", "jdbc:postgresql://dpg-abc123-a:5432/mpf_labs")
        .containsEntry("spring.datasource.username", "mpf_user")
        .containsEntry("spring.datasource.password", "s3cr@t");
  }

  @Test
  void externalRenderUrlRequiresSsl() {
    Map<String, Object> r = DatabaseUrlPostProcessor.convert(
        "postgresql://u:p@dpg-abc123-a.frankfurt-postgres.render.com:5432/mpf_labs", null, null);
    assertThat(r.get("spring.datasource.url"))
        .isEqualTo("jdbc:postgresql://dpg-abc123-a.frankfurt-postgres.render.com:5432/mpf_labs?sslmode=require");
  }

  @Test
  void explicitCredentialsWin() {
    Map<String, Object> r = DatabaseUrlPostProcessor.convert(
        "postgres://u:p@host:6543/db", "real_user", "real_pass");
    assertThat(r).containsEntry("spring.datasource.url", "jdbc:postgresql://host:6543/db")
        .doesNotContainKeys("spring.datasource.username", "spring.datasource.password");
  }

  @Test
  void jdbcAndH2UrlsAreNotTouched() {
    assertThat(DatabaseUrlPostProcessor.convert("jdbc:postgresql://host:5432/db", "u", "p")).isEmpty();
    assertThat(DatabaseUrlPostProcessor.convert("jdbc:h2:file:./data/bookapp", "sa", "")).isEmpty();
    assertThat(DatabaseUrlPostProcessor.convert(null, null, null)).isEmpty();
  }
}
