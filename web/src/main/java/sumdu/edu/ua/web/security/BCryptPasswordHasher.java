package sumdu.edu.ua.web.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import sumdu.edu.ua.core.port.PasswordHasher;

/** Реалізація порту core через PasswordEncoder (BCrypt) зі Spring Security. */
@Component
public class BCryptPasswordHasher implements PasswordHasher {

  private final PasswordEncoder encoder;

  public BCryptPasswordHasher(PasswordEncoder encoder) {
    this.encoder = encoder;
  }

  @Override
  public String hash(String rawPassword) {
    return encoder.encode(rawPassword);
  }
}
