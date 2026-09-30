package kz.bay.parfume.modules.identity.persistence;

import kz.bay.parfume.modules.identity.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @org.springframework.data.jpa.repository.Query("select t.userId from RefreshToken t where t.tokenHash = :hash")
    Optional<Long> findUserIdByTokenHash(@org.springframework.data.repository.query.Param("hash") String hash);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update RefreshToken t set t.revokedAt = :now, t.revokeReason = :reason "
            + "where t.familyId = :family and t.revokedAt is null")
    int revokeFamily(@org.springframework.data.repository.query.Param("family") java.util.UUID family,
                     @org.springframework.data.repository.query.Param("now") java.time.OffsetDateTime now,
                     @org.springframework.data.repository.query.Param("reason") String reason);

    void deleteAllByUserId(Long userId);
}
