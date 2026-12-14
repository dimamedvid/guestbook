package sumdu.edu.ua.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.persistence.adapter.JpaCatalogRepositoryAdapter;
import sumdu.edu.ua.persistence.adapter.JpaCommentRepositoryAdapter;
import sumdu.edu.ua.persistence.adapter.JpaUserRepositoryAdapter;
import sumdu.edu.ua.persistence.entity.BookEntity;
import sumdu.edu.ua.persistence.entity.CommentEntity;
import sumdu.edu.ua.persistence.repository.BookRepository;
import sumdu.edu.ua.persistence.repository.CommentRepository;
import sumdu.edu.ua.persistence.repository.UserRepository;

/**
 * Тести шару persistence на H2 у памʼяті.
 * Схему створює Flyway (V1, V2), а ddl-auto=validate перевіряє, що сутності збігаються з таблицями.
 * JdbcTemplate використовується лише в тесті, щоб подивитися на БД "збоку".
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import({JpaCatalogRepositoryAdapter.class, JpaCommentRepositoryAdapter.class, JpaUserRepositoryAdapter.class})
class JpaPersistenceTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired EntityManager em;
  @Autowired BookRepository books;
  @Autowired UserRepository users;
  @Autowired CommentRepository comments;
  @Autowired JpaCatalogRepositoryAdapter catalog;
  @Autowired JpaCommentRepositoryAdapter commentAdapter;
  @Autowired JpaUserRepositoryAdapter userAdapter;

  @Test
  void flywayAppliedBothMigrationsWithSeedData() {
    assertThat(jdbc.queryForList("select \"version\" from \"flyway_schema_history\" where \"success\" and \"version\" is not null order by \"installed_rank\"", String.class))
        .containsExactly("1", "2", "3");
    assertThat(books.count()).isEqualTo(12);
    assertThat(users.count()).isEqualTo(3);
    assertThat(comments.count()).isEqualTo(5);
  }

  @Test
  void findByUserIdReturnsOnlyThisUsersComments() {
    long dmytro = users.findByUsername("dmytro").orElseThrow().getId();
    var list = comments.findByUserId(dmytro);
    assertThat(list).hasSize(3).allMatch(c -> c.getUser().getUsername().equals("dmytro"));
    // книга підтягнута тим самим запитом (@EntityGraph)
    assertThat(list).extracting(c -> c.getBook().getTitle()).contains("Кобзар", "Clean Code");
  }

  @Test
  void addCommentLinksBookAndUser() {
    long bookId = catalog.add("Нова", "Автор", 2020).getId();
    long userId = userAdapter.create("tester", "tester@test.local", "{bcrypt}x", "USER", "code-1").getId();
    var c = commentAdapter.add(bookId, userId, "текст");
    assertThat(c.getAuthor()).isEqualTo("tester");
    assertThat(c.getBookTitle()).isEqualTo("Нова");
    assertThat(c.getCreatedAt()).isNotNull();
    assertThat(commentAdapter.findByUser(userId)).hasSize(1);
  }

  @Test
  void deletingBookCascadesToComments() {
    BookEntity book = books.findAll().stream().filter(b -> b.getTitle().equals("Кобзар")).findFirst().orElseThrow();
    long id = book.getId();
    assertThat(catalog.delete(id)).isTrue();
    em.flush();
    assertThat(jdbc.queryForObject("select count(*) from comments where book_id = ?", Long.class, id)).isZero();
    assertThat(catalog.delete(id)).isFalse();
  }

  @Test
  void bidirectionalHelpersKeepBothSidesInSync() {
    var book = new BookEntity("B", "A", 2001);
    var comment = new CommentEntity("t");
    book.addComment(comment);
    assertThat(comment.getBook()).isSameAs(book);
    assertThat(book.getComments()).containsExactly(comment);
  }

  @Test
  void searchFiltersSortsAndPages() {
    var page = catalog.search("коцюбинський", new PageRequest(0, 10, "pubYear"));
    assertThat(page.getTotal()).isEqualTo(2);
    assertThat(page.getItems()).extracting("title").containsExactly("Intermezzo", "Тіні забутих предків");
    assertThat(catalog.search(null, new PageRequest(1, 5, "title")).getItems()).hasSize(5);
  }

  @Test
  void seedUsersAreVerifiedAndConfirmWorksOnce() {
    var admin = userAdapter.findCredentials("admin").orElseThrow();
    assertThat(admin.verified()).isTrue();
    assertThat(admin.role()).isEqualTo("ADMIN");
    assertThat(admin.passwordHash()).startsWith("$2a$10$");

    userAdapter.create("newbie", "newbie@test.local", "{bcrypt}x", "USER", "code-42");
    assertThat(userAdapter.findCredentials("newbie").orElseThrow().verified()).isFalse();
    assertThat(userAdapter.confirm("code-42")).isPresent();
    assertThat(userAdapter.findCredentials("newbie").orElseThrow().verified()).isTrue();
    assertThat(userAdapter.confirm("code-42")).isEmpty();
    assertThat(userAdapter.findByEmail("newbie@test.local")).isPresent();
  }

  @Test
  void usersWithCommentCount() {
    var stats = userAdapter.findAllWithCommentCount();
    assertThat(stats).extracting(s -> s.user().getUsername()).containsExactly("admin", "dmytro", "olena");
    assertThat(stats).extracting(s -> s.comments()).containsExactly(0L, 3L, 2L);
  }
}
