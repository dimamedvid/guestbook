package sumdu.edu.ua.core.exception;

/** Книги з таким id немає (web: 404 Not Found). Наслідує загальний NotFoundException. */
public class BookNotFoundException extends NotFoundException {
  public BookNotFoundException(long bookId) {
    super("Книгу з id=" + bookId + " не знайдено");
  }
}
