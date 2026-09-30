package kz.bay.parfume.modules.identity.persistence;

import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmailForUpdate(@org.springframework.data.repository.query.Param("email") String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findAllByTelegramChatId(String telegramChatId);

    List<User> findAllByRoleAndStatus(Role role, UserStatus status);

    List<User> findAllByOrderByCreatedAtDesc();

    long countByRoleAndStatus(Role role, UserStatus status);
}
