package sumdu.edu.ua.web.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.service.UserService;

/**
 * Власний UserDetailsService: під час входу Spring Security просить користувача за логіном,
 * а ми беремо його з нашої таблиці users (через UserService з core, а не напряму з JPA).
 * Роль USER/ADMIN перетворюється на authority ROLE_USER/ROLE_ADMIN.
 * Непідтверджений акаунт – disabled, увійти не можна.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

  private final UserService users;

  public AppUserDetailsService(UserService users) {
    this.users = users;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    var c = users.findCredentials(username)
        .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    if (c.passwordHash() == null) {
      // користувачі, створені формою відгуку в лаб. 8, пароля не мають
      throw new UsernameNotFoundException("User has no password: " + username);
    }
    return User.withUsername(c.username())
        .password(c.passwordHash())
        .roles(c.role())
        .disabled(!c.verified())
        .build();
  }
}
