package sumdu.edu.ua.core.exception;

/**
 * Некоректний запит на видалення відгуку: id книги або відгуку не додатні, не вказано дату створення.
 * Наслідує ValidationException, тому web відповідає 400 Bad Request.
 */
public class InvalidCommentDeleteException extends ValidationException {
  public InvalidCommentDeleteException(String message) {
    super(message);
  }
}
