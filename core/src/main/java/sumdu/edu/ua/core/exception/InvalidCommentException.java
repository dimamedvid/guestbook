package sumdu.edu.ua.core.exception;

/**
 * Текст відгуку не пройшов перевірку: порожній, задовгий або містить заборонені слова (web: 400).
 * Додатковий сервісний метод з власним винятком (+20%, лаб. 10).
 */
public class InvalidCommentException extends ValidationException {
  public InvalidCommentException(String message) {
    super(message);
  }
}
