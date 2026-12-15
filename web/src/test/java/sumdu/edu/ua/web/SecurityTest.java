package sumdu.edu.ua.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.web.mail.MailService;

/**
 * Лаб. 9: Spring Security.
 * Користувачі з міграцій: admin/admin123 (ADMIN), dmytro/user123 і olena/user123 (USER).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityTest {

  @Autowired MockMvc mvc;
  @Autowired UserRepositoryPort users;
  @Autowired PasswordEncoder encoder;
  @Autowired BookService bookService;
  @Autowired MailService mailService;
  @Autowired sumdu.edu.ua.core.service.CommentService commentService;

  // ---------- гість ----------

  @Test
  void guestIsRedirectedToLoginForPages() throws Exception {
    mvc.perform(get("/books")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    mvc.perform(get("/users/2/comments")).andExpect(redirectedUrlPattern("**/login"));
    mvc.perform(get("/books/add")).andExpect(redirectedUrlPattern("**/login"));
  }

  @Test
  void guestGets401FromApi() throws Exception {
    mvc.perform(get("/api/books"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string("WWW-Authenticate", containsString("Basic")))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.status").value(401));
    mvc.perform(get("/api/books").with(httpBasic("admin", "wrong"))).andExpect(status().isUnauthorized());
  }

  @Test
  void guestSeesLoginAndRegisterPages() throws Exception {
    mvc.perform(get("/login"))
        .andExpect(status().isOk())
        .andExpect(view().name("auth/login"))
        .andExpect(content().string(containsString("name=\"username\"")))
        .andExpect(content().string(containsString("name=\"password\"")))
        .andExpect(content().string(containsString("name=\"_csrf\"")));
    mvc.perform(get("/register")).andExpect(status().isOk()).andExpect(view().name("auth/register"));
  }

  // ---------- вхід і вихід ----------

  @Test
  void loginRedirectsToBooksAndLogoutToLoginPage() throws Exception {
    mvc.perform(formLogin("/login").user("admin").password("admin123"))
        .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"))
        .andExpect(redirectedUrl("/books"));
    mvc.perform(formLogin("/login").user("dmytro").password("user123"))
        .andExpect(authenticated().withRoles("USER"));
    mvc.perform(formLogin("/login").user("admin").password("bad"))
        .andExpect(unauthenticated())
        .andExpect(redirectedUrl("/login?error"));
    mvc.perform(logout()).andExpect(redirectedUrl("/login?logout"));
  }

  @Test
  void commentDeleteWorksFromPostmanWithBasicAuthWithoutCsrf() throws Exception {
    mvc.perform(post("/comments/delete").with(httpBasic("dmytro", "user123"))
            .param("bookId", "1").param("commentId", "1").param("createdAt", "2026-11-02T16:20:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Коментар створено більше ніж 24 години тому і не може бути видалений"));
    // без логіна – 401, а не redirect на форму входу (Postman не вміє форми)
    mvc.perform(post("/comments/delete").header("Authorization", "Basic " +
            java.util.Base64.getEncoder().encodeToString("dmytro:wrong".getBytes())).param("bookId", "1"))
        .andExpect(status().isUnauthorized());
    // сесійний запит без CSRF-токена, як і раніше, відхиляється
    mvc.perform(post("/comments/delete").with(org.springframework.security.test.web.servlet.request
            .SecurityMockMvcRequestPostProcessors.user("dmytro").roles("USER")).param("bookId", "1"))
        .andExpect(status().isForbidden());
  }

  @Test
  void loginFormWithoutCsrfTokenIsRejected() throws Exception {
    mvc.perform(post("/login").param("username", "admin").param("password", "admin123"))
        .andExpect(status().isForbidden());
  }

  @Test
  void passwordsAreStoredAsBcrypt() {
    var c = users.findCredentials("admin").orElseThrow();
    assertThat(c.passwordHash()).startsWith("$2a$10$");
    assertThat(encoder.matches("admin123", c.passwordHash())).isTrue();
  }

  // ---------- реєстрація і підтвердження ----------

  @Test
  void registerConfirmAndLogin() throws Exception {
    String name = "user" + UUID.randomUUID().toString().substring(0, 6);
    var result = mvc.perform(post("/register").with(csrf())
            .param("username", name).param("email", name + "@test.local")
            .param("password", "secret1").param("confirmPassword", "secret1"))
        .andExpect(status().isOk())
        .andExpect(view().name("auth/register-success"))
        .andExpect(model().attribute("mailSent", false))
        .andExpect(model().attributeExists("devConfirmLink"))
        .andReturn();

    var creds = users.findCredentials(name).orElseThrow();
    assertThat(creds.role()).isEqualTo("USER");
    assertThat(creds.verified()).isFalse();
    assertThat(creds.passwordHash()).isNotEqualTo("secret1").startsWith("$2a$");

    // до підтвердження увійти не можна
    mvc.perform(formLogin("/login").user(name).password("secret1"))
        .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?disabled"));

    String link = (String) result.getModelAndView().getModel().get("devConfirmLink");
    String code = link.substring(link.indexOf("code=") + 5);
    mvc.perform(get("/confirm").param("code", code))
        .andExpect(model().attribute("confirmed", true));
    mvc.perform(get("/confirm").param("code", code))
        .andExpect(model().attribute("confirmed", false)); // код одноразовий

    mvc.perform(formLogin("/login").user(name).password("secret1"))
        .andExpect(authenticated().withRoles("USER")).andExpect(redirectedUrl("/books"));
  }

  @Test
  void registerValidatesFields() throws Exception {
    mvc.perform(post("/register").with(csrf())
            .param("username", "a b").param("email", "bad").param("password", "123").param("confirmPassword", "321"))
        .andExpect(view().name("auth/register"))
        .andExpect(model().attributeHasFieldErrors("registerForm", "username", "email", "password", "confirmPasswordValid"));
    mvc.perform(post("/register").with(csrf())
            .param("username", "admin").param("email", "new@test.local")
            .param("password", "secret1").param("confirmPassword", "secret1"))
        .andExpect(view().name("auth/register"))
        .andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "register.error.taken.username"));
  }

  // ---------- USER ----------

  @Test
  @WithMockUser(username = "dmytro", roles = "USER")
  void userCanBrowseButNotManageBooks() throws Exception {
    mvc.perform(get("/books")).andExpect(status().isOk())
        .andExpect(content().string(not(containsString("href=\"/books/add\""))))  // кнопку приховано
        .andExpect(content().string(containsString("dmytro")))                    // principal.name у шапці
        .andExpect(content().string(containsString("action=\"/logout\"")));
    mvc.perform(get("/books/1")).andExpect(status().isOk())
        .andExpect(content().string(not(containsString("/books/1/delete"))));
    mvc.perform(get("/api/books")).andExpect(status().isOk());

    mvc.perform(get("/books/add"))
        .andExpect(status().isForbidden())
        .andExpect(forwardedUrl("/403"));
    mvc.perform(post("/books/add").with(csrf()).param("title", "x").param("author", "y").param("pubYear", "2000"))
        .andExpect(status().isForbidden());
    mvc.perform(post("/books/1/delete").with(csrf())).andExpect(status().isForbidden());
    mvc.perform(get("/books/1/edit")).andExpect(status().isForbidden());
    mvc.perform(post("/books/1/edit").with(csrf()).param("title", "x").param("author", "y").param("pubYear", "2000"))
        .andExpect(status().isForbidden());
    mvc.perform(get("/h2-console")).andExpect(status().isForbidden());
  }

  @Test
  void userGets403FromAdminApi() throws Exception {
    mvc.perform(delete("/api/books/1").with(httpBasic("dmytro", "user123")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403));
    mvc.perform(get("/api/books/1").with(httpBasic("dmytro", "user123"))).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(username = "olena", roles = "USER")
  void userCannotDeleteSomeoneElsesComment() throws Exception {
    // свіжий відгук dmytro; olena намагається його видалити
    var c = commentService.add(1, "dmytro", "Відгук dmytro " + UUID.randomUUID());
    mvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "1").param("commentId", String.valueOf(c.getId()))
            .param("createdAt", c.getCreatedAt().toString()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.error").value("Видалити коментар може лише його автор або адміністратор"));
  }

  @Test
  @WithMockUser(username = "dmytro", roles = "USER")
  void methodSecurityProtectsServicesEvenWithoutUrlRules() {
    // @RolesAllowed у core і @PreAuthorize у web
    assertThatThrownBy(() -> bookService.add("t", "a", 2000)).isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> bookService.delete(1)).isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> mailService.sendNewBookEmail(bookService.get(1))).isInstanceOf(AccessDeniedException.class);
  }

  // ---------- ADMIN ----------

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void adminSeesAdminButtonsAndCanManageBooks() throws Exception {
    mvc.perform(get("/books"))
        .andExpect(content().string(containsString("href=\"/books/add\"")));
    mvc.perform(get("/books/1"))
        .andExpect(content().string(containsString("/books/1/delete")));
    mvc.perform(get("/books/add")).andExpect(status().isOk());
    mvc.perform(post("/books/add").with(csrf()).param("title", "Адмінська книга").param("author", "A").param("pubYear", "2001"))
        .andExpect(redirectedUrl("/books"));
  }

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void adminEditsBook() throws Exception {
    long id = bookService.add("Чернетка", "Автор", 1999).getId();
    mvc.perform(get("/books/{id}/edit", id))
        .andExpect(status().isOk())
        .andExpect(view().name("book-form"))
        .andExpect(content().string(containsString("value=\"Чернетка\"")))
        .andExpect(content().string(containsString("/books/" + id + "/edit")));
    mvc.perform(post("/books/{id}/edit", id).with(csrf()).param("title", "Чистовик").param("author", "Автор").param("pubYear", "2000"))
        .andExpect(redirectedUrl("/books/" + id))
        .andExpect(flash().attribute("flash", "flash.bookUpdated"));
    assertThat(bookService.get(id).getTitle()).isEqualTo("Чистовик");
    mvc.perform(post("/books/{id}/edit", id).with(csrf()).param("title", " ").param("author", "A").param("pubYear", "2000"))
        .andExpect(view().name("book-form"))
        .andExpect(model().attributeHasFieldErrors("bookForm", "title"));
  }

  @Test
  void adminCanUseApiWithBasicAuth() throws Exception {
    mvc.perform(post("/api/books").with(httpBasic("admin", "admin123"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"API book\",\"author\":\"Admin\",\"pubYear\":2020}"))
        .andExpect(status().isCreated());
  }

  // ---------- Actuator (комплексна лабораторна) ----------

  @Test
  void actuatorHealthAndInfoArePublicMetricsOnlyForAdmin() throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"))
        .andExpect(jsonPath("$.components").doesNotExist());   // show-details: never
    mvc.perform(get("/actuator/info"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.app.name").value("Каталог книг (BookApp)"));
    mvc.perform(get("/actuator/metrics")).andExpect(status().is3xxRedirection());
    mvc.perform(get("/actuator/metrics").with(httpBasic("dmytro", "user123"))).andExpect(status().isForbidden());
    mvc.perform(get("/actuator/metrics/http.server.requests").with(httpBasic("admin", "admin123")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("http.server.requests"));
    mvc.perform(get("/actuator/env").with(httpBasic("admin", "admin123"))).andExpect(status().isNotFound());
  }

  // ---------- сторінки помилок ----------

  @Test
  @WithMockUser(username = "dmytro", roles = "USER")
  void errorPages() throws Exception {
    mvc.perform(get("/403")).andExpect(status().isForbidden()).andExpect(content().string(containsString("Доступ заборонено")));
    mvc.perform(get("/404")).andExpect(status().isNotFound()).andExpect(content().string(containsString("Сторінку не знайдено")));
  }
}
