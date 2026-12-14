package sumdu.edu.ua.core.exception;

/** У користувача немає права на цю дію (web відповідає 403). */
public class ForbiddenException extends RuntimeException {
  public ForbiddenException(String message) {
    super(message);
  }
}
