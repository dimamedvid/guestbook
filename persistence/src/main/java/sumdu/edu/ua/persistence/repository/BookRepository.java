package sumdu.edu.ua.persistence.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import sumdu.edu.ua.persistence.entity.BookEntity;

/**
 * Spring Data репозиторій книг. findAll, findById, save, delete, count дає JpaRepository,
 * а SQL для пошуку Spring Data будує сам з назви методу.
 */
public interface BookRepository extends JpaRepository<BookEntity, Long> {

  /** ... where lower(title) like %q% or lower(author) like %q% order by ... limit/offset */
  Page<BookEntity> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
      String title, String author, Pageable pageable);
}
