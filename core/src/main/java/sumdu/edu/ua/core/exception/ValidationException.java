package sumdu.edu.ua.core.exception;

/** Некоректні вхідні дані (web відповідає 400). */
public class ValidationException extends RuntimeException {
  public ValidationException(String message) {
    super(message);
  }
}
