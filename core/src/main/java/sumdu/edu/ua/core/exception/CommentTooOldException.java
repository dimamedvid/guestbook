package sumdu.edu.ua.core.exception;

/** Відгук створено більше ніж 24 години тому, видаляти його вже не можна (web: 400 Bad Request). */
public class CommentTooOldException extends RuntimeException {
  public static final String MESSAGE = "Коментар створено більше ніж 24 години тому і не може бути видалений";

  public CommentTooOldException(String message) {
    super(message);
  }
}
