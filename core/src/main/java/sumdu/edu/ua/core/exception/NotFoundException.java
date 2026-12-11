package sumdu.edu.ua.core.exception;

/** Запитаний об'єкт не існує (web відповідає 404). */
public class NotFoundException extends RuntimeException {
  public NotFoundException(String message) {
    super(message);
  }
}
