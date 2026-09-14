package kz.bay.parfume.modules.identity.persistence;

import kz.bay.parfume.modules.identity.domain.PasswordSetupToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordSetupTokenRepository extends JpaRepository<PasswordSetupToken, Long> {

    Optional<PasswordSetupToken> findByTokenHashAndUsedAtIsNull(String tokenHash);
}
