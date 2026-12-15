package sumdu.edu.ua.core.port;

import java.util.Optional;

/**
 * Хто зараз виконує дію. core не знає про Spring Security;
 * реалізація у web бере імʼя користувача з SecurityContext.
 */
public interface CurrentUserPort {
  Optional<String> username();
}
