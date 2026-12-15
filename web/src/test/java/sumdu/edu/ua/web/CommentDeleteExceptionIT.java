package sumdu.edu.ua.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.exception.BookNotFoundException;
import sumdu.edu.ua.core.exception.CommentTooOldException;
import sumdu.edu.ua.core.exception.InvalidCommentDeleteException;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.AppInit;

/**
 * Інтеграційний тест web-рівня: справжні контролер, Spring Security і GlobalApiExceptionHandler,
 * а CommentService замінено моком (@MockBean). Так перевіряється саме перетворення
 * винятків з core на HTTP-відповіді, без БД.
 */
@SpringBootTest(classes = AppInit.class)
@AutoConfigureMockMvc
@WithMockUser(username = "dmytro", roles = "USER")
class CommentDeleteExceptionIT {

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private CommentService commentService;

  @Test
  void tooOldCommentReturns400WithErrorJson() throws Exception {
    doThrow(new CommentTooOldException("Коментар створено більше ніж 24 години тому і не може бути видалений"))
        .when(commentService).delete(eq(1L), eq(2L), any(Instant.class));

    mockMvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "1")
            .param("commentId", "2")
            .param("createdAt", "2024-01-01T00:00:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error")
            .value("Коментар створено більше ніж 24 години тому і не може бути видалений"));

    verify(commentService).delete(1L, 2L, Instant.parse("2024-01-01T00:00:00Z"));
  }

  @Test
  void invalidIdsReturn400() throws Exception {
    doThrow(new InvalidCommentDeleteException("Некоректний ідентифікатор книги або коментаря"))
        .when(commentService).delete(eq(-1L), eq(0L), any());

    mockMvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "-1").param("commentId", "0").param("createdAt", "2026-12-14T10:00:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Некоректний ідентифікатор книги або коментаря"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.path").value("/comments/delete"));
  }

  @Test
  void missingBookReturns404() throws Exception {
    doThrow(new BookNotFoundException(42)).when(commentService).delete(eq(42L), eq(1L), any());

    mockMvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "42").param("commentId", "1").param("createdAt", "2026-12-14T10:00:00Z"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("Книгу з id=42 не знайдено"));
  }

  @Test
  void successRedirectsToBookPage() throws Exception {
    mockMvc.perform(post("/comments/delete").with(csrf())
            .param("bookId", "3").param("commentId", "7").param("createdAt", "2026-12-14T10:00:00Z"))
        .andExpect(redirectedUrl("/books/3"));
    verify(commentService).delete(3L, 7L, Instant.parse("2026-12-14T10:00:00Z"));
  }

  @Test
  void wrongParametersAreRejectedBySpringWithJson() throws Exception {
    mockMvc.perform(post("/comments/delete").with(csrf()).param("bookId", "abc").param("commentId", "1"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Некоректне значення параметра bookId"));
    mockMvc.perform(post("/comments/delete").with(csrf()).param("commentId", "1"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Не вказано параметр bookId"));
  }
}
