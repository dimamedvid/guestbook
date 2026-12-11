package sumdu.edu.ua.core.domain;

/**
 * Параметри сторінки: номер (з 0), розмір і сортування.
 * sort – назва поля, з префіксом "-" для спадного порядку (наприклад "-pubYear").
 */
public class PageRequest {
  private final int page;
  private final int size;
  private final String sort;

  public PageRequest(int page, int size) {
    this(page, size, null);
  }

  public PageRequest(int page, int size, String sort) {
    this.page = page;
    this.size = size;
    this.sort = sort;
  }

  public int getPage() { return page; }
  public int getSize() { return size; }
  public String getSort() { return sort; }

  /** Назва поля без префікса "-". */
  public String getSortField() {
    if (sort == null || sort.isBlank()) return null;
    return sort.startsWith("-") ? sort.substring(1) : sort;
  }

  public boolean isDescending() {
    return sort != null && sort.startsWith("-");
  }

  public int getOffset() {
    return page * size;
  }
}
