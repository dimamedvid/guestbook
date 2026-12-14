-- V3: поля для Spring Security (лаб. 9).
-- Пароль і роль уже є з V1; додаємо email, статус підтвердження і код з листа.

alter table users add column email varchar(128);
alter table users add column verified boolean default false not null;
alter table users add column verification_token varchar(64);

alter table users add constraint uk_users_email unique (email);
alter table users add constraint ck_users_role check (role in ('USER', 'ADMIN'));

-- користувачі з V2 вже мають пароль, вважаємо їх підтвердженими
update users set email = 'admin@bookapp.local',  verified = true where username = 'admin';
update users set email = 'dmytro@bookapp.local', verified = true where username = 'dmytro';
update users set email = 'olena@bookapp.local',  verified = true where username = 'olena';

-- користувачі, створені формою відгуку в лаб. 8, пароля не мають і увійти не можуть
update users set verified = false where password is null;

-- PasswordEncoder у застосунку – BCryptPasswordEncoder, він чекає хеш без префікса {bcrypt}
update users set password = substring(password, 9) where password like '{bcrypt}%';
