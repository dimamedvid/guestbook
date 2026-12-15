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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import sumdu.edu.ua.config.AppMailProperties;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.User;

/**
 * Формує HTML-лист через FreeMarker і надсилає його.
 * Спосіб надсилання (комплексна лабораторна, Mail-fix):
 *   1) Resend HTTP API – якщо задано RESEND_API_KEY (на Render SMTP-порти заблоковані);
 *   2) SMTP через JavaMailSender – якщо задано MAIL_USERNAME/MAIL_PASSWORD (локально, Gmail);
 *   3) інакше лист не надсилається (NOT_CONFIGURED), а застосунок працює далі.
 *
 * Помилка пошти не повинна ламати додавання книги: книга вже збережена,
 * тому sendNewBookEmail не кидає виняток, а повертає результат і пише його в лог.
 *
 * @PreAuthorize (лаб. 9): листи про нові книги і їх попередній перегляд – лише для ADMIN.
 * Лист підтвердження реєстрації надсилається гостю, тому на ньому анотації немає.
 */
@Service
public class MailService {
  private static final Logger log = LoggerFactory.getLogger(MailService.class);
  public static final String NEW_BOOK_SUBJECT = "Нова книга в каталозі";
  public static final String CONFIRM_SUBJECT = "Підтвердження реєстрації в каталозі книг";

  /** Результат надсилання – контролер показує користувачу відповідне повідомлення. */
  public enum Result { SENT, NOT_CONFIGURED, FAILED }

  private final JavaMailSender mailSender;
  private final ResendClient resend;
  private final EmailTemplateProcessor templates;
  private final AppMailProperties props;
  private final String from;

  public MailService(JavaMailSender mailSender, ResendClient resend, EmailTemplateProcessor templates,
                     AppMailProperties props, @Value("${spring.mail.username:}") String from) {
    this.mailSender = mailSender;
    this.resend = resend;
    this.templates = templates;
    this.props = props;
    this.from = from;
  }

  /** HTML листа про книгу (використовується і для надсилання, і для попереднього перегляду). */
  @PreAuthorize("hasRole('ADMIN')")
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

  @PreAuthorize("hasRole('ADMIN')")
  public Result sendNewBookEmail(Book book) {
    if (!configured() || isBlank(props.to())) {
      log.warn("Email not sent: mail is not configured (set RESEND_API_KEY and APP_MAIL_ADMIN, or MAIL_USERNAME and MAIL_PASSWORD)");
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

  /** Посилання з листа підтвердження: /confirm?code=... */
  public String confirmLink(String code) {
    return props.baseUrl() + "/confirm?code=" + code;
  }

  /** Лист з посиланням для підтвердження акаунта (email-підтвердження, лаб. 9). */
  public Result sendVerificationEmail(User user, String code) {
    if (!configured()) {
      log.warn("Confirmation email for '{}' not sent: mail is not configured", user.getUsername());
      return Result.NOT_CONFIGURED;
    }
    try {
      Map<String, Object> model = new HashMap<>();
      model.put("subject", CONFIRM_SUBJECT);
      model.put("username", user.getUsername());
      model.put("confirmUrl", confirmLink(code));
      model.put("logoUrl", props.logoUrl());
      sendHtml(user.getEmail(), CONFIRM_SUBJECT, templates.process("confirm_account.ftl", model));
      return Result.SENT;
    } catch (Exception e) {
      log.error("Failed to send confirmation email to {}: {}", user.getEmail(), e.getMessage(), e);
      return Result.FAILED;
    }
  }

  /** Чи налаштовано хоча б один спосіб надсилання. */
  public boolean configured() {
    return props.resend().configured() || !isBlank(from);
  }

  /** Назва способу надсилання для логів і StartupReport. */
  public String transport() {
    if (props.resend().configured()) {
      return "Resend HTTP API";
    }
    return isBlank(from) ? "none" : "SMTP " + from;
  }

  public void sendHtml(String to, String subject, String html) throws Exception {
    if (props.resend().configured()) {
      resend.send(props.resend().apiKey(), props.resend().from(), to, subject, html);
      return;
    }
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
