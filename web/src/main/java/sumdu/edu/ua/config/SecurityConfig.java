package sumdu.edu.ua.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import sumdu.edu.ua.web.security.JsonSecurityErrors;
import sumdu.edu.ua.web.security.LoggingAccessDeniedHandler;

import java.util.Map;

/**
 * Налаштування Spring Security.
 *
 * Два ланцюжки фільтрів:
 *  1) /api/** – REST API: HTTP Basic (зручно для Postman), без сесії і без CSRF;
 *     гість отримує 401 JSON, користувач без потрібної ролі – 403 JSON;
 *  2) усе інше – HTML-сторінки: форма входу /login, сесія, CSRF-токен у формах,
 *     гість перенаправляється на /login, порушення прав – сторінка /403.
 *     Додатково приймається HTTP Basic (для перевірки POST /comments/delete з Postman, лаб. 10).
 *
 * Ролі: ADMIN – повний доступ; USER – перегляд книг і відгуків, свої відгуки;
 * гість – лише вхід, реєстрація і підтвердження акаунта.
 *
 * @EnableMethodSecurity: другий рубіж – @PreAuthorize на сервісах web
 * і @RolesAllowed (jsr250Enabled) на сервісах core.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(jsr250Enabled = true)
public class SecurityConfig {

  private static final String ADMIN = "ADMIN";
  private static final String USER = "USER";

  /** Паролі зберігаються як BCrypt-хеш (сіль усередині хеша, 2^10 раундів). */
  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  @Order(1)
  public SecurityFilterChain apiSecurity(HttpSecurity http, JsonSecurityErrors json) throws Exception {
    http.securityMatcher("/api/**")
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole(USER, ADMIN)
            .requestMatchers(HttpMethod.POST, "/api/comments").hasAnyRole(USER, ADMIN)
            .requestMatchers(HttpMethod.DELETE, "/api/books/*/comments/*").hasAnyRole(USER, ADMIN)
            .requestMatchers("/api/**").hasRole(ADMIN))
        .httpBasic(basic -> basic.authenticationEntryPoint(json))
        .exceptionHandling(e -> e.authenticationEntryPoint(json).accessDeniedHandler(json))
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        // API без сесії і без cookie, тому CSRF-атака неможлива; токен не потрібен
        .csrf(csrf -> csrf.disable());
    return http.build();
  }

  @Bean
  @Order(2)
  public SecurityFilterChain webSecurity(HttpSecurity http, LoggingAccessDeniedHandler accessDenied) throws Exception {
    http.authorizeHttpRequests(auth -> auth
            // статичні ресурси і сторінки для гостей
            .requestMatchers("/css/**", "/js/**", "/images/**", "/img/**", "/favicon.ico").permitAll()
            .requestMatchers("/login", "/register", "/confirm").permitAll()
            .requestMatchers("/403", "/404", "/error", "/error-page").permitAll()
            // Actuator: стан і інформація відкриті (health-check Render), метрики – лише ADMIN
            .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
            .requestMatchers("/actuator/**").hasRole(ADMIN)
            // адміністрування
            .requestMatchers("/h2-console/**", "/mail/**").hasRole(ADMIN)
            .requestMatchers(HttpMethod.GET, "/books/add", "/books/*/edit").hasRole(ADMIN)
            // відгуки: писати і видаляти свої може USER, будь-які – ADMIN (правило автора перевіряє core)
            .requestMatchers(HttpMethod.POST, "/books/*/comments", "/comments/delete").hasAnyRole(USER, ADMIN)
            // перегляд каталогу
            .requestMatchers(HttpMethod.GET, "/books/**", "/users/**").hasAnyRole(USER, ADMIN)
            // решта дій з книгами (POST /books/add, /books/{id}/edit, /books/{id}/delete) – лише ADMIN
            .requestMatchers("/books/**").hasRole(ADMIN)
            .anyRequest().authenticated())
        .formLogin(form -> form
            .loginPage("/login")              // своя сторінка templates/auth/login.html
            .loginProcessingUrl("/login")     // POST з полями username і password обробляє Spring Security
            .defaultSuccessUrl("/books", true)
            .failureHandler(loginFailures())
            .permitAll())
        .logout(logout -> logout
            .logoutUrl("/logout")
            .logoutSuccessUrl("/login?logout")
            .permitAll())
        // гість на сторінці завжди йде на форму входу (навіть якщо ввімкнено httpBasic);
        // неправильний логін/пароль у заголовку Basic, як і раніше, дає 401
        .exceptionHandling(e -> e
            .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login"))
            .accessDeniedHandler(accessDenied))
        // HTTP Basic і для сторінок: так POST /comments/delete можна перевірити з Postman (лаб. 10)
        .httpBasic(basic -> { })
        // CSRF-токен не потрібен: H2 Console (працює у фреймах) і запити з заголовком Authorization: Basic –
        // браузер сам такий заголовок не додає, тому підробити запит з чужого сайту не вийде
        .csrf(csrf -> csrf.ignoringRequestMatchers(
            new AntPathRequestMatcher("/h2-console/**"),
            request -> {
              String auth = request.getHeader("Authorization");
              return auth != null && auth.startsWith("Basic ");
            }))
        .headers(h -> h.frameOptions(f -> f.sameOrigin()));
    return http.build();
  }

  /** Неправильний пароль – /login?error; непідтверджений акаунт – /login?disabled. */
  private ExceptionMappingAuthenticationFailureHandler loginFailures() {
    var handler = new ExceptionMappingAuthenticationFailureHandler();
    handler.setDefaultFailureUrl("/login?error");
    handler.setExceptionMappings(Map.of(DisabledException.class.getName(), "/login?disabled"));
    return handler;
  }
}
