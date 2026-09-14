package kz.bay.parfume.integration.telegram.persistence;

import kz.bay.parfume.integration.telegram.domain.TelegramAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramAccountRepository extends JpaRepository<TelegramAccount, Long> {

    Optional<TelegramAccount> findByChatId(String chatId);
}
