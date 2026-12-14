package sumdu.edu.ua.web.mail;

import jakarta.mail.internet.MimeMessage;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import sumdu.edu.ua.config.AppMailProperties;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;

/**
 * Формує HTML-лист через FreeMarker і надсилає його через SMTP (JavaMailSender).
 *
 * Помилка пошти не повинна ламати додавання книги: книга вже збережена,
 * тому sendNewBookEmail не кидає виняток, а повертає результат і пише його в лог.
 */
@Service
public class MailService {
  private static final Logger log = LoggerFactory.getLogger(MailService.class);
  public static final String NEW_BOOK_SUBJECT = "Нова книга в каталозі";

  /** Результат надсилання – контролер показує користувачу відповідне повідомлення. */
  public enum Result { SENT, NOT_CONFIGURED, FAILED }

  private final JavaMailSender mailSender;
  private final EmailTemplateProcessor templates;
  private final AppMailProperties props;
  private final String from;

  public MailService(JavaMailSender mailSender, EmailTemplateProcessor templates,
                     AppMailProperties props, @Value("${spring.mail.username:}") String from) {
    this.mailSender = mailSender;
    this.templates = templates;
    this.props = props;
    this.from = from;
  }

  /** HTML листа про книгу (використовується і для надсилання, і для попереднього перегляду). */
  public String renderNewBookEmail(Book book, List<Comment> comments) {
    Map<String, Object> model = new HashMap<>();
    model.put("subject", NEW_BOOK_SUBJECT);
    model.put("id", book.getId());
    model.put("title", book.getTitle());
    model.put("author", book.getAuthor());
    model.put("year", book.getPubYear());
    model.put("added", new Date());
    model.put("comments", comments.stream().map(c -> c.getAuthor() + ": " + c.getText()).toList());
    model.put("bookUrl", props.baseUrl() + "/books/" + book.getId());
    model.put("logoUrl", props.logoUrl());
    return templates.process("new_book.ftl", model);
  }

  public Result sendNewBookEmail(Book book) {
    if (isBlank(from) || isBlank(props.to())) {
      log.warn("Email not sent: SMTP is not configured (set MAIL_USERNAME and MAIL_PASSWORD)");
      return Result.NOT_CONFIGURED;
    }
    try {
      String html = renderNewBookEmail(book, List.of());
      sendHtml(props.to(), NEW_BOOK_SUBJECT, html);
      return Result.SENT;
    } catch (Exception e) {
      log.error("Failed to send email about book id={} to {}: {}", book.getId(), props.to(), e.getMessage(), e);
      return Result.FAILED;
    }
  }

  public void sendHtml(String to, String subject, String html) throws Exception {
    MimeMessage message = mailSender.createMimeMessage();
    MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
    helper.setTo(to);
    helper.setSubject(subject);
    helper.setText(html, true);
    // Gmail дозволяє надсилати лише від імені свого облікового запису
    helper.setFrom(from, "BookApp");
    mailSender.send(message);
    log.info("Email sent to {} with subject '{}'", to, subject);
  }

  public String recipient() {
    return props.to();
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
