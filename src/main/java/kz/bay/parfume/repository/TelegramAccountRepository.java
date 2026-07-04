package kz.bay.parfume.repository;

import kz.bay.parfume.entity.telegram.TelegramAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramAccountRepository extends JpaRepository<TelegramAccount, Long> {

    Optional<TelegramAccount> findByChatId(String chatId);
}
