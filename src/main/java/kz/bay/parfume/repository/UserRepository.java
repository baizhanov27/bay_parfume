package kz.bay.parfume.repository;

import kz.bay.parfume.entity.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByTelegramChatId(String telegramChatId);

    List<User> findAllByOrderByCreatedAtDesc();
}
