package sumdu.edu.ua.core.port;

/**
 * Хешування паролів. core не знає, яким алгоритмом;
 * реалізація у web використовує BCryptPasswordEncoder зі Spring Security.
 */
public interface PasswordHasher {
  String hash(String rawPassword);
}
