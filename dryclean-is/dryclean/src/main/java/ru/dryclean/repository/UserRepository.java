package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dryclean.model.Role;
import ru.dryclean.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий пользователей.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /** Ищет пользователя по email (используется при входе). */
    Optional<User> findByEmailIgnoreCase(String email);

    /** Ищет пользователя по телефону. */
    Optional<User> findByPhone(String phone);

    /** Поиск пользователей по роли и подстроке в ФИО, телефоне или email (параметризованный запрос). */
    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (:q = '' or lower(u.fullName) like lower(concat('%', :q, '%'))
                   or u.phone like concat('%', :q, '%')
                   or lower(u.email) like lower(concat('%', :q, '%')))
            order by u.fullName""")
    List<User> search(@Param("role") Role role, @Param("q") String q);
}
