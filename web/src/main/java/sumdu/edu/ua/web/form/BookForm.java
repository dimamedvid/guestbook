package sumdu.edu.ua.web.form;

/**
 * Об'єкт форми додавання книги (form binding).
 * Thymeleaf заповнює поля форми з нього (th:object / th:field), а Spring MVC після відправки
 * записує введені значення назад через сеттери (@ModelAttribute).
 * Доменний клас Book з core незмінний (без сеттерів), тому для форми окремий клас.
 */
public class BookForm {
  private String title;
  private String author;
  private Integer pubYear;

  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }

  public String getAuthor() { return author; }
  public void setAuthor(String author) { this.author = author; }

  public Integer getPubYear() { return pubYear; }
  public void setPubYear(Integer pubYear) { this.pubYear = pubYear; }
}
