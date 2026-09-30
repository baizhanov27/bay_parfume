package kz.bay.parfume.modules.identity.persistence;

import kz.bay.parfume.modules.identity.domain.PasswordSetupToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordSetupTokenRepository extends JpaRepository<PasswordSetupToken, Long> {

    Optional<PasswordSetupToken> findByTokenHashAndUsedAtIsNull(String tokenHash);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update PasswordSetupToken t set t.usedAt = :now "
            + "where t.tokenHash = :hash and t.usedAt is null and t.expiresAt > :now")
    int consume(@org.springframework.data.repository.query.Param("hash") String hash,
                @org.springframework.data.repository.query.Param("now") java.time.OffsetDateTime now);

    void deleteAllByUserId(Long userId);
}
