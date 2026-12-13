package sumdu.edu.ua.web.form;

/** Об'єкт форми додавання відгуку на сторінці книги (form binding). */
public class CommentForm {
  private String author;
  private String text;

  public String getAuthor() { return author; }
  public void setAuthor(String author) { this.author = author; }

  public String getText() { return text; }
  public void setText(String text) { this.text = text; }
}
