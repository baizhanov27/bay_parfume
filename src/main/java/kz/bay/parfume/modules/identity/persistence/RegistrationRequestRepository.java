package kz.bay.parfume.modules.identity.persistence;

import kz.bay.parfume.modules.identity.domain.RegistrationRequest;
import kz.bay.parfume.modules.identity.domain.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistrationRequestRepository extends JpaRepository<RegistrationRequest, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select r from RegistrationRequest r where r.id = :id")
    Optional<RegistrationRequest> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    List<RegistrationRequest> findAllByStatusOrderByCreatedAtDesc(RegistrationStatus status);

    List<RegistrationRequest> findAllByOrderByCreatedAtDesc();

    boolean existsByEmailIgnoreCaseAndStatus(String email, RegistrationStatus status);

    Optional<RegistrationRequest> findFirstByTelegramChatIdAndStatusOrderByCreatedAtDesc(String telegramChatId, RegistrationStatus status);
}
