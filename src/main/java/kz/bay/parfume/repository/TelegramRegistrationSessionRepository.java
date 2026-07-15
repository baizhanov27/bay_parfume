package kz.bay.parfume.repository;

import kz.bay.parfume.entity.telegram.TelegramRegistrationSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramRegistrationSessionRepository extends JpaRepository<TelegramRegistrationSession, Long> {

    Optional<TelegramRegistrationSession> findByChatId(String chatId);
}
