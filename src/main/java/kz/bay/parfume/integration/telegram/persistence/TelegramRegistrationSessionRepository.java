package kz.bay.parfume.integration.telegram.persistence;

import kz.bay.parfume.integration.telegram.domain.TelegramRegistrationSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramRegistrationSessionRepository extends JpaRepository<TelegramRegistrationSession, Long> {

    Optional<TelegramRegistrationSession> findByChatId(String chatId);
}
