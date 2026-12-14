package sumdu.edu.ua.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Перевірка листів: замість Gmail піднімається вбудований SMTP-сервер GreenMail.
 * Книга додається через форму /books/add, лист реально надсилається, тест його отримує
 * і перевіряє HTML, згенерований FreeMarker.
 */
/** Лаб. 9: сторінки доступні лише після входу, тому тести виконуються від імені адміністратора. */
@WithMockUser(username = "admin", roles = "ADMIN")
@SpringBootTest(properties = {
    "spring.mail.host=localhost",
    "spring.mail.port=3025",
    "spring.mail.username=bookapp@test.local",
    "spring.mail.password=secret",
    "spring.mail.properties.mail.smtp.starttls.enable=false",
    "app.mail.to=admin@test.local"
})
@AutoConfigureMockMvc
class MailTest {

  @RegisterExtension
  static GreenMailExtension smtp = new GreenMailExtension(ServerSetupTest.SMTP)
      .withConfiguration(GreenMailConfiguration.aConfig().withUser("bookapp@test.local", "secret"));

  @Autowired MockMvc mvc;

  @Test
  void addingOldBookSendsHtmlEmailWithRareBlock() throws Exception {
    String title = "Енеїда " + UUID.randomUUID().toString().substring(0, 6);
    addBook(title, "Іван Котляревський", "1798")
        .andExpect(flash().attribute("flashMail", "flash.mailSent"));

    MimeMessage mail = receiveOne();
    assertThat(mail.getSubject()).isEqualTo("Нова книга в каталозі");
    assertThat(mail.getAllRecipients()[0]).hasToString("admin@test.local");

    String html = htmlOf(mail);
    assertThat(html)
        .contains("Нова книга додана до каталогу")
        .contains("Назва: <b>" + title + "</b>")
        .contains("Автор: <b>Іван Котляревський</b>")
        .contains("Рік видання: <b>1798</b>")                        // ?c – без пробілу "1 798"
        .contains("Раритетне видання!")                               // <#if year < 2000>
        .contains("raw.githubusercontent.com/dimamedvid/guestbook")  // логотип
        .contains("BookApp</b> ©")                                    // кастомний футер
        .containsPattern("Дата додавання: \\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}");
  }

  @Test
  void newBookHasNoRareBlock() throws Exception {
    addBook("Сучасна книга " + UUID.randomUUID().toString().substring(0, 6), "Автор", "2021");
    assertThat(htmlOf(receiveOne())).doesNotContain("Раритетне видання");
  }

  @Test
  void htmlInDataIsEscaped() throws Exception {
    addBook("<script>alert(1)</script>", "Автор", "2020");
    assertThat(htmlOf(receiveOne()))
        .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
        .doesNotContain("<script>");
  }

  @Test
  void smtpFailureDoesNotBreakAddingBook() throws Exception {
    smtp.stop(); // SMTP-сервер недоступний
    String title = "Без листа " + UUID.randomUUID().toString().substring(0, 6);
    addBook(title, "Автор", "2020")
        .andExpect(flash().attribute("flashMail", "flash.mailFailed"));
    // книга все одно збережена
    mvc.perform(get("/books").param("q", title))
        .andExpect(content().string(org.hamcrest.Matchers.containsString(title)));
  }

  @Test
  void previewShowsSameEmailInBrowser() throws Exception {
    mvc.perform(get("/mail/preview/1"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Кобзар")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Раритетне видання!")));
  }

  private org.springframework.test.web.servlet.ResultActions addBook(String title, String author, String year)
      throws Exception {
    return mvc.perform(post("/books/add").with(csrf()).param("title", title).param("author", author).param("pubYear", year))
        .andExpect(redirectedUrl("/books"));
  }

  private MimeMessage receiveOne() {
    assertThat(smtp.waitForIncomingEmail(5000, 1)).isTrue();
    MimeMessage[] messages = smtp.getReceivedMessages();
    return messages[messages.length - 1];
  }

  /** Дістає text/html частину з multipart-листа. */
  private static String htmlOf(Part part) throws Exception {
    if (part.isMimeType("text/html")) {
      return (String) part.getContent();
    }
    if (part.getContent() instanceof Multipart mp) {
      for (int i = 0; i < mp.getCount(); i++) {
        BodyPart bp = mp.getBodyPart(i);
        String html = htmlOf(bp);
        if (html != null) {
          return html;
        }
      }
    }
    return null;
  }
}
