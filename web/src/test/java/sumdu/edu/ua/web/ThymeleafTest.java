package sumdu.edu.ua.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Перевірка Spring MVC + Thymeleaf: контролер повертає ім'я шаблону, дані йдуть через Model,
 * Thymeleaf генерує HTML; форма прив'язана до об'єкта; умовні елементи; фрагменти; локалізація.
 */
/** Лаб. 9: сторінки доступні лише після входу, тому тести виконуються від імені адміністратора. */
@WithMockUser(username = "admin", roles = "ADMIN")
@SpringBootTest
@AutoConfigureMockMvc
class ThymeleafTest {

  @Autowired MockMvc mvc;

  @Test
  void booksPageRendersListFromModel() throws Exception {
    mvc.perform(get("/books"))
        .andExpect(status().isOk())
        .andExpect(view().name("books"))
        .andExpect(model().attributeExists("result"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
        .andExpect(content().string(containsString("<h1>Каталог книг</h1>")))      // th:text="#{title.books}"
        .andExpect(content().string(containsString("Clean Code")))                  // th:each
        .andExpect(content().string(containsString("class=\"site-header\"")))       // фрагмент header
        .andExpect(content().string(not(containsString("Немає книг"))));            // th:unless
  }

  @Test
  void emptyResultShowsNoBooksMessage() throws Exception {
    mvc.perform(get("/books").param("q", "немає-такої-книги"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Немає книг")))                  // th:if
        .andExpect(content().string(not(containsString("<ul class=\"books\""))));
  }

  @Test
  void formIsBoundToBookForm() throws Exception {
    mvc.perform(get("/books/add"))
        .andExpect(status().isOk())
        .andExpect(view().name("book-form"))
        .andExpect(model().attributeExists("bookForm"))
        .andExpect(content().string(containsString("name=\"title\"")))              // th:field="*{title}"
        .andExpect(content().string(containsString("name=\"pubYear\"")));
  }

  @Test
  void submittingFormAddsBookAndRedirects() throws Exception {
    String title = "Тестова книга " + UUID.randomUUID().toString().substring(0, 8);
    mvc.perform(post("/books/add").with(csrf()).param("title", title).param("author", "Автор").param("pubYear", "2020"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/books"))
        .andExpect(flash().attribute("flash", "flash.bookAdded"))
        // без MAIL_USERNAME лист не надсилається, але книга зберігається
        .andExpect(flash().attribute("flashMail", "flash.mailNotConfigured"));

    mvc.perform(get("/books").param("q", title))
        .andExpect(content().string(containsString(title)));
  }

  @Test
  void invalidFormShowsErrorsNextToFields() throws Exception {
    mvc.perform(post("/books/add").with(csrf()).param("title", " ").param("author", "").param("pubYear", "abc"))
        .andExpect(status().isOk())
        .andExpect(view().name("book-form"))
        .andExpect(model().attributeHasFieldErrors("bookForm", "title", "author", "pubYear"))
        .andExpect(content().string(containsString("Поле обовʼязкове")))
        .andExpect(content().string(containsString("Введіть число")));
  }

  @Test
  void ukrainianIsDefault() throws Exception {
    mvc.perform(get("/books"))
        .andExpect(content().string(containsString("Додати книгу")))
        .andExpect(content().string(containsString("lang=\"uk\"")));
  }

  @Test
  void langParameterSwitchesLanguageAndIsRememberedInCookie() throws Exception {
    MvcResult en = mvc.perform(get("/books").param("lang", "en"))
        .andExpect(content().string(containsString("<h1>Book catalog</h1>")))
        .andExpect(cookie().value("lang", "en"))
        .andReturn();
    // наступний запит без параметра, але з cookie – мова та сама
    mvc.perform(get("/books/add").cookie(new Cookie("lang", en.getResponse().getCookie("lang").getValue())))
        .andExpect(content().string(containsString("<h1>New book</h1>")));

    mvc.perform(get("/books").param("lang", "fr"))
        .andExpect(content().string(containsString("<h1>Catalogue de livres</h1>")));
  }

  @Test
  void browserLanguageIsUsedWithoutCookie() throws Exception {
    mvc.perform(get("/books").header(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9"))
        .andExpect(content().string(containsString("<h1>Book catalog</h1>")));
    // непідтримувана мова браузера – українська
    mvc.perform(get("/books").header(HttpHeaders.ACCEPT_LANGUAGE, "de-DE"))
        .andExpect(content().string(containsString("<h1>Каталог книг</h1>")));
  }

  @Test
  void bookPageAddAndDeleteComment() throws Exception {
    mvc.perform(get("/books/1"))
        .andExpect(status().isOk())
        .andExpect(view().name("book-comments"))
        .andExpect(model().attributeExists("book", "comments", "commentForm"));

    String text = "Відгук " + UUID.randomUUID().toString().substring(0, 8);
    mvc.perform(post("/books/1/comments").with(csrf()).param("author", "Тест").param("text", text))
        .andExpect(redirectedUrl("/books/1"))
        .andExpect(flash().attribute("flash", "flash.commentAdded"));

    String html = mvc.perform(get("/books/1")).andReturn().getResponse().getContentAsString();
    org.assertj.core.api.Assertions.assertThat(html).contains(text);
    // форма видалення йде одразу після тексту відгуку: беремо з неї commentId і createdAt
    String after = html.substring(html.indexOf(text));
    org.assertj.core.api.Assertions.assertThat(after).contains("action=\"/comments/delete\"");
    String commentId = after.replaceAll("(?s)^.*?name=\"commentId\" value=\"(\\d+)\".*$", "$1");
    String createdAt = after.replaceAll("(?s)^.*?name=\"createdAt\" value=\"([^\"]+)\".*$", "$1");

    mvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "1").param("commentId", commentId).param("createdAt", createdAt))
        .andExpect(redirectedUrl("/books/1"))
        .andExpect(flash().attribute("flash", "flash.commentDeleted"));
    org.assertj.core.api.Assertions.assertThat(
        mvc.perform(get("/books/1")).andReturn().getResponse().getContentAsString()).doesNotContain(text);
  }

  @Test
  void invalidCommentShowsFieldErrors() throws Exception {
    mvc.perform(post("/books/1/comments").with(csrf()).param("author", "").param("text", ""))
        .andExpect(status().isOk())
        .andExpect(view().name("book-comments"))
        .andExpect(model().attributeHasFieldErrors("commentForm", "text"));
  }

  @Test
  void htmlErrorsUseErrorTemplate() throws Exception {
    mvc.perform(get("/books/999999"))
        .andExpect(status().isNotFound())
        .andExpect(view().name("error"))
        .andExpect(content().string(containsString("Сторінку не знайдено")));
    mvc.perform(get("/books/abc"))
        .andExpect(status().isBadRequest())
        .andExpect(view().name("error"));
  }

  @Test
  void rootRedirectsToBooks() throws Exception {
    mvc.perform(get("/")).andExpect(redirectedUrl("/books"));
  }

  @Test
  void restApiStillReturnsJson() throws Exception {
    mvc.perform(get("/api/books").param("size", "3"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.items.length()").value(3));
    mvc.perform(get("/api/books/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404));
  }
}
