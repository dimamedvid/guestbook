-- V2: тестові початкові дані (книги, користувачі, відгуки).
-- Паролі збережено як BCrypt-хеші у форматі Spring Security ({bcrypt}...), вони знадобляться в лаб. 9:
--   admin / admin123 (ADMIN), dmytro / user123, olena / user123 (USER)

insert into books (title, author, pub_year) values
  ('Кобзар', 'Тарас Шевченко', 1840),
  ('Лісова пісня', 'Леся Українка', 1911),
  ('Тіні забутих предків', 'Михайло Коцюбинський', 1911),
  ('Захар Беркут', 'Іван Франко', 1883),
  ('Intermezzo', 'Михайло Коцюбинський', 1908),
  ('Місто', 'Валерʼян Підмогильний', 1928),
  ('Тигролови', 'Іван Багряний', 1944),
  ('Clean Code', 'Robert C. Martin', 2008),
  ('Effective Java', 'Joshua Bloch', 2018),
  ('Patterns of Enterprise Application Architecture', 'Martin Fowler', 2002),
  ('Domain-Driven Design', 'Eric Evans', 2003),
  ('Java Concurrency in Practice', 'Brian Goetz', 2006);

insert into users (username, password, role) values
  ('admin',  '{bcrypt}$2a$10$SYghAZwILgNyTrhhyocQGOwyZOw0.RTbkrn3/W4hss7M2IrOL2CVu', 'ADMIN'),
  ('dmytro', '{bcrypt}$2a$10$b0Q/3hSYzQzcGm1DZOS7vOdA7xhi/4O.ziTTUUB1sq2dRUoVSq9by', 'USER'),
  ('olena',  '{bcrypt}$2a$10$b0Q/3hSYzQzcGm1DZOS7vOdA7xhi/4O.ziTTUUB1sq2dRUoVSq9by', 'USER');

-- id книг і користувачів беремо підзапитами, а не числами, щоб не залежати від лічильника identity
insert into comments (book_id, user_id, text, created_at) values
  ((select id from books where title = 'Кобзар'),
   (select id from users where username = 'dmytro'),
   'Перечитую щороку, кожного разу знаходжу щось нове.', timestamp with time zone '2026-11-02 18:20:00+02:00'),
  ((select id from books where title = 'Clean Code'),
   (select id from users where username = 'dmytro'),
   'Корисна книга для тих, хто починає писати код у команді.', timestamp with time zone '2026-11-15 10:05:00+02:00'),
  ((select id from books where title = 'Effective Java'),
   (select id from users where username = 'dmytro'),
   'Розділ про generics найкорисніший.', timestamp with time zone '2026-12-01 21:40:00+02:00'),
  ((select id from books where title = 'Лісова пісня'),
   (select id from users where username = 'olena'),
   'Дуже красива мова, читається на одному диханні.', timestamp with time zone '2026-11-20 14:00:00+02:00'),
  ((select id from books where title = 'Кобзар'),
   (select id from users where username = 'olena'),
   'Класика, яку варто мати вдома.', timestamp with time zone '2026-12-05 09:30:00+02:00');
