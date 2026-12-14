package sumdu.edu.ua.persistence.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sumdu.edu.ua.persistence.entity.UserEntity;

/** Spring Data репозиторій користувачів. */
public interface UserRepository extends JpaRepository<UserEntity, Long> {

  Optional<UserEntity> findByUsername(String username);

  Optional<UserEntity> findByEmail(String email);

  Optional<UserEntity> findByVerificationToken(String verificationToken);

  /** Користувачі разом з кількістю відгуків – один запит з left join і group by (JPQL, не SQL). */
  @Query("select u as user, count(c) as comments from UserEntity u left join u.comments c "
      + "group by u order by lower(u.username)")
  List<UserCommentCount> findAllWithCommentCount();

  /** Проєкція: Spring Data сам заповнює її з колонок запиту user і comments. */
  interface UserCommentCount {
    UserEntity getUser();

    long getComments();
  }
}
