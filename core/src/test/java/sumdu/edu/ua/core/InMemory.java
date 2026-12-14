package sumdu.edu.ua.core;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort;

/** Прості реалізації портів у памʼяті для юніт-тестів сервісів core (без БД і без Spring). */
class InMemory {
  final Instant now;
  final List<Comment> stored = new ArrayList<>();
  final List<User> users = new ArrayList<>();
  final Map<String, String> passwords = new HashMap<>();
  final Map<String, String> codes = new HashMap<>();
  final Book book = new Book(1, "Кобзар", "Тарас Шевченко", 1840);

  InMemory(Instant now) {
    this.now = now;
  }

  CatalogRepositoryPort catalog() {
    return new CatalogRepositoryPort() {
      public Page<Book> search(String q, PageRequest r) { return new Page<>(List.of(book), r, 1); }
      public Optional<Book> findById(long id) { return id == 1 ? Optional.of(book) : Optional.empty(); }
      public Book add(String t, String a, int y) { throw new UnsupportedOperationException(); }
      public Optional<Book> update(long id, String t, String a, int y) { throw new UnsupportedOperationException(); }
      public boolean delete(long id) { throw new UnsupportedOperationException(); }
    };
  }

  CommentRepositoryPort comments() {
    return new CommentRepositoryPort() {
      public Comment add(long bookId, long userId, String text) {
        String name = users.stream().filter(u -> u.getId() == userId).findFirst().orElseThrow().getUsername();
        var c = new Comment(stored.size() + 100, bookId, "Кобзар", userId, name, text, now);
        stored.add(c);
        return c;
      }
      public Page<Comment> listByBook(long bookId, PageRequest r) { return new Page<>(stored, r, stored.size()); }
      public List<Comment> findByUser(long userId) {
        return stored.stream().filter(c -> c.getUserId() != null && c.getUserId() == userId).toList();
      }
      public Optional<Comment> findById(long bookId, long id) {
        return stored.stream().filter(c -> c.getId() == id && c.getBookId() == bookId).findFirst();
      }
      public void delete(long bookId, long id) { stored.removeIf(c -> c.getId() == id && c.getBookId() == bookId); }
    };
  }

  UserRepositoryPort userRepo() {
    return new UserRepositoryPort() {
      public Optional<User> findById(long id) { return users.stream().filter(u -> u.getId() == id).findFirst(); }
      public Optional<User> findByUsername(String n) { return users.stream().filter(u -> u.getUsername().equals(n)).findFirst(); }
      public Optional<User> findByEmail(String e) { return users.stream().filter(u -> e.equals(u.getEmail())).findFirst(); }
      public Optional<Credentials> findCredentials(String n) {
        return findByUsername(n).map(u -> new Credentials(u.getUsername(), passwords.get(n), u.getRole(), u.isVerified()));
      }
      public User create(String n, String e, String hash, String role, String code) {
        var u = new User(users.size() + 1, n, e, role, false);
        users.add(u);
        passwords.put(n, hash);
        codes.put(code, n);
        return u;
      }
      public Optional<User> confirm(String code) {
        String n = codes.remove(code);
        if (n == null) return Optional.empty();
        User old = findByUsername(n).orElseThrow();
        var u = new User(old.getId(), n, old.getEmail(), old.getRole(), true);
        users.set(users.indexOf(old), u);
        return Optional.of(u);
      }
      public List<UserStats> findAllWithCommentCount() { return users.stream().map(u -> new UserStats(u, 0)).toList(); }
    };
  }
}
