package sumdu.edu.ua.core.exception;

/** Операція суперечить бізнес-правилу (web відповідає 409). */
public class ConflictException extends RuntimeException {
  public ConflictException(String message) {
    super(message);
  }
}
