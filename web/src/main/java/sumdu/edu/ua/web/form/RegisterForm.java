package sumdu.edu.ua.web.form;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Форма реєстрації. Перевірку полів виконує Bean Validation (@Valid у контролері),
 * тексти помилок беруться з messages*.properties за ключами у фігурних дужках.
 */
public class RegisterForm {

  @NotBlank(message = "{error.required}")
  @Pattern(regexp = "[A-Za-z0-9._-]{3,32}", message = "{register.error.username}")
  private String username;

  @NotBlank(message = "{error.required}")
  @Email(message = "{register.error.email}")
  @Size(max = 128, message = "{register.error.email}")
  private String email;

  @Size(min = 6, max = 72, message = "{register.error.password}")
  private String password;

  private String confirmPassword;

  /** Паролі мають збігатися; помилка показується біля поля confirmPassword. */
  @AssertTrue(message = "{register.error.mismatch}")
  public boolean isConfirmPasswordValid() {
    return password == null || password.equals(confirmPassword);
  }

  public String getUsername() { return username; }
  public void setUsername(String username) { this.username = username; }
  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }
  public String getPassword() { return password; }
  public void setPassword(String password) { this.password = password; }
  public String getConfirmPassword() { return confirmPassword; }
  public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
