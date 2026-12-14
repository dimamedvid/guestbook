package sumdu.edu.ua.web.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sumdu.edu.ua.core.exception.ConflictException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.UserService;
import sumdu.edu.ua.web.form.RegisterForm;
import sumdu.edu.ua.web.mail.MailService;

/**
 * Вхід, реєстрація і підтвердження акаунта.
 *   GET  /login                 auth/login.html          форма входу (POST /login обробляє Spring Security)
 *   GET  /register              auth/register.html       форма реєстрації
 *   POST /register              auth/register-success    новий користувач з роллю USER + лист з посиланням
 *   GET  /confirm?code=...      auth/confirm.html        підтвердження акаунта
 */
@Controller
public class AuthController {
  private static final Logger audit = LoggerFactory.getLogger("security.audit");

  private final UserService users;
  private final MailService mail;
  private final boolean showLinkWithoutMail;

  public AuthController(UserService users, MailService mail,
                        @Value("${app.registration.show-link-when-mail-unavailable:false}") boolean showLinkWithoutMail) {
    this.users = users;
    this.mail = mail;
    this.showLinkWithoutMail = showLinkWithoutMail;
  }

  @GetMapping("/login")
  public String login(Authentication auth) {
    // хто вже увійшов, тому форма входу не потрібна
    return isLoggedIn(auth) ? "redirect:/books" : "auth/login";
  }

  @GetMapping("/register")
  public String registerForm(Model model, Authentication auth) {
    if (isLoggedIn(auth)) {
      return "redirect:/books";
    }
    model.addAttribute("registerForm", new RegisterForm());
    return "auth/register";
  }

  @PostMapping("/register")
  public String register(@Valid @ModelAttribute("registerForm") RegisterForm form, BindingResult errors, Model model) {
    if (errors.hasErrors()) {
      return "auth/register";
    }
    try {
      var reg = users.register(form.getUsername(), form.getEmail(), form.getPassword());
      audit.info("REGISTER user={} email={}", reg.user().getUsername(), reg.user().getEmail());

      var result = mail.sendVerificationEmail(reg.user(), reg.verificationCode());
      model.addAttribute("username", reg.user().getUsername());
      model.addAttribute("email", reg.user().getEmail());
      model.addAttribute("mailSent", result == MailService.Result.SENT);
      if (result != MailService.Result.SENT && showLinkWithoutMail) {
        // режим розробки: пошта не налаштована, тому показуємо посилання прямо на сторінці
        String link = mail.confirmLink(reg.verificationCode());
        model.addAttribute("devConfirmLink", link);
        audit.warn("Confirmation link for {} (mail not sent): {}", reg.user().getUsername(), link);
      }
      return "auth/register-success";
    } catch (ConflictException e) {
      String field = e.getMessage().startsWith("email") ? "email" : "username";
      errors.rejectValue(field, "register.error.taken." + field);
    } catch (ValidationException e) {
      errors.reject("error.invalid", new Object[] {e.getMessage()}, e.getMessage());
    }
    return "auth/register";
  }

  @GetMapping("/confirm")
  public String confirm(@RequestParam(name = "code", required = false) String code, Model model) {
    var user = users.confirm(code);
    user.ifPresent(u -> audit.info("CONFIRM user={}", u.getUsername()));
    model.addAttribute("confirmed", user.isPresent());
    model.addAttribute("username", user.map(u -> u.getUsername()).orElse(null));
    return "auth/confirm";
  }

  private static boolean isLoggedIn(Authentication auth) {
    return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
  }
}
