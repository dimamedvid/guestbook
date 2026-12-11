package sumdu.edu.ua.core.domain;

import java.util.List;

/** Сторінка результатів разом із загальною кількістю записів. */
public class Page<T> {
  private final List<T> items;
  private final PageRequest request;
  private final long total;

  public Page(List<T> items, PageRequest request, long total) {
    this.items = List.copyOf(items);
    this.request = request;
    this.total = total;
  }

  public List<T> getItems() { return items; }
  public int getPage() { return request.getPage(); }
  public int getSize() { return request.getSize(); }
  public String getSort() { return request.getSort(); }
  public long getTotal() { return total; }

  public int getTotalPages() {
    return request.getSize() == 0 ? 0 : (int) ((total + request.getSize() - 1) / request.getSize());
  }

  public boolean isHasPrevious() { return request.getPage() > 0; }
  public boolean isHasNext() { return request.getPage() + 1 < getTotalPages(); }
}
