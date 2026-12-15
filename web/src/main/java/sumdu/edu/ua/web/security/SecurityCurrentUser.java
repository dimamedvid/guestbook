package sumdu.edu.ua.web.security;

import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import sumdu.edu.ua.core.port.CurrentUserPort;

/** Реалізація порту core: імʼя користувача, який увійшов (з SecurityContext Spring Security). */
@Component
public class SecurityCurrentUser implements CurrentUserPort {

  @Override
  public Optional<String> username() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
      return Optional.empty();
    }
    return Optional.of(auth.getName());
  }
}
