package kz.bay.parfume.modules.identity.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Serializes administrator mutations across application instances until commit/rollback. */
@Repository
@RequiredArgsConstructor
public class AdminInvariantLock {
    private final JdbcTemplate jdbcTemplate;

    @Transactional(propagation = Propagation.MANDATORY)
    public void acquire() {
        // Dedicated PostgreSQL advisory-lock namespace for the administrator invariant.
        jdbcTemplate.execute("SELECT pg_advisory_xact_lock(4342105, 1)");
    }
}
