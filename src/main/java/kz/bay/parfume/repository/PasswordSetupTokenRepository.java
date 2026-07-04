package kz.bay.parfume.repository;

import kz.bay.parfume.entity.auth.PasswordSetupToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordSetupTokenRepository extends JpaRepository<PasswordSetupToken, Long> {

    Optional<PasswordSetupToken> findByTokenHashAndUsedAtIsNull(String tokenHash);
}
