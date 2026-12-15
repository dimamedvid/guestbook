package sumdu.edu.ua.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.hamcrest.Matchers.containsString;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.service.CommentService;

/**
 * Повний ланцюжок зі справжнім CommentService і БД (H2 у памʼяті):
 * контролер -> аспекти AOP -> сервіс -> JPA, і відповідь GlobalApiExceptionHandler.
 * OutputCaptureExtension перехоплює консоль, щоб перевірити записи аспектів у лозі.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@WithMockUser(username = "dmytro", roles = "USER")
class CommentDeleteFlowTest {

  @Autowired MockMvc mvc;
  @Autowired CommentService commentService;

  @Test
  void validDeleteRemovesCommentAndAspectLogsIt(CapturedOutput output) throws Exception {
    var c = commentService.add(1, "dmytro", "Видалю за хвилину " + UUID.randomUUID());

    mvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "1").param("commentId", String.valueOf(c.getId()))
            .param("createdAt", c.getCreatedAt().toString()))
        .andExpect(redirectedUrl("/books/1"))
        .andExpect(flash().attribute("flash", "flash.commentDeleted"));

    assertThat(commentService.getCommentsByUser(c.getUserId())).noneMatch(x -> x.getId() == c.getId());
    assertThat(output).contains("Calling CommentService.delete(bookId=1, commentId=" + c.getId() + ")");
    assertThat(output).containsPattern("CommentService.delete\\(bookId=1, commentId=" + c.getId() + "\\) finished in \\d+ ms");
  }

  @Test
  void invalidIdsGive400AndAspectLogsFailure(CapturedOutput output) throws Exception {
    mvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "0").param("commentId", "-5").param("createdAt", "2026-12-14T10:00:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Некоректний ідентифікатор книги або коментаря"));
    assertThat(output).containsPattern("CommentService.delete\\(bookId=0, commentId=-5\\) failed in \\d+ ms");
  }

  @Test
  void oldCommentGives400() throws Exception {
    // відгук dmytro до «Кобзаря» з міграції V2 створено 02.11.2026 – давно більше 24 годин
    mvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "1").param("commentId", "1").param("createdAt", "2026-11-02T16:20:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Коментар створено більше ніж 24 години тому і не може бути видалений"));
  }

  @Test
  void fakeFreshDateForOldCommentStillGives400() throws Exception {
    String now = java.time.Instant.now().minus(Duration.ofMinutes(1)).toString();
    mvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "1").param("commentId", "1").param("createdAt", now))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Коментар створено більше ніж 24 години тому і не може бути видалений"));
  }

  @Test
  void missingCreatedAtGives400() throws Exception {
    mvc.perform(post("/comments/delete").with(csrf()).param("bookId", "1").param("commentId", "1"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Не вказано дату створення коментаря"));
  }

  @Test
  void missingBookGives404() throws Exception {
    mvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "999999").param("commentId", "1").param("createdAt", java.time.Instant.now().toString()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("Книгу з id=999999 не знайдено"));
  }

  @Test
  void bannedWordShowsErrorNextToCommentField() throws Exception {
    mvc.perform(post("/books/1/comments").with(csrf()).param("text", "Найкраще казино тут"))
        .andExpect(status().isOk())
        .andExpect(view().name("book-comments"))
        .andExpect(content().string(containsString("Відгук містить заборонене слово: казино")));
  }

  @Test
  void businessErrorOnHtmlPageRedirectsToErrorPage() throws Exception {
    // page=-1 порушує правило BookService -> ViewExceptionHandler робить redirect з повідомленням
    var result = mvc.perform(get("/books").param("page", "-1"))
        .andExpect(redirectedUrl("/error-page"))
        .andExpect(flash().attribute("status", 400))
        .andReturn();
    mvc.perform(get("/error-page").flashAttrs(result.getFlashMap()))
        .andExpect(status().isOk())
        .andExpect(view().name("error"))
        .andExpect(content().string(containsString("Неправильний запит")));
    mvc.perform(get("/error-page")).andExpect(redirectedUrl("/books"));
  }

  @Test
  void serviceIsProxiedByAspects() {
    assertThat(AopUtils.isAopProxy(commentService)).isTrue();
  }
}
