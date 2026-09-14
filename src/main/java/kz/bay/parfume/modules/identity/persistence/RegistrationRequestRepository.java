package kz.bay.parfume.modules.identity.persistence;

import kz.bay.parfume.modules.identity.domain.RegistrationRequest;
import kz.bay.parfume.modules.identity.domain.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistrationRequestRepository extends JpaRepository<RegistrationRequest, Long> {

    List<RegistrationRequest> findAllByStatusOrderByCreatedAtDesc(RegistrationStatus status);

    List<RegistrationRequest> findAllByOrderByCreatedAtDesc();

    boolean existsByEmailIgnoreCaseAndStatus(String email, RegistrationStatus status);

    Optional<RegistrationRequest> findFirstByTelegramChatIdAndStatusOrderByCreatedAtDesc(String telegramChatId, RegistrationStatus status);
}
