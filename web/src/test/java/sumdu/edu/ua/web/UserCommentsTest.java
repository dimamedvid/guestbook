package sumdu.edu.ua.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.service.BookService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;

/**
 * Лаб. 8: дані з БД через JPA, сторінка коментарів користувача, каскадне видалення, транзакції.
 * Схему і початкові дані створює Flyway (H2 у памʼяті, див. src/test/resources/config/application.yaml).
 */
/** Лаб. 9: сторінки доступні лише після входу, тому тести виконуються від імені адміністратора. */
@WithMockUser(username = "admin", roles = "ADMIN")
@SpringBootTest
@AutoConfigureMockMvc
class UserCommentsTest {

  @Autowired MockMvc mvc;
  @Autowired UserRepositoryPort users;
  @Autowired BookService bookService;
  @Autowired CommentService commentService;
  @Autowired UserService userService;

  private long userId(String name) {
    return users.findByUsername(name).orElseThrow().getId();
  }

  @Test
  void userCommentsPageShowsAllCommentsOfUser() throws Exception {
    long id = userId("dmytro");
    mvc.perform(get("/users/{id}/comments", id))
        .andExpect(status().isOk())
        .andExpect(view().name("user-comments"))
        .andExpect(model().attributeExists("comments", "username"))
        .andExpect(content().string(containsString("Коментарі користувача: dmytro")))
        .andExpect(content().string(containsString("Розділ про generics найкорисніший.")))
        .andExpect(content().string(containsString("Clean Code")))
        .andExpect(content().string(containsString("href=\"/books/")))
        // відгук іншого користувача сюди не потрапляє
        .andExpect(content().string(not(containsString("Дуже красива мова"))));
  }

  @Test
  void missingUserIs404() throws Exception {
    mvc.perform(get("/users/{id}/comments", 999999))
        .andExpect(status().isNotFound())
        .andExpect(view().name("error"));
  }

  @Test
  void usersPageListsSeedUsersWithCounts() throws Exception {
    mvc.perform(get("/users"))
        .andExpect(status().isOk())
        .andExpect(view().name("users"))
        .andExpect(content().string(containsString("admin")))
        .andExpect(content().string(containsString("olena")))
        .andExpect(content().string(containsString("/users/" + userId("olena") + "/comments")));
  }

  @Test
  @WithMockUser(username = "olena", roles = "USER")
  void commentIsWrittenAsLoggedInUserAndAppearsOnHerPage() throws Exception {
    String text = "Відгук через форму " + UUID.randomUUID().toString().substring(0, 6);
    // поле author у формі більше не потрібне: автора бере сервер з сесії
    mvc.perform(post("/books/2/comments").with(csrf()).param("author", "hacker").param("text", text))
        .andExpect(redirectedUrl("/books/2"))
        .andExpect(flash().attribute("flash", "flash.commentAdded"));

    long id = userId("olena");
    mvc.perform(get("/books/2"))
        .andExpect(content().string(containsString(text)))
        .andExpect(content().string(containsString("/users/" + id + "/comments")))
        .andExpect(content().string(containsString("Ви пишете як olena")));
    mvc.perform(get("/users/{id}/comments", id))
        .andExpect(content().string(containsString(text)))
        .andExpect(content().string(containsString("Лісова пісня")));
    assertThat(users.findByUsername("hacker")).isEmpty();
  }

  @Test
  void deletingBookRemovesItsCommentsButKeepsUser() throws Exception {
    Book book = bookService.add("Книга для видалення", "Автор", 2000);
    commentService.add(book.getId(), "olena", "скоро зникне");
    int before = commentService.getCommentsByUser(userId("olena")).size();

    mvc.perform(post("/books/{id}/delete", book.getId()).with(csrf()))
        .andExpect(redirectedUrl("/books"))
        .andExpect(flash().attribute("flash", "flash.bookDeleted"));

    mvc.perform(get("/books/{id}", book.getId())).andExpect(status().isNotFound());
    assertThat(commentService.getCommentsByUser(userId("olena"))).hasSize(before - 1);

    mvc.perform(delete("/api/books/{id}", book.getId()).with(csrf())).andExpect(status().isNotFound());
  }

  @Test
  void coreServicesAreTransactionalProxies() {
    // @Transactional (jakarta.transaction) на класах core: Spring створив проксі навколо бінів з ServiceConfig
    assertThat(AopUtils.isAopProxy(bookService)).isTrue();
    assertThat(AopUtils.isAopProxy(commentService)).isTrue();
    assertThat(AopUtils.isAopProxy(userService)).isTrue();
  }
}
